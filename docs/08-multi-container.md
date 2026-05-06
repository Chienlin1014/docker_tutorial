# 第八章：多容器應用整合

> **學習目標**：將 Spring Boot 應用與 PostgreSQL、MongoDB、Redis 三個資料庫服務整合成一個完整的多容器架構，並學會開發與生產環境的差異配置、監控除錯技巧。

---

## 8.1 為什麼需要多容器架構？

### 真實世界的比喻

想像你要開一間餐廳：

- **廚房**（Spring Boot 應用）：負責接收點餐、烹飪、出餐
- **冷藏庫**（PostgreSQL）：存放需要長期保鮮的食材（結構化資料，如客戶資料、訂單）
- **食材暫存區**（MongoDB）：存放各種形狀大小不一的食材（半結構化資料，如日誌、Session）
- **備餐台**（Redis）：放著最常用的調味料和半成品，隨手可取（快取，極速存取）

每個區域都有專職人員管理，它們透過餐廳內部的走道（Docker Network）互相溝通。
客人只能看到餐廳大門（對外的 Port 8080），看不到後廚的內部運作。

這就是多容器架構的精髓：**每個服務各司其職，透過內部網路協作**。

---

## 8.2 架構概覽

### 完整架構圖

```
                         ┌─── 使用者的電腦（Host）───┐
                         │                           │
                         │   瀏覽器 / Postman / curl  │
                         │          │                 │
                         │     localhost:8080          │
                         └──────────┬─────────────────┘
                                    │
                    ════════════════╪══════════════════════════
                    ║   Docker Engine                        ║
                    ║               │                        ║
                    ║   ┌───────────▼────────────────────┐   ║
                    ║   │    Docker Network: backend      │   ║
                    ║   │                                 │   ║
                    ║   │   ┌─────────────────────┐       │   ║
                    ║   │   │    spring-app        │       │   ║
                    ║   │   │    (Spring Boot)     │       │   ║
                    ║   │   │    Port: 8080        │       │   ║
                    ║   │   │    Memory: 256-512MB │       │   ║
                    ║   │   └──┬───────┬───────┬──┘       │   ║
                    ║   │      │       │       │          │   ║
                    ║   │      │       │       │          │   ║
                    ║   │   ┌──▼──┐ ┌──▼──┐ ┌──▼──┐      │   ║
                    ║   │   │ PG  │ │Mongo│ │Redis│      │   ║
                    ║   │   │:5432│ │:2701│ │:6379│      │   ║
                    ║   │   │     │ │  7  │ │     │      │   ║
                    ║   │   └──┬──┘ └──┬──┘ └──┬──┘      │   ║
                    ║   │      │       │       │          │   ║
                    ║   └──────┼───────┼───────┼──────────┘   ║
                    ║          │       │       │              ║
                    ║   ┌──────▼───────▼───────▼──────────┐   ║
                    ║   │      Docker Volumes              │   ║
                    ║   │                                  │   ║
                    ║   │  📁 postgres-data                │   ║
                    ║   │     /var/lib/postgresql/data      │   ║
                    ║   │                                  │   ║
                    ║   │  📁 mongodb-data                 │   ║
                    ║   │     /data/db                     │   ║
                    ║   │                                  │   ║
                    ║   │  📁 redis-data                   │   ║
                    ║   │     /data                        │   ║
                    ║   └──────────────────────────────────┘   ║
                    ║                                         ║
                    ════════════════════════════════════════════
```

### 各元件角色說明

| 元件 | 容器名稱 | 對外 Port | 對內 Port | 角色 |
|------|---------|-----------|-----------|------|
| Spring Boot | spring-app | 8080 | 8080 | 應用伺服器，處理 HTTP 請求 |
| PostgreSQL | postgres-dev | 5432 | 5432 | 關聯式資料庫，存使用者、訂單等結構化資料 |
| MongoDB | mongodb-dev | 27017 | 27017 | 文件資料庫，存 Session、日誌等彈性資料 |
| Redis | redis-dev | 6379 | 6379 | 記憶體快取，存熱點資料、Session 快取 |

> **💡 對外 Port vs 對內 Port**
>
> - **對外 Port**（左邊的數字）：你的電腦用來連接容器的 Port。例如 `localhost:5432` 可以從電腦直接連 PostgreSQL，方便用 DBeaver 等工具除錯。
> - **對內 Port**（右邊的數字）：容器內部的 Port。Spring Boot 透過 Docker Network 用容器名稱和對內 Port 連線，例如 `postgres:5432`。

---

## 8.3 資料流設計：哪種資料放哪裡？

### 為什麼要用三種資料庫？

這就像一間辦公室裡的三種儲存方式：

| 資料類型 | 儲存位置 | 真實比喻 | 為什麼選它？ |
|---------|---------|---------|------------|
| 使用者帳號、訂單 | **PostgreSQL** | 📋 公文櫃（每份文件有固定格式） | 資料有固定的欄位和關聯（使用者→訂單→商品），需要事務保證（錢不能轉一半就停） |
| Session 紀錄、操作日誌 | **MongoDB** | 📝 便利貼牆（每張便利貼大小內容都不同） | 每筆資料的欄位可能不同，不需要關聯查詢，支援 TTL 自動過期刪除 |
| 熱門商品列表、登入 Token | **Redis** | 🗒️ 桌上的便條紙（隨手可取，但重開機就消失） | 極速讀寫（毫秒等級），設定過期時間自動清除，減少資料庫查詢壓力 |

### 資料流向圖

```
使用者發送 HTTP 請求
        │
        ▼
┌─────────────────┐
│   Spring Boot    │
│                 │
│  1. 先查 Redis   │──→ Redis 有快取？──→ ✅ 直接回傳（超快！）
│     快取         │                      ❌ 繼續往下查
│                 │
│  2. 查 PostgreSQL │──→ 取得使用者資料
│     結構化資料    │
│                 │
│  3. 查 MongoDB   │──→ 取得操作日誌
│     文件資料     │
│                 │
│  4. 結果存回      │──→ 寫入 Redis 快取（下次就不用再查資料庫）
│     Redis 快取   │
│                 │
│  5. 回傳結果      │
└─────────────────┘
        │
        ▼
   使用者收到回應
```

