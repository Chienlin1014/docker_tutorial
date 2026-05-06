# 第四章：Docker Compose

## 前言

到目前為止，我們都是用 `docker run` 一次啟動一個容器。
但在實際專案中，你的應用通常需要**多個服務一起運作**：

- Spring Boot 應用程式
- PostgreSQL 資料庫
- MongoDB
- Redis 快取

如果要手動啟動和管理這些容器，你需要打一堆又長又複雜的命令。
**Docker Compose** 讓你用一個 YAML 檔案就能管理所有服務。

---

## 沒有 Docker Compose 的痛苦

假設你要手動啟動一個 Spring Boot + PostgreSQL + Redis 的環境：

```bash
# 😰 步驟 1: 建立網路
docker network create myapp-net

# 😰 步驟 2: 啟動 PostgreSQL
docker run -d \
  --name postgres \
  --network myapp-net \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=secret123 \
  -e POSTGRES_DB=mydb \
  -p 5432:5432 \
  -v postgres-data:/var/lib/postgresql/data \
  postgres:16

# 😰 步驟 3: 等 PostgreSQL 啟動好...

# 😰 步驟 4: 啟動 Redis
docker run -d \
  --name redis \
  --network myapp-net \
  -p 6379:6379 \
  -v redis-data:/data \
  redis:7-alpine redis-server --requirepass secret123 --appendonly yes

# 😰 步驟 5: 啟動應用
docker run -d \
  --name app \
  --network myapp-net \
  -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/mydb \
  -e SPRING_DATASOURCE_USERNAME=admin \
  -e SPRING_DATASOURCE_PASSWORD=secret123 \
  -e SPRING_DATA_REDIS_HOST=redis \
  -e SPRING_DATA_REDIS_PASSWORD=secret123 \
  myapp:latest

# 😰 關閉時要一個一個停止和刪除...
docker stop app postgres redis
docker rm app postgres redis
docker network rm myapp-net
```

6 行 90+ 個參數！容易打錯，也不方便分享給團隊。

## 使用 Docker Compose 的世界

把上面所有東西寫進一個 `docker-compose.yml`：

```bash
# 😊 啟動所有服務
docker compose up -d

# 😊 關閉所有服務
docker compose down
```

**一行搞定！** 而且配置檔可以放在 Git 中和團隊共享。

---

## docker-compose.yml 結構詳解

讓我們從零開始，一個欄位一個欄位地學習：

### 最簡結構

```yaml
services:
  服務名稱:
    image: 映像檔名稱
```

這就是最簡單的 Compose 檔案了。讓我們一步步加入更多配置。

### 完整結構（逐欄位解說）

```yaml
# services: 定義所有服務（每個服務 = 一個容器）
services:

  # 服務名稱（你自己取的，會當作容器的 hostname）
  app:
    # ===== 映像檔來源（二選一）=====

    # 方式 1: 使用現成的映像檔
    image: eclipse-temurin:21-jdk

    # 方式 2: 從 Dockerfile 建構
    build:
      context: .              # Dockerfile 所在的目錄
      dockerfile: Dockerfile  # Dockerfile 的檔案名稱（預設就是 Dockerfile）

    # ===== 容器設定 =====

    # 指定容器名稱（不設定的話 Docker Compose 會自動命名為 "目錄名-服務名-1"）
    container_name: spring-app

    # 端口映射（主機端口:容器端口）
    ports:
      - "8080:8080"           # 主機 8080 → 容器 8080
      - "5005:5005"           # 可以映射多個端口

    # 環境變數（兩種寫法都可以）
    environment:
      # 寫法 1: key: value
      SPRING_PROFILES_ACTIVE: docker
      JAVA_OPTS: "-Xms256m -Xmx512m"
      # 寫法 2: - KEY=value
      # - SPRING_PROFILES_ACTIVE=docker

    # 資料卷掛載
    volumes:
      - app-data:/app/data              # Named Volume
      - ./config:/app/config:ro         # Bind Mount（:ro = 唯讀）

    # 加入的網路
    networks:
      - app-network

    # 依賴關係（啟動順序）
    depends_on:
      postgres:
        condition: service_healthy     # 等待 postgres 健康檢查通過
      redis:
        condition: service_started     # 只需要 redis 啟動就好

    # 重啟策略
    restart: unless-stopped
    # no: 不自動重啟（預設）
    # always: 總是重啟
    # on-failure: 非正常退出時重啟
    # unless-stopped: 除非手動停止，否則總是重啟

    # 健康檢查
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
      interval: 30s        # 每 30 秒檢查一次
      timeout: 10s         # 超過 10 秒算失敗
      retries: 3           # 連續 3 次失敗才標記為 unhealthy
      start_period: 40s    # 容器啟動後等 40 秒再開始檢查

# ===== Volumes 區塊 =====
# 宣告 Named Volumes（Docker 管理的持久化儲存）
volumes:
  app-data:
    driver: local          # 使用本機儲存（預設值）

# ===== Networks 區塊 =====
# 宣告自訂網路
networks:
  app-network:
    driver: bridge         # 橋接網路（預設值）
```