> **💡 為什麼不全部用 PostgreSQL 就好？**
>
> 可以，但效能會差很多。Redis 讀取速度是 PostgreSQL 的 **100 倍以上**。
> 把常用資料放在 Redis，就像把常用的工具放在桌上而不是倉庫裡——拿取速度完全不同。

---

## 8.4 完整的 docker-compose.yml（每一行都有解釋）

以下是整合所有服務的完整配置檔。**每一行都附有詳細說明**，請仔細閱讀：

```yaml
# ============================================================
# docker-compose.yml - 多容器應用整合配置
# 這個檔案定義了整個應用的所有服務、網路和資料卷
# ============================================================

services:
  # ============================================================
  # 應用層：Spring Boot 應用
  # ============================================================
  app:
    # 使用當前目錄的 Dockerfile 來建構映像檔
    build:
      context: .              # 建構上下文是當前目錄（所有檔案都能被 COPY）
      dockerfile: Dockerfile  # 使用哪個 Dockerfile（預設就是 Dockerfile）

    # 給容器一個固定名稱，方便辨識和操作
    # 如果不設定，Docker 會自動產生像 spring-boot-demo-app-1 這樣的名稱
    container_name: spring-app

    # 端口映射：主機的 8080 對應容器的 8080
    # 格式：「主機Port:容器Port」
    # 這樣你在瀏覽器輸入 http://localhost:8080 就能連到容器內的應用
    ports:
      - "8080:8080"

    # 環境變數：覆蓋 Spring Boot 的 application.yml 設定
    # 這是容器化應用的最佳實踐——用環境變數注入配置，而不是修改設定檔
    environment:
      # 啟用 docker profile，使用容器環境專用的配置
      SPRING_PROFILES_ACTIVE: docker

      # PostgreSQL 連線設定
      # 注意：這裡的 hostname 是 "postgres"（服務名稱），不是 "localhost"
      # 在 Docker Network 中，容器之間用「服務名稱」互相存取
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/springboot_db
      SPRING_DATASOURCE_USERNAME: admin
      SPRING_DATASOURCE_PASSWORD: secret123

      # MongoDB 連線設定
      # 格式：mongodb://帳號:密碼@主機:端口/資料庫?authSource=admin
      SPRING_DATA_MONGODB_URI: mongodb://admin:secret123@mongodb:27017/springboot_db?authSource=admin

      # Redis 連線設定
      SPRING_DATA_REDIS_HOST: redis    # Redis 服務的名稱
      SPRING_DATA_REDIS_PORT: 6379     # Redis 預設端口
      SPRING_DATA_REDIS_PASSWORD: secret123

      # JVM 記憶體設定
      # -Xms256m: 初始堆疊記憶體 256MB（啟動時就配置）
      # -Xmx512m: 最大堆疊記憶體 512MB（不能超過這個限制）
      JAVA_OPTS: "-Xms256m -Xmx512m"

    # 依賴管理：定義啟動順序和條件
    # 這是多容器架構最重要的設定之一
    depends_on:
      postgres:
        condition: service_healthy  # 等到 PostgreSQL 健康檢查通過才啟動
      mongodb:
        condition: service_healthy  # 等到 MongoDB 健康檢查通過才啟動
      redis:
        condition: service_healthy  # 等到 Redis 健康檢查通過才啟動
    # ⚠️ 如果只寫 depends_on: [postgres, mongodb, redis]（不加 condition），
    # Docker 只會等容器「啟動」，不會等它「就緒」，應用可能連不上資料庫！

    # 加入 backend 網路，讓所有容器能互相通訊
    networks:
      - backend

    # 重啟策略：除非手動停止，否則自動重啟
    # 選項：no（不重啟）、always（永遠重啟）、on-failure（失敗才重啟）、unless-stopped
    restart: unless-stopped

    # 應用本身的健康檢查
    # Spring Boot Actuator 提供 /actuator/health 端點
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
      interval: 30s       # 每 30 秒檢查一次
      timeout: 10s        # 每次檢查最多等 10 秒
      retries: 3          # 連續失敗 3 次才標記為 unhealthy
      start_period: 40s   # 啟動後等 40 秒再開始檢查（給 Spring Boot 啟動時間）

  # ============================================================
  # 資料層：PostgreSQL 關聯式資料庫
  # ============================================================
  postgres:
    # 使用 PostgreSQL 16 官方映像檔
    image: postgres:16

    container_name: postgres-dev

    # PostgreSQL 需要的環境變數
    environment:
      POSTGRES_USER: admin          # 超級使用者帳號
      POSTGRES_PASSWORD: secret123  # 超級使用者密碼
      POSTGRES_DB: springboot_db    # 啟動時自動建立這個資料庫
      TZ: Asia/Taipei               # 時區設定，確保時間戳正確

    # 端口映射：讓你能從主機用 DBeaver、pgAdmin 等工具連線
    # 生產環境通常不需要對外暴露資料庫端口
    ports:
      - "5432:5432"

    # 資料卷掛載
    volumes:
      # 持久化資料：即使容器刪除，資料也不會遺失
      - postgres-data:/var/lib/postgresql/data
      # 初始化腳本：容器首次啟動時自動執行這個目錄下的 .sql 和 .sh 檔案
      # 注意：只有在資料卷為空（首次啟動）時才會執行！
      - ./init-scripts/postgres:/docker-entrypoint-initdb.d

    networks:
      - backend

    # PostgreSQL 健康檢查
    # pg_isready 是 PostgreSQL 內建的檢查工具
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d springboot_db"]
      interval: 10s       # 每 10 秒檢查一次
      timeout: 5s         # 最多等 5 秒
      retries: 5          # 連續失敗 5 次才標記為 unhealthy
      start_period: 30s   # PostgreSQL 通常 10-20 秒內就能啟動

    restart: unless-stopped

  # ============================================================
  # 資料層：MongoDB 文件資料庫
  # ============================================================
  mongodb:
    # 使用 MongoDB 7 官方映像檔
    image: mongo:7

    container_name: mongodb-dev

    environment:
      MONGO_INITDB_ROOT_USERNAME: admin     # root 帳號
      MONGO_INITDB_ROOT_PASSWORD: secret123 # root 密碼
      MONGO_INITDB_DATABASE: springboot_db  # 初始資料庫
      TZ: Asia/Taipei

    ports:
      - "27017:27017"

    volumes:
      # MongoDB 資料目錄
      - mongodb-data:/data/db
      # 初始化腳本目錄（支援 .js 和 .sh 檔案）
      - ./init-scripts/mongo:/docker-entrypoint-initdb.d

    networks:
      - backend

    # MongoDB 健康檢查
    # mongosh 是 MongoDB Shell，用 ping 命令確認資料庫就緒
    healthcheck:
      test: ["CMD", "mongosh", "--eval", "db.adminCommand('ping')"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s

    restart: unless-stopped

  # ============================================================
  # 資料層：Redis 記憶體快取
  # ============================================================
  redis:
    # 使用 Redis 7 的 Alpine 版本（更小的映像檔，約 30MB vs 完整版 130MB）
    image: redis:7-alpine

    container_name: redis-dev

    # 自訂 Redis 啟動命令（覆蓋預設的 redis-server）
    command: >
      redis-server
        --requirepass secret123
        --appendonly yes
        --maxmemory 256mb
        --maxmemory-policy allkeys-lru
    # --requirepass: 設定密碼（生產環境必須設定）
    # --appendonly yes: 開啟 AOF 持久化（每次寫入都記錄到磁碟）
    # --maxmemory 256mb: 限制最大記憶體使用量
    # --maxmemory-policy allkeys-lru: 記憶體滿了時，刪除「最久沒用」的 key

    ports:
      - "6379:6379"

    volumes:
      - redis-data:/data   # AOF 和 RDB 檔案的儲存位置

    networks:
      - backend

    # Redis 健康檢查
    # 用 redis-cli 發送 PING 命令，正常會回傳 PONG
    healthcheck:
      test: ["CMD", "redis-cli", "-a", "secret123", "ping"]
      interval: 10s
      timeout: 5s
      retries: 5

    restart: unless-stopped

# ============================================================
# 資料卷定義
# Docker Volume 是持久化資料的最佳方式
# 即使 docker compose down，資料卷也會保留
# 只有 docker compose down -v 或 docker volume rm 才會刪除
# ============================================================
volumes:
  postgres-data:
    driver: local     # 使用本地磁碟儲存（最常用）
  mongodb-data:
    driver: local
  redis-data:
    driver: local

# ============================================================
# 網路定義
# 所有在同一個網路中的容器可以用「服務名稱」互相存取
# 例如 Spring Boot 用 "postgres" 這個名稱就能連到 PostgreSQL
# ============================================================
networks:
  backend:
    driver: bridge    # bridge 是最常用的網路驅動（單機環境）
```