---

## 完整範例：Spring Boot + PostgreSQL + Redis

讓我們看一個真實世界的完整範例，並解釋每一行的用途：

```yaml
services:
  # ==========================================
  # Spring Boot 應用程式
  # ==========================================
  app:
    build:
      context: .
      dockerfile: Dockerfile
    container_name: spring-app
    ports:
      - "8080:8080"
    environment:
      # 資料庫連線（注意：主機名用服務名 "postgres"，不是 localhost）
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/mydb
      SPRING_DATASOURCE_USERNAME: admin
      SPRING_DATASOURCE_PASSWORD: secret123
      # Redis 連線
      SPRING_DATA_REDIS_HOST: redis
      SPRING_DATA_REDIS_PASSWORD: secret123
    depends_on:
      postgres:
        condition: service_healthy    # 等資料庫準備好
      redis:
        condition: service_started
    networks:
      - app-network
    restart: unless-stopped

  # ==========================================
  # PostgreSQL 資料庫
  # ==========================================
  postgres:
    image: postgres:16
    container_name: postgres-dev
    environment:
      POSTGRES_USER: admin            # 建立的超級使用者
      POSTGRES_PASSWORD: secret123    # 超級使用者密碼
      POSTGRES_DB: mydb              # 預設建立的資料庫
      TZ: Asia/Taipei                # 時區
    ports:
      - "5432:5432"                  # 讓主機也能連接（開發方便）
    volumes:
      - postgres-data:/var/lib/postgresql/data    # 資料持久化！
    networks:
      - app-network
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d mydb"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
    restart: unless-stopped

  # ==========================================
  # Redis 快取
  # ==========================================
  redis:
    image: redis:7-alpine
    container_name: redis-dev
    # 啟動命令：設定密碼 + 啟用 AOF 持久化
    command: redis-server --requirepass secret123 --appendonly yes
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data              # Redis 資料持久化
    networks:
      - app-network
    restart: unless-stopped

# 宣告 Named Volumes
volumes:
  postgres-data:       # PostgreSQL 的資料會存在這裡
  redis-data:          # Redis 的 AOF 檔案會存在這裡

# 宣告網路
networks:
  app-network:
    driver: bridge     # 所有服務都在同一個網路中
```

### 網路通訊說明

在同一個 `app-network` 中，服務之間可以用**服務名稱**當作主機名來通訊：

```
┌─────────────────────────────────────────────────────────────┐
│                     app-network                              │
│                                                             │
│  ┌──────────────┐    ┌──────────────┐    ┌──────────────┐  │
│  │     app       │    │   postgres    │    │    redis      │  │
│  │              │    │              │    │              │  │
│  │  連線 PG:     │    │  hostname:   │    │  hostname:   │  │
│  │  postgres:5432│───→│  postgres    │    │  redis       │  │
│  │              │    │  port: 5432  │    │  port: 6379  │  │
│  │  連線 Redis:  │    │              │    │              │  │
│  │  redis:6379  │────│──────────────│───→│              │  │
│  └──────────────┘    └──────────────┘    └──────────────┘  │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

**重點**：Spring Boot 的 application.yml 中，資料庫主機名要用**服務名稱**：

```yaml
# ❌ 錯誤：容器中沒有 localhost 上的 PostgreSQL
spring.datasource.url: jdbc:postgresql://localhost:5432/mydb

# ✅ 正確：用服務名稱
spring.datasource.url: jdbc:postgresql://postgres:5432/mydb
```

---

## Docker Compose 命令完整教學

### 啟動服務

```bash
# 啟動所有服務（背景模式）
docker compose up -d
```

你會看到：
```
[+] Running 4/4
 ✔ Network spring-boot-demo_app-network  Created
 ✔ Container postgres-dev                Started
 ✔ Container redis-dev                   Started
 ✔ Container spring-app                  Started
```

```bash
# 啟動並重新建構映像檔（程式碼有修改時用）
docker compose up -d --build

# 前景啟動（直接看到所有日誌，Ctrl+C 停止）
docker compose up

# 只啟動特定服務（例如只啟動資料庫，應用在 IDE 中跑）
docker compose up -d postgres redis
```

### 查看狀態

```bash
# 查看所有服務狀態
docker compose ps
```

輸出：
```
NAME            IMAGE          COMMAND                  SERVICE     STATUS                   PORTS
postgres-dev    postgres:16    "docker-entrypoint.s…"   postgres    Up 2 minutes (healthy)   0.0.0.0:5432->5432/tcp
redis-dev       redis:7-alpine "docker-entrypoint.s…"   redis      Up 2 minutes             0.0.0.0:6379->6379/tcp
spring-app      spring-boot    "sh -c 'java $JAVA_O…"  app         Up 1 minute              0.0.0.0:8080->8080/tcp
```

### 查看日誌

```bash
# 所有服務的日誌
docker compose logs

# 持續輸出日誌（像 tail -f）
docker compose logs -f

# 特定服務的日誌
docker compose logs app
docker compose logs -f postgres

# 最後 50 行
docker compose logs --tail 50 app

# 組合：持續輸出 app 的日誌，從最後 20 行開始
docker compose logs -f --tail 20 app
```

### 停止服務

```bash
# 停止所有服務（容器停止但不刪除）
docker compose stop

# 停止並刪除所有容器和網路
docker compose down

# 停止並刪除容器、網路、和 Volumes（⚠️ 資料也會刪除）
docker compose down -v

# 停止並刪除容器、網路、映像檔
docker compose down --rmi all
```

**`docker compose down` 各選項對比**：

| 命令 | 刪除容器 | 刪除網路 | 刪除 Volumes | 刪除映像檔 |
|------|---------|---------|-------------|-----------|
| `down` | ✅ | ✅ | ❌ | ❌ |
| `down -v` | ✅ | ✅ | ✅ | ❌ |
| `down --rmi all` | ✅ | ✅ | ❌ | ✅ |
| `down -v --rmi all` | ✅ | ✅ | ✅ | ✅ |

### 管理個別服務

```bash
# 停止特定服務
docker compose stop app

# 重啟特定服務
docker compose restart app

# 只重建並重啟 app（不影響資料庫）
docker compose up -d --build app

# 進入容器
docker compose exec postgres bash
docker compose exec postgres psql -U admin -d mydb

# 在容器中執行一次性命令
docker compose exec app java -version
docker compose exec redis redis-cli -a secret123 PING
```

---

## 進階配置

### 環境變數管理

在正式專案中，密碼不應該直接寫在 docker-compose.yml 裡。有幾種管理方式：

#### 方式 1: .env 檔案（推薦用於開發）

建立 `.env` 檔案（與 `docker-compose.yml` 同目錄）：

```bash
# .env
DB_USER=admin
DB_PASSWORD=my-super-secret-password
DB_NAME=mydb
REDIS_PASSWORD=another-secret
```

在 `docker-compose.yml` 中引用：

```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_USER: ${DB_USER}
      POSTGRES_PASSWORD: ${DB_PASSWORD}
      POSTGRES_DB: ${DB_NAME}
```

> ⚠️ **重要**：把 `.env` 加入 `.gitignore`，絕對不要把密碼提交到 Git！

#### 方式 2: env_file（適合多環境管理）

```yaml
services:
  app:
    env_file:
      - ./config/common.env    # 通用設定
      - ./config/dev.env       # 開發環境特有設定
```

```bash
# config/common.env
TZ=Asia/Taipei
LANG=C.UTF-8

# config/dev.env
SPRING_PROFILES_ACTIVE=dev
DEBUG=true
```

### depends_on 與健康檢查

`depends_on` 控制服務的**啟動順序**，但有三種模式：

```yaml
services:
  app:
    depends_on:
      # 模式 1: 只等啟動（不保證服務就緒）
      redis:
        condition: service_started

      # 模式 2: 等健康檢查通過（推薦用於資料庫！）
      postgres:
        condition: service_healthy

      # 模式 3: 等服務完成退出（適合初始化腳本容器）
      db-migration:
        condition: service_completed_successfully
```

**為什麼資料庫要用 `service_healthy`？**

PostgreSQL 容器啟動後，需要幾秒鐘初始化。如果 Spring Boot 在 PostgreSQL 初始化完成前就嘗試連線，會出錯：

```
Connection refused: localhost:5432
```

`service_healthy` 會等到 `pg_isready` 回報 PostgreSQL 已經可以接受連線了。

### 資源限制

```yaml
services:
  app:
    deploy:
      resources:
        # 上限
        limits:
          cpus: "1.0"       # 最多使用 1 個 CPU
          memory: 512M      # 最多使用 512MB 記憶體
        # 保留（確保至少有這麼多資源）
        reservations:
          cpus: "0.5"
          memory: 256M