---

## 8.5 啟動順序與依賴管理

### 為什麼啟動順序很重要？

想像你開餐廳的早上：

1. 🥶 先開冰箱和爐子（資料庫）
2. ⏳ 等冰箱冷到正確溫度、爐子預熱完成（健康檢查通過）
3. 👨‍🍳 廚師才開始準備料理（應用程式啟動）

如果廚師在冰箱還沒開好就去拿食材，會發現「冰箱打不開」→ 應用程式報錯！

### depends_on + healthcheck 的運作機制

```
時間軸 ──────────────────────────────────────────────────────────────→

t=0s     Docker Compose 開始啟動
         │
         ├── 啟動 Redis 容器
         ├── 啟動 MongoDB 容器
         ├── 啟動 PostgreSQL 容器
         │   （三個資料庫同時啟動，不需要互相等待）
         │
t=5s     Redis 健康檢查: redis-cli ping → PONG ✅ (healthy)
         │
t=8s     MongoDB 健康檢查: mongosh ping → { ok: 1 } ✅ (healthy)
         │
t=12s    PostgreSQL 健康檢查: pg_isready → accepting connections ✅ (healthy)
         │
         │   ← 三個資料庫都 healthy 了！
         │
t=12s    Docker Compose 開始啟動 App 容器
         │
t=15s    Spring Boot 開始連線資料庫...
         │
t=25s    Spring Boot 啟動完成 ✅
         │
t=55s    App 健康檢查: curl /actuator/health → {"status":"UP"} ✅
```

### 如果沒有 healthcheck 會怎樣？

```yaml
# ❌ 危險的做法：只有 depends_on，沒有 condition
depends_on:
  - postgres
  - mongodb
  - redis
# Docker 只等容器「啟動」（大約 1 秒），不等容器「就緒」
# PostgreSQL 可能需要 10-20 秒才能接受連線
# Spring Boot 在第 2 秒就嘗試連線 → 連線被拒 → 應用啟動失敗！
```

```yaml
# ✅ 正確的做法：depends_on + condition: service_healthy
depends_on:
  postgres:
    condition: service_healthy   # 等到健康檢查通過（PostgreSQL 真正就緒）
```

---

## 8.6 應用層重試機制

### 為什麼有了 healthcheck 還需要重試？

健康檢查確保「啟動順序正確」，但網路世界裡還有其他問題：

- 資料庫可能在運行途中重啟（`restart: unless-stopped`）
- 網路可能瞬間中斷
- 資料庫可能暫時達到連線上限

所以應用程式也要有「重試」能力：

### Spring Boot 連線重試設定

```yaml
# application.yml - 完整的連線重試配置

spring:
  # ====== PostgreSQL 連線池設定 ======
  datasource:
    hikari:
      # 嘗試建立連線的最大等待時間（毫秒）
      # 30 秒內如果連不上，才拋出例外
      connection-timeout: 30000

      # 連線池最大連線數
      # 根據公式：最佳連線數 ≈ CPU 核心數 × 2 + 磁碟數
      maximum-pool-size: 10

      # 最少保持的空閒連線數
      # 維持 5 個空閒連線，避免突然來的請求要等建立連線
      minimum-idle: 5

      # 關鍵！設為 -1 表示：連線失敗時不要立刻終止應用
      # 讓應用繼續嘗試，直到資料庫恢復
      initialization-fail-timeout: -1

      # 連線最大存活時間（毫秒）
      # 30 分鐘後自動關閉並重建連線，避免連線老化問題
      max-lifetime: 1800000

      # 連線閒置超過 10 分鐘就關閉
      idle-timeout: 600000

  # ====== Redis 連線設定 ======
  data:
    redis:
      timeout: 5000        # 連線逾時 5 秒
      lettuce:
        pool:
          max-active: 8    # 最大活躍連線數
          max-idle: 8      # 最大空閒連線數
          min-idle: 2      # 最小空閒連線數
          max-wait: 3000   # 等待可用連線的最大時間（毫秒）

  # ====== MongoDB 連線設定 ======
  # MongoDB 連線重試由 URI 中的參數控制
  # 例如：mongodb://admin:secret123@mongodb:27017/springboot_db
  #        ?authSource=admin
  #        &connectTimeoutMS=10000    ← 連線逾時 10 秒
  #        &serverSelectionTimeoutMS=30000  ← 選擇伺服器逾時 30 秒
  #        &retryWrites=true          ← 自動重試寫入操作
```

### 連線重試的效果

```
情境：PostgreSQL 容器重啟中

[14:30:01] Spring Boot: 嘗試連線 PostgreSQL... ❌ Connection refused
[14:30:04] HikariCP: 連線失敗，3 秒後重試...
[14:30:07] Spring Boot: 嘗試連線 PostgreSQL... ❌ Connection refused
[14:30:10] HikariCP: 連線失敗，3 秒後重試...
[14:30:15] PostgreSQL 容器重啟完成 ✅
[14:30:16] Spring Boot: 嘗試連線 PostgreSQL... ✅ 連線成功！
[14:30:16] 應用繼續正常運作，使用者完全無感
```

---

## 8.7 開發環境 vs 生產環境

### 為什麼要分開？

開發環境和生產環境的需求完全不同：

| 面向 | 開發環境 | 生產環境 |
|------|---------|---------|
| 目標 | 快速開發、方便除錯 | 穩定、安全、高效能 |
| 程式碼 | 掛載本機目錄，支援熱重載 | 打包進映像檔，不會改變 |
| 資源 | 盡量少用（筆電也能跑） | 充足資源、設定限制 |
| 除錯 | 開啟除錯端口、詳細日誌 | 關閉除錯、精簡日誌 |
| 密碼 | 簡單密碼方便開發 | 複雜密碼 + Secrets 管理 |

### Docker Compose 的檔案載入機制

```
docker compose up
  │
  ├── 1. 讀取 docker-compose.yml          ← 基礎配置（永遠讀取）
  │
  └── 2. 讀取 docker-compose.override.yml  ← 覆疊配置（自動讀取，如果存在的話）
         覆蓋或補充基礎配置中的設定
```

> **💡 關鍵觀念：override 檔案是「合併」，不是「取代」**
>
> `docker-compose.override.yml` 中的設定會和 `docker-compose.yml` **合併**。
> 如果兩個檔案都有同一個 key，override 的值會覆蓋基礎的值；如果 override 有新的 key，會被加進去。

### docker-compose.override.yml（開發覆疊）

```yaml
# docker-compose.override.yml
# ============================================================
# 開發環境專用配置
# 這個檔案會被 docker compose up 自動載入
# 不需要用 -f 參數指定
# ============================================================

services:
  app:
    build:
      context: .
      target: builder    # 使用多階段建構的中間層，方便除錯
                          # 因為中間層還有編譯工具和原始碼

    volumes:
      - ./src:/app/src    # 🔑 關鍵！掛載原始碼目錄
                          # 修改本機的 src/ 會立即反映到容器內
                          # 搭配 Spring DevTools 可以實現熱重載

    environment:
      # 啟用 Spring DevTools 熱重載
      # 修改 Java 檔案 → 自動重新編譯 → 自動重啟應用
      SPRING_DEVTOOLS_RESTART_ENABLED: "true"

      # JVM 除錯設定
      # -Xms128m -Xmx256m: 開發時用較少記憶體
      # -agentlib:jdwp=...: 開啟 Java 遠端除錯
      #   transport=dt_socket: 使用 Socket 傳輸
      #   server=y: 等待除錯器連接
      #   suspend=n: 不要等除錯器連接就先啟動
      #   address=*:5005: 在 5005 端口等待除錯器
      JAVA_OPTS: >-
        -Xms128m -Xmx256m
        -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005

    ports:
      - "8080:8080"   # 應用端口
      - "5005:5005"   # 遠端除錯端口（VS Code / IntelliJ 可以連接這個端口進行除錯）
```

### docker-compose.prod.yml（生產配置）