```

### 多個 Compose 檔案（覆疊配置）

你可以用多個 Compose 檔案來管理不同環境：

```bash
# 基礎配置（所有環境共用）
# docker-compose.yml

# 開發環境配置（自動載入 override 檔案）
# docker-compose.override.yml

# 正式環境配置
# docker-compose.prod.yml
```

```bash
# 開發環境（自動合併 docker-compose.yml + docker-compose.override.yml）
docker compose up -d

# 正式環境（手動指定配置檔）
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

### Profiles（服務分組）

有些工具只在特定情境下需要（例如 pgAdmin 只在除錯時需要）：

```yaml
services:
  app:
    build: .
    # 沒有 profiles → 永遠啟動

  postgres:
    image: postgres:16
    # 沒有 profiles → 永遠啟動

  pgadmin:
    image: dpage/pgadmin4
    profiles:
      - debug              # 只在 debug profile 啟動

  mongo-express:
    image: mongo-express
    profiles:
      - debug              # 只在 debug profile 啟動
```

```bash
# 正常啟動（只有 app 和 postgres）
docker compose up -d

# 包含除錯工具
docker compose --profile debug up -d
```

### YAML Anchors（共享配置）

當多個服務有相同的配置時，可以用 YAML anchors 避免重複：

```yaml
# 定義共用配置（x- 開頭的是自訂欄位，Docker Compose 會忽略）
x-common-env: &common-env
  TZ: Asia/Taipei
  LANG: C.UTF-8

x-healthcheck-defaults: &healthcheck-defaults
  interval: 10s
  timeout: 5s
  retries: 5

services:
  app:
    environment:
      <<: *common-env                    # 引用共用環境變數
      SPRING_PROFILES_ACTIVE: dev

  postgres:
    environment:
      <<: *common-env
      POSTGRES_PASSWORD: secret123
    healthcheck:
      test: ["CMD-SHELL", "pg_isready"]
      <<: *healthcheck-defaults          # 引用共用健康檢查設定
```

---

## 常見開發流程

### 流程 1: 只容器化資料庫（本地開發最常用）

開發時，通常資料庫用 Docker 跑，應用在 IDE 中跑（方便除錯）：

```bash
# 只啟動資料庫
docker compose up -d postgres redis mongodb

# 在 IDE 中啟動 Spring Boot（連接 localhost:5432 等）
# 或用 Maven
./mvnw spring-boot:run
```

### 流程 2: 全部容器化（整合測試 / 部署前驗證）

```bash
# 建構並啟動所有服務
docker compose up -d --build

# 測試 API
curl http://localhost:8080/api/users

# 查看日誌排查問題
docker compose logs -f app
```

### 流程 3: 修改程式碼後重新部署

```bash
# 只重建 app 服務（不影響資料庫）
docker compose up -d --build app
```

---

## 實作練習

### 練習 1: PostgreSQL + pgAdmin

建立一個 `docker-compose.yml`，啟動 PostgreSQL 和 pgAdmin 圖形化管理工具：

```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: admin123
      POSTGRES_DB: test_db
    ports:
      - "5432:5432"
    volumes:
      - pg-data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin"]
      interval: 10s
      timeout: 5s
      retries: 5

  pgadmin:
    image: dpage/pgadmin4
    environment:
      PGADMIN_DEFAULT_EMAIL: admin@example.com
      PGADMIN_DEFAULT_PASSWORD: admin123
    ports:
      - "5050:80"
    depends_on:
      postgres:
        condition: service_healthy

volumes:
  pg-data:
```

啟動後：
1. 執行 `docker compose up -d`
2. 開啟 http://localhost:5050
3. 使用 admin@example.com / admin123 登入
4. 新增伺服器連線：Host = `postgres`，Port = `5432`，User = `admin`

### 練習 2: 使用 .env 管理密碼
1. 把練習 1 的密碼改成用 `${DB_PASSWORD}` 引用
2. 建立 `.env` 檔案存放密碼
3. 確認 `.gitignore` 有排除 `.env`
4. 執行 `docker compose up -d` 確認正常運作

### 練習 3: 多服務整合
1. 在練習 1 的基礎上加入 Redis 和 MongoDB
2. 確保所有服務在同一個網路中
3. 所有資料庫都有 Volume 持久化
4. 使用 `docker compose ps` 確認所有服務健康

---

[← 上一章：Dockerfile 撰寫](03-dockerfile.md) | [下一章：SQL 資料庫 →](05-sql-database.md)