```yaml
# docker-compose.prod.yml
# ============================================================
# 生產環境專用配置
# 使用方式：docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d
# 注意：這個檔案不會自動載入，需要用 -f 明確指定
# ============================================================

services:
  app:
    # 🔑 生產環境不用 build，而是拉取已建構好的映像檔
    # ${VERSION:-latest} 表示：使用環境變數 VERSION 的值，如果沒設定就用 latest
    image: myregistry.com/myapp:${VERSION:-latest}

    # 資源限制：防止任何一個容器吃掉所有系統資源
    deploy:
      resources:
        limits:
          cpus: "2.0"       # 最多使用 2 個 CPU 核心
          memory: 1G        # 最多使用 1GB 記憶體（超過會被 OOM Kill）
        reservations:
          cpus: "1.0"       # 保證至少有 1 個 CPU 核心
          memory: 512M      # 保證至少有 512MB 記憶體
      replicas: 2           # 啟動 2 個副本做負載均衡

    environment:
      # 生產環境 JVM 優化
      # -Xms512m: 預先配置 512MB（減少動態擴展的開銷）
      # -Xmx1g: 最大 1GB（配合 memory limit）
      # -XX:+UseG1GC: 使用 G1 垃圾回收器（適合大堆疊）
      # -XX:MaxGCPauseMillis=200: GC 暫停時間不超過 200ms
      JAVA_OPTS: "-Xms512m -Xmx1g -XX:+UseG1GC -XX:MaxGCPauseMillis=200"

    # 日誌配置：防止日誌撐爆磁碟
    logging:
      driver: json-file     # 使用 JSON 格式記錄日誌
      options:
        max-size: "10m"     # 每個日誌檔最大 10MB
        max-file: "3"       # 最多保留 3 個日誌檔（總共最多 30MB）

    # 生產環境不暴露除錯端口
    ports:
      - "8080:8080"
    # 注意：沒有 5005 除錯端口

  postgres:
    deploy:
      resources:
        limits:
          memory: 1G        # PostgreSQL 最多用 1GB

    # 生產環境不對外暴露資料庫端口！
    # 只有同一個 Docker Network 內的容器可以存取
    ports: []   # 清空端口映射

    logging:
      driver: json-file
      options:
        max-size: "10m"
        max-file: "3"

  mongodb:
    deploy:
      resources:
        limits:
          memory: 1G

    ports: []   # 生產環境不對外暴露

    logging:
      driver: json-file
      options:
        max-size: "10m"
        max-file: "3"

  redis:
    deploy:
      resources:
        limits:
          memory: 512M      # Redis 是記憶體資料庫，需要嚴格限制

    ports: []   # 生產環境不對外暴露

    logging:
      driver: json-file
      options:
        max-size: "5m"
        max-file: "3"
```

### 如何啟動不同環境？

```bash
# ====== 開發環境 ======
# 自動讀取 docker-compose.yml + docker-compose.override.yml
docker compose up -d
```

預期輸出：
```
[+] Running 5/5
 ✔ Network spring-boot-demo_backend  Created                0.1s
 ✔ Volume "spring-boot-demo_postgres-data"  Created         0.0s
 ✔ Volume "spring-boot-demo_mongodb-data"   Created         0.0s
 ✔ Volume "spring-boot-demo_redis-data"     Created         0.0s
 ✔ Container redis-dev                Started               0.5s
 ✔ Container mongodb-dev              Started               0.5s
 ✔ Container postgres-dev             Started               0.5s
 ✔ Container spring-app               Started               1.2s
```

```bash
# ====== 生產環境 ======
# 明確指定兩個檔案（不會讀取 override）
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

預期輸出：
```
[+] Running 5/5
 ✔ Network spring-boot-demo_backend  Created                0.1s
 ✔ Container redis-dev               Started                0.4s
 ✔ Container mongodb-dev             Started                0.5s
 ✔ Container postgres-dev            Started                0.5s
 ✔ Container spring-app-1            Started                1.0s
 ✔ Container spring-app-2            Started                1.1s
```

> **💡 注意**：生產環境有兩個 app 容器（spring-app-1 和 spring-app-2），因為我們設了 `replicas: 2`。

---

## 8.8 監控與日誌

### 查看服務日誌

```bash
# 查看所有服務的日誌（即時跟隨）
docker compose logs -f
```

預期輸出：
```
postgres-dev  | 2024-01-15 10:00:01 LOG:  database system is ready to accept connections
mongodb-dev   | {"t":{"$date":"2024-01-15T10:00:02"},"msg":"Waiting for connections","port":27017}
redis-dev     | 1:M 15 Jan 2024 10:00:01.234 * Ready to accept connections tcp
spring-app    | 2024-01-15 10:00:15 INFO  --- [main] c.e.demo.DemoApplication: Started DemoApplication in 12.345 seconds
```

```bash
# 只看特定服務的日誌
docker compose logs -f app
```

預期輸出：
```
spring-app  | 2024-01-15 10:00:03 INFO  --- [main] c.e.demo.DemoApplication: Starting DemoApplication
spring-app  | 2024-01-15 10:00:05 INFO  --- [main] o.s.b.w.embedded.tomcat.TomcatWebServer: Tomcat started on port 8080
spring-app  | 2024-01-15 10:00:06 INFO  --- [main] o.s.d.r.c.RepositoryConfigurationDelegate: Bootstrapping Spring Data JPA
spring-app  | 2024-01-15 10:00:08 INFO  --- [main] com.zaxxer.hikari.HikariDataSource: HikariPool-1 - Starting...
spring-app  | 2024-01-15 10:00:09 INFO  --- [main] com.zaxxer.hikari.HikariDataSource: HikariPool-1 - Start completed.
spring-app  | 2024-01-15 10:00:15 INFO  --- [main] c.e.demo.DemoApplication: Started DemoApplication in 12.345 seconds
```

```bash
# 只看最後 50 行（不即時跟隨）
docker compose logs --tail 50 app
```

```bash
# 顯示時間戳
docker compose logs -f --timestamps app
```

預期輸出：
```
2024-01-15T10:00:15.123456Z spring-app  | INFO  --- [main] c.e.demo.DemoApplication: Started DemoApplication
```

### 資源使用監控

```bash
# 即時監控所有容器的資源使用
docker stats
```

預期輸出：
```
CONTAINER ID   NAME           CPU %     MEM USAGE / LIMIT     MEM %     NET I/O           BLOCK I/O
a1b2c3d4e5f6   spring-app     2.50%     384.2MiB / 512MiB     75.04%    1.2MB / 800KB     50MB / 10MB
b2c3d4e5f6a1   postgres-dev   0.30%     85.4MiB / 1GiB        8.34%     500KB / 300KB     100MB / 20MB
c3d4e5f6a1b2   mongodb-dev    0.45%     120.6MiB / 1GiB       11.78%    200KB / 100KB     80MB / 15MB
d4e5f6a1b2c3   redis-dev      0.10%     12.3MiB / 256MiB      4.80%     100KB / 50KB      5MB / 2MB
```

> **💡 讀懂 docker stats**
>
> - **CPU %**：CPU 使用率。100% = 使用一個完整核心
> - **MEM USAGE / LIMIT**：實際使用記憶體 / 設定的記憶體上限
> - **MEM %**：記憶體使用率。如果接近 100%，容器可能被 OOM Kill
> - **NET I/O**：網路 輸入 / 輸出
> - **BLOCK I/O**：磁碟 讀取 / 寫入

```bash
# 只監控特定容器，並且只顯示一次（不持續更新）
docker stats --no-stream spring-app postgres-dev mongodb-dev redis-dev
```

預期輸出：
```
CONTAINER ID   NAME           CPU %     MEM USAGE / LIMIT     MEM %
a1b2c3d4e5f6   spring-app     1.20%     380.5MiB / 512MiB     74.32%
b2c3d4e5f6a1   postgres-dev   0.15%     82.1MiB / 1GiB        8.02%
c3d4e5f6a1b2   mongodb-dev    0.22%     118.3MiB / 1GiB       11.55%
d4e5f6a1b2c3   redis-dev      0.05%     11.8MiB / 256MiB      4.61%
```

### 查看服務狀態

```bash
# 查看所有服務的狀態
docker compose ps
```

預期輸出：
```
NAME           IMAGE           COMMAND                  SERVICE    CREATED          STATUS                    PORTS
spring-app     spring-boot-…   "java -jar app.jar"      app        5 minutes ago    Up 5 minutes (healthy)    0.0.0.0:8080->8080/tcp
postgres-dev   postgres:16     "docker-entrypoint.s…"   postgres   5 minutes ago    Up 5 minutes (healthy)    0.0.0.0:5432->5432/tcp
mongodb-dev    mongo:7         "docker-entrypoint.s…"   mongodb    5 minutes ago    Up 5 minutes (healthy)    0.0.0.0:27017->27017/tcp
redis-dev      redis:7-alpine  "docker-entrypoint.s…"   redis      5 minutes ago    Up 5 minutes (healthy)    0.0.0.0:6379->6379/tcp
```

> **💡 注意 STATUS 欄位**
>
> - `Up 5 minutes (healthy)` → ✅ 正常運作，健康檢查通過
> - `Up 5 minutes (unhealthy)` → ⚠️ 容器在跑，但健康檢查失敗
> - `Up 5 minutes (health: starting)` → ⏳ 容器啟動中，還在 start_period 內
> - `Exited (1)` → ❌ 容器已停止，退出碼 1 表示錯誤

---

## 8.9 疑難排解指南

### 問題 1：容器啟動失敗（Container Won't Start）

**症狀**：
```bash
docker compose ps
```
```
NAME           STATUS
spring-app     Exited (1) 30 seconds ago
```

**診斷步驟**：

```bash
# 步驟 1：查看容器日誌
docker compose logs app
```

可能看到的錯誤訊息：
```
spring-app  | Error: Unable to access jarfile /app/app.jar
```
→ **原因**：Dockerfile 中的 COPY 路徑錯誤，或 JAR 檔案沒有正確建構
→ **解決**：確認 Dockerfile 的 COPY 指令和實際檔案路徑一致

```
spring-app  | java.lang.OutOfMemoryError: Java heap space
```
→ **原因**：JVM 記憶體設定不夠
→ **解決**：增加 `JAVA_OPTS` 中的 `-Xmx` 值

```bash
# 步驟 2：嘗試進入容器排查（如果容器還在跑的話）
docker compose exec app sh

# 如果容器已經停止，可以用 run 啟動一個新的
docker compose run --rm app sh
```

```bash
# 步驟 3：查看容器的詳細資訊
docker inspect spring-app
```

### 問題 2：資料庫連線被拒（Database Connection Refused）

**症狀**：
```
spring-app  | com.zaxxer.hikari.pool.HikariPool : HikariPool-1 - Exception during pool initialization.
spring-app  | org.postgresql.util.PSQLException: Connection to postgres:5432 refused.
```

**診斷步驟**：

```bash
# 步驟 1：確認資料庫容器是否正在執行且健康
docker compose ps postgres
```

預期正常輸出：
```
NAME           STATUS
postgres-dev   Up 5 minutes (healthy)
```

如果看到 `Exited` 或 `unhealthy`，先查看資料庫日誌：
```bash
docker compose logs postgres
```

```bash
# 步驟 2：從 app 容器內部測試能否連到資料庫
docker compose exec app sh -c "nc -zv postgres 5432"
```

預期正常輸出：
```
postgres (172.18.0.2:5432) open
```

如果失敗：
```
nc: postgres (172.18.0.2:5432): Connection refused
```
→ **原因**：PostgreSQL 還沒啟動完成，或沒有在同一個網路中
→ **解決**：確認兩個服務都在 `backend` 網路中

```bash
# 步驟 3：確認網路配置
docker network inspect spring-boot-demo_backend
```

預期輸出（重點看 Containers 區段）：
```json
{
    "Name": "spring-boot-demo_backend",
    "Containers": {
        "a1b2c3...": {
            "Name": "spring-app",
            "IPv4Address": "172.18.0.5/16"
        },
        "b2c3d4...": {
            "Name": "postgres-dev",
            "IPv4Address": "172.18.0.2/16"
        },
        "c3d4e5...": {
            "Name": "mongodb-dev",
            "IPv4Address": "172.18.0.3/16"
        },
        "d4e5f6...": {
            "Name": "redis-dev",
            "IPv4Address": "172.18.0.4/16"
        }
    }
}
```

→ 如果某個容器不在列表中，表示它沒有加入這個網路。檢查 `docker-compose.yml` 中的 `networks` 設定。

### 問題 3：Port 已經被占用（Port Already in Use）

**症狀**：
```
Error response from daemon: driver failed programming external connectivity on endpoint postgres-dev:
Bind for 0.0.0.0:5432 failed: port is already allocated
```

**診斷步驟**：

```bash
# 在 Windows 上查看誰在用 5432 端口
netstat -ano | findstr :5432
```

預期輸出：
```
  TCP    0.0.0.0:5432           0.0.0.0:0              LISTENING       12345
```

```bash
# 查看 PID 12345 是什麼程式
tasklist | findstr 12345
```

**解決方案**：

```bash
# 方案 1：停止占用端口的程式
# 如果是另一個 Docker 容器
docker ps | findstr 5432
docker stop <容器ID>

# 方案 2：改用不同的主機端口（修改 docker-compose.yml）
```

```yaml
# 將主機端口改為 5433，容器內仍然是 5432
ports:
  - "5433:5432"    # 用 localhost:5433 從外部連線
```

### 問題 4：記憶體不足（Out of Memory）

**症狀**：
```bash
docker compose ps
```
```
NAME           STATUS
spring-app     Exited (137)    ← 退出碼 137 = 被 OOM Kill
```

或在日誌中看到：
```
spring-app  | Killed
```

**診斷步驟**：

```bash
# 檢查容器被 kill 的原因
docker inspect spring-app | findstr "OOMKilled"
```

預期輸出：
```
"OOMKilled": true
```

**解決方案**：

```yaml
# 方案 1：增加記憶體限制
deploy:
  resources:
    limits:
      memory: 2G      # 從 1G 增加到 2G

# 方案 2：減少 JVM 記憶體使用
environment:
  JAVA_OPTS: "-Xms256m -Xmx768m"  # 確保 Xmx < memory limit
  # 建議 Xmx 設定為 memory limit 的 70-80%
  # 因為 JVM 除了堆疊記憶體，還有 Metaspace、執行緒堆疊等開銷
```

> **💡 記憶體設定經驗法則**
>
> | 容器 memory limit | 建議 -Xmx |
> |-------------------|-----------|
> | 512M | 384M |
> | 1G | 768M |
> | 2G | 1536M |

### 問題 5：Volume 權限問題

**症狀**：
```
postgres-dev  | FATAL: data directory "/var/lib/postgresql/data" has wrong ownership
postgres-dev  | HINT: The server must be started by the user that owns the data directory.
```

或者：
```
mongodb-dev   | ERROR: child process failed, exited with error number 1
mongodb-dev   | To see additional information in this output, start without the "--fork" option.
```

**原因**：Docker Volume 的檔案擁有者和容器內的使用者不匹配。

**解決方案**：

```bash
# 方案 1：刪除資料卷，讓容器重新建立（⚠️ 會遺失所有資料！）
docker compose down -v    # -v 表示同時刪除 volumes
docker compose up -d

# 方案 2：修復權限（進入容器以 root 身份操作）
docker compose exec -u root postgres sh -c "chown -R postgres:postgres /var/lib/postgresql/data"
docker compose restart postgres
```

### 問題速查表

| 症狀 | 可能原因 | 快速解決 |
|------|---------|---------|
| `Exited (1)` | 應用錯誤（設定檔問題、JAR 找不到） | `docker compose logs <服務>` 查看錯誤訊息 |
| `Exited (137)` | OOM Kill（記憶體不足） | 增加 memory limit 或減少 Xmx |
| `Exited (0)` | 正常退出（可能是 command 執行完就結束） | 確認 command 是長駐程式 |
| `Connection refused` | 目標容器未就緒或不在同一網路 | 檢查 healthcheck + networks 設定 |
| `Port already allocated` | 主機上有其他程式在用同樣的端口 | 改用其他主機端口或停止衝突程式 |
| `Permission denied` | Volume 權限不匹配 | `docker compose down -v` 然後重建 |
| `Image not found` | 映像檔名稱拼錯或 registry 無法存取 | 確認映像檔名稱和網路連線 |
| `No space left on device` | Docker 磁碟空間不足 | `docker system prune -a` 清理 |

---

## 8.10 完整啟動驗證（Step by Step）

按照以下步驟，從零開始啟動並驗證整個多容器應用：

### 步驟 1：確認 Docker 環境

```bash
docker --version
docker compose version
```

預期輸出：
```
Docker version 24.0.7, build afdd53b
Docker Compose version v2.23.3
```

### 步驟 2：啟動所有服務

```bash
cd spring-boot-demo
docker compose up -d
```

預期輸出：
```
[+] Running 8/8
 ✔ Network spring-boot-demo_backend        Created         0.1s
 ✔ Volume "spring-boot-demo_postgres-data"  Created         0.0s
 ✔ Volume "spring-boot-demo_mongodb-data"   Created         0.0s
 ✔ Volume "spring-boot-demo_redis-data"     Created         0.0s
 ✔ Container redis-dev                      Started         0.5s
 ✔ Container mongodb-dev                    Started         0.6s
 ✔ Container postgres-dev                   Started         0.6s
 ✔ Container spring-app                     Started         1.2s
```

### 步驟 3：等待所有服務就緒

```bash
# 持續觀察狀態，直到所有服務都顯示 (healthy)
docker compose ps
```

等待約 30-60 秒後，預期輸出：
```
NAME           IMAGE            STATUS                    PORTS
redis-dev      redis:7-alpine   Up 45 seconds (healthy)   0.0.0.0:6379->6379/tcp
mongodb-dev    mongo:7          Up 45 seconds (healthy)   0.0.0.0:27017->27017/tcp
postgres-dev   postgres:16      Up 45 seconds (healthy)   0.0.0.0:5432->5432/tcp
spring-app     spring-boot-…    Up 30 seconds (healthy)   0.0.0.0:8080->8080/tcp
```

> **⏳ 如果 spring-app 顯示 `(health: starting)`**，繼續等待。Spring Boot 啟動通常需要 15-40 秒。

### 步驟 4：驗證應用程式

```bash
# 檢查應用健康狀態
curl http://localhost:8080/actuator/health
```

預期輸出：
```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP",
      "details": {
        "database": "PostgreSQL",
        "validationQuery": "isValid()"
      }
    },
    "mongo": {
      "status": "UP",
      "details": {
        "version": "7.0.4"
      }
    },
    "redis": {
      "status": "UP",
      "details": {
        "version": "7.2.3"
      }
    }
  }
}
```

> **✅ 所有 status 都是 "UP"**，表示 Spring Boot 成功連接了所有三個資料庫！

### 步驟 5：測試 API 功能

```bash
# 建立一個使用者（寫入 PostgreSQL）
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"name": "Alice", "email": "alice@example.com"}'
```

預期輸出：
```json
{
  "id": 1,
  "name": "Alice",
  "email": "alice@example.com",
  "createdAt": "2024-01-15T10:05:30"
}
```

```bash
# 查詢使用者
curl http://localhost:8080/api/users/1
```

預期輸出：
```json
{
  "id": 1,
  "name": "Alice",
  "email": "alice@example.com",
  "createdAt": "2024-01-15T10:05:30"
}
```

### 步驟 6：驗證資料持久化

```bash
# 停止所有服務（但保留資料卷）
docker compose down
```

預期輸出：
```
[+] Running 5/5
 ✔ Container spring-app     Removed         2.1s
 ✔ Container postgres-dev   Removed         0.5s
 ✔ Container mongodb-dev    Removed         0.5s
 ✔ Container redis-dev      Removed         0.3s
 ✔ Network spring-boot-demo_backend  Removed  0.1s
```

```bash
# 重新啟動
docker compose up -d

# 等待所有服務就緒後，再次查詢之前建立的使用者
curl http://localhost:8080/api/users/1
```

預期輸出（資料還在！）：
```json
{
  "id": 1,
  "name": "Alice",
  "email": "alice@example.com",
  "createdAt": "2024-01-15T10:05:30"
}
```

> **✅ 資料持久化成功！** 因為資料存在 Docker Volume 中，`docker compose down` 不會刪除 Volume。
> 只有 `docker compose down -v` 才會刪除 Volume（同時刪除所有資料）。

### 步驟 7：查看資源使用

```bash
docker stats --no-stream
```

預期輸出：
```
CONTAINER ID   NAME           CPU %     MEM USAGE / LIMIT     MEM %
a1b2c3d4e5f6   spring-app     1.50%     380MiB / 512MiB       74.22%
b2c3d4e5f6a1   postgres-dev   0.20%     85MiB / 1GiB          8.30%
c3d4e5f6a1b2   mongodb-dev    0.35%     120MiB / 1GiB         11.72%
d4e5f6a1b2c3   redis-dev      0.05%     12MiB / 256MiB        4.69%
```

---

## 8.11 實用操作技巧

### 只重建特定服務

```bash
# 修改了 Java 程式碼後，只重建 app（不影響資料庫）
docker compose up -d --build app
```

預期輸出：
```
[+] Running 1/1
 ✔ Container spring-app  Started         2.3s
```

> **💡 為什麼只重建 app？** 因為資料庫容器用的是官方映像檔（不需要 build），
> 而且重建資料庫會導致短暫斷線。只重建 app 服務最安全快速。

### 強制重建所有服務

```bash
# 當映像檔或設定有大改動時使用
docker compose up -d --build --force-recreate
```

### 查看特定容器的即時日誌

```bash
# -f 表示 follow（即時跟隨新的日誌）
# --since 5m 表示只顯示最近 5 分鐘的日誌
docker compose logs -f --since 5m app
```

### 進入容器排查

```bash
# 進入 PostgreSQL 容器
docker compose exec postgres psql -U admin -d springboot_db

# 在 psql 中執行 SQL
# springboot_db=# SELECT * FROM users;
# springboot_db=# \q    ← 離開 psql
```

```bash
# 進入 MongoDB 容器
docker compose exec mongodb mongosh -u admin -p secret123 --authenticationDatabase admin

# 在 mongosh 中
# > use springboot_db
# > db.sessions.find()
# > exit    ← 離開 mongosh
```

```bash
# 進入 Redis 容器
docker compose exec redis redis-cli -a secret123

# 在 redis-cli 中
# > KEYS *
# > GET some-key
# > exit    ← 離開 redis-cli
```

---

## 8.12 實作練習

### 練習 1：啟動與驗證（基礎）

1. 使用 `docker compose up -d` 啟動所有服務
2. 用 `docker compose ps` 確認所有服務都是 `(healthy)`
3. 用 `curl` 測試 `/actuator/health`，確認三個資料庫都 `UP`
4. 透過 API 建立一個使用者，然後查詢確認

### 練習 2：資料持久化驗證（中級）

1. 建立 3 個使用者
2. 執行 `docker compose down`（不加 `-v`）
3. 重新 `docker compose up -d`
4. 查詢 3 個使用者是否都還在
5. 再試一次 `docker compose down -v`，然後啟動並查詢——資料消失了嗎？

### 練習 3：監控與除錯（中級）

1. 啟動所有服務後，使用 `docker stats` 觀察各容器資源使用
2. 使用 `docker compose logs -f` 觀察即時日誌
3. 進入 PostgreSQL 容器，用 psql 直接查詢資料表
4. 嘗試停止 PostgreSQL：`docker compose stop postgres`，然後觀察 app 的日誌變化
5. 重新啟動 PostgreSQL：`docker compose start postgres`，觀察 app 是否自動恢復

### 練習 4：生產環境模擬（進階）

1. 建立 `docker-compose.prod.yml`，加入資源限制和日誌配置
2. 用 `docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d` 啟動
3. 用 `docker stats` 確認資源限制是否生效
4. 觀察日誌輪替是否正常運作

### 練習 5：故障排除（進階）

1. 故意把 `docker-compose.yml` 中 PostgreSQL 的密碼改錯（app 和 postgres 的密碼不一致）
2. 啟動服務，觀察 app 的日誌錯誤訊息
3. 修正密碼後，只重建 app 服務（不重建 postgres）
4. 確認一切恢復正常

---

[← 上一章：Spring Boot 與 Docker](07-spring-boot-docker.md) | [下一章：DevContainer →](09-devcontainer.md)
