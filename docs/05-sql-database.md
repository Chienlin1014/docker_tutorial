# 第五章：SQL 資料庫 - PostgreSQL

> 🐘 在這一章，我們將學會如何用 Docker 來管理 PostgreSQL 資料庫。從零開始，一步一步帶你理解每個概念、每個指令，以及背後的「為什麼」。

---

## 5.1 為什麼要用 Docker 來跑資料庫？

### 傳統安裝資料庫的痛苦

假設你今天要在電腦上安裝 PostgreSQL，傳統的做法是：

1. 去官網下載安裝程式
2. 執行安裝精靈，選擇版本、設定密碼、配置連接埠
3. 配置環境變數（PATH）
4. 啟動 PostgreSQL 服務
5. 祈禱不要跟已經安裝的 MySQL 衝突…

這個過程有幾個痛點：

| 問題 | 描述 |
|------|------|
| 🔧 安裝複雜 | 不同作業系統安裝方式不同，Windows/macOS/Linux 各有各的坑 |
| 🔀 版本衝突 | 專案 A 要 PostgreSQL 14，專案 B 要 PostgreSQL 16，怎麼辦？ |
| 🧹 難以清除 | 解除安裝後常常殘留設定檔、資料目錄，不乾不淨 |
| 👥 團隊不一致 | 你用 16.2 版，同事用 16.0 版，莫名其妙出現 bug |
| 🔄 難以重現 | 「在我的電腦上可以跑啊？」——經典名場面 |

### Docker 如何解決這些問題

> 🏠 **生活化比喻**：傳統安裝就像在自家廚房裝修——你需要拆牆、配管線、買設備，搞砸了很難復原。Docker 就像叫外送——你只要說「我要一份 PostgreSQL 16」，它就整套送到你面前，不用的時候直接整組丟掉，廚房（你的電腦）完全不受影響。

用 Docker 跑資料庫：

```
一行指令 → 資料庫就緒 → 不要了就刪掉 → 電腦完全乾淨
```

### 優點與缺點完整比較

| 面向 | Docker 方式 | 傳統安裝 |
|------|-------------|----------|
| ⏱️ 安裝速度 | 一行指令，30 秒 | 下載 + 安裝精靈，5-15 分鐘 |
| 🔀 多版本共存 | ✅ 輕鬆做到，各容器獨立 | ❌ 需要用不同連接埠和資料目錄，很麻煩 |
| 👥 團隊一致性 | ✅ 大家用同一個映像檔版本 | ❌ 版本、設定可能人人不同 |
| 🧹 清除乾淨 | ✅ 刪容器 + Volume 就乾淨了 | ❌ 殘留設定檔和資料 |
| 🔄 可重現性 | ✅ Docker Compose 檔案就是文檔 | ❌ 需要寫安裝手冊 |
| 📊 生產環境效能 | ⚠️ 有微小開銷（通常可忽略） | ✅ 原生效能 |
| 🛠️ 調試便利性 | ⚠️ 需要 `docker exec` 進入容器 | ✅ 直接操作 |
| 💾 資料管理 | ⚠️ 需要理解 Volume 概念 | ✅ 資料就在磁碟上，直覺 |

> 💡 **結論**：開發和測試環境，強烈建議用 Docker。生產環境則看團隊的運維能力——如果團隊熟悉容器化部署（Kubernetes 等），Docker 也很適合生產環境。

---

## 5.2 啟動你的第一個 PostgreSQL 容器

### 第一步：確認 Docker 正在運行

```bash
docker version
```

**預期輸出：**
```
Client:
 Version:           27.x.x
 API version:       1.47
 ...

Server:
 Engine:
  Version:          27.x.x
  ...
```

> 如果出現 `Cannot connect to the Docker daemon`，請先啟動 Docker Desktop。

### 第二步：拉取 PostgreSQL 映像檔

```bash
docker pull postgres:16
```

**預期輸出：**
```
16: Pulling from library/postgres
a2318d6c47ec: Pull complete
...
Digest: sha256:abc123...
Status: Downloaded newer image for postgres:16
docker.io/library/postgres:16
```

> 🏠 **比喻**：`docker pull` 就像在 App Store 下載一個 App。`postgres:16` 就是「PostgreSQL 16 版」這個 App。

### 第三步：啟動 PostgreSQL 容器

```bash
docker run -d \
  --name postgres-dev \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=secret123 \
  -e POSTGRES_DB=springboot_db \
  -p 5432:5432 \
  postgres:16
```

**預期輸出：**
```
a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6q7r8s9t0u1v2w3x4y5z6a7b8c9d0
```

（這串長長的字串就是容器的 ID，表示啟動成功了！）

**讓我們逐一解釋每個參數：**

| 參數 | 含義 | 比喻 |
|------|------|------|
| `-d` | 背景執行（detached mode） | 讓餐廳在後台運作，你不用站在門口盯著 |
| `--name postgres-dev` | 給容器取個名字 | 幫這家餐廳取名叫「postgres-dev」 |
| `-e POSTGRES_USER=admin` | 設定超級管理員帳號 | 設定餐廳經理的名字 |
| `-e POSTGRES_PASSWORD=secret123` | 設定管理員密碼 | 設定餐廳經理的密碼 |
| `-e POSTGRES_DB=springboot_db` | 自動建立一個資料庫 | 開店時自動準備好第一個包廂 |
| `-p 5432:5432` | 連接埠映射（主機:容器） | 把店內的電話分機接到外面的總機 |
| `postgres:16` | 使用的映像檔 | 使用「PostgreSQL 16 版」的設計藍圖 |

### 第四步：確認容器正在運行

```bash
docker ps
```

**預期輸出：**
```
CONTAINER ID   IMAGE         COMMAND                  CREATED          STATUS          PORTS                    NAMES
a1b2c3d4e5f6   postgres:16   "docker-entrypoint.s…"   10 seconds ago   Up 9 seconds    0.0.0.0:5432->5432/tcp   postgres-dev
```

> ✅ 看到 `STATUS` 是 `Up` 就表示 PostgreSQL 已經在運行了！

### 第五步：連進去試試看

```bash
docker exec -it postgres-dev psql -U admin -d springboot_db
```

**預期輸出：**
```
psql (16.x)
Type "help" for help.

springboot_db=#
```

你現在已經在 PostgreSQL 的互動式介面裡了！試著執行一些 SQL：

```sql
-- 查看目前的資料庫
SELECT current_database();
```

**預期輸出：**
```
 current_database
------------------
 springboot_db
(1 row)
```

```sql
-- 查看目前的使用者
SELECT current_user;
```

**預期輸出：**
```
 current_user
--------------
 admin
(1 row)
```

```sql
-- 離開 psql
\q
```

### 環境變數完整參考

PostgreSQL 官方映像檔支援以下環境變數：

| 變數 | 說明 | 預設值 | 是否必填 |
|------|------|--------|----------|
| `POSTGRES_PASSWORD` | 超級使用者密碼 | 無 | ✅ 必填 |
| `POSTGRES_USER` | 超級使用者名稱 | `postgres` | 選填 |
| `POSTGRES_DB` | 啟動時自動建立的資料庫 | 與 `POSTGRES_USER` 相同 | 選填 |
| `POSTGRES_INITDB_ARGS` | 傳給 `initdb` 的額外參數 | 無 | 選填 |
| `PGDATA` | 資料庫檔案存放路徑 | `/var/lib/postgresql/data` | 選填 |
| `POSTGRES_HOST_AUTH_METHOD` | 認證方式 | `scram-sha-256` | 選填 |

### 🔧 疑難排解

**問題：容器啟動後馬上停止**
```bash
docker logs postgres-dev
```

常見錯誤訊息與解決方法：

| 錯誤訊息 | 原因 | 解決方法 |
|----------|------|----------|
| `Error: Database is uninitialized and superuser password is not specified` | 沒有設定密碼 | 加上 `-e POSTGRES_PASSWORD=你的密碼` |
| `Error: address already in use` | 連接埠 5432 被佔用 | 改用其他連接埠，如 `-p 5433:5432` |
| `FATAL: data directory has wrong ownership` | Volume 權限問題 | 刪除 Volume 後重新建立 |

**問題：連線被拒絕**
```bash
# 確認容器正在運行
docker ps

# 確認連接埠映射正確
docker port postgres-dev
```

**預期輸出：**
```
5432/tcp -> 0.0.0.0:5432
```

---

## 5.3 資料持久化問題 ⭐（超級重要！）

> 🚨 這是使用 Docker 跑資料庫時**最重要**的概念。如果你不理解這個章節，你的資料遲早會消失！

### 先來看一個災難：資料消失了！

讓我們實際演示資料是如何消失的：

**步驟 1：啟動一個沒有 Volume 的 PostgreSQL**
```bash
docker run -d --name pg-test -e POSTGRES_PASSWORD=test postgres:16
```

**預期輸出：**
```
f8a7b6c5d4e3f2a1b0c9d8e7f6a5b4c3d2e1f0a9b8c7d6e5f4a3b2c1d0e9f8
```

**步驟 2：等待資料庫就緒，然後建立資料**
```bash
# 等幾秒讓資料庫初始化完成
docker exec -it pg-test psql -U postgres -c "
CREATE TABLE employees (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100),
    salary NUMERIC(10,2)
);
INSERT INTO employees (name, salary) VALUES
    ('Alice', 85000),
    ('Bob', 72000),
    ('Charlie', 93000);
"
```

**預期輸出：**
```
CREATE TABLE
INSERT 0 3
```

**步驟 3：確認資料存在**
```bash
docker exec -it pg-test psql -U postgres -c "SELECT * FROM employees;"
```

**預期輸出：**
```
 id |  name   |  salary
----+---------+----------
  1 | Alice   | 85000.00
  2 | Bob     | 72000.00
  3 | Charlie | 93000.00
(3 rows)
```

✅ 資料好好的，三筆員工資料都在。

**步驟 4：刪除容器（模擬意外狀況）**
```bash
docker rm -f pg-test
```

**預期輸出：**
```
pg-test
```

**步驟 5：重新啟動一個新的容器**
```bash
docker run -d --name pg-test -e POSTGRES_PASSWORD=test postgres:16
```

**步驟 6：嘗試讀取之前的資料**
```bash
docker exec -it pg-test psql -U postgres -c "SELECT * FROM employees;"
```

**預期輸出：**
```
ERROR:  relation "employees" does not exist
LINE 1: SELECT * FROM employees;
                      ^
```

> 😱 **資料全部消失了！** 三筆員工資料、資料表結構、全部都不見了！

**清理測試容器：**
```bash
docker rm -f pg-test
```

### 為什麼資料會消失？

> 🏠 **比喻**：容器就像沙灘上蓋的沙堡。你可以在沙堡裡放東西（資料），但當海浪來了（`docker rm`），整個沙堡連同裡面的東西都被沖走了。

技術上的解釋：

```
容器的生命週期：

  docker run      →  容器啟動，PostgreSQL 把資料寫在容器內部的檔案系統
      ↓
  資料寫入        →  資料存在容器的「可寫入層」(writable layer)
      ↓
  docker rm       →  容器被刪除，可寫入層一併刪除
      ↓
  資料消失！      →  因為資料只存在容器內部，容器沒了，資料也沒了
```

### 解決方案：使用 Volume（資料捲）

> 🏠 **比喻**：Volume 就像在沙灘旁邊建了一個混凝土保險箱。你的沙堡（容器）可以被海浪沖走，但保險箱（Volume）裡的東西安然無恙。下次你蓋新沙堡時，把保險箱接上去，資料就回來了。

**使用 Named Volume 重新啟動 PostgreSQL：**
```bash
docker run -d \
  --name pg-test \
  -e POSTGRES_PASSWORD=test \
  -v pgdata:/var/lib/postgresql/data \
  postgres:16
```

**注意看新增的這一行：**
```
-v pgdata:/var/lib/postgresql/data
```

| 部分 | 含義 |
|------|------|
| `pgdata` | Volume 的名字（你自己取的） |
| `:` | 分隔符號 |
| `/var/lib/postgresql/data` | 容器內 PostgreSQL 存放資料的路徑 |

**現在重新演示整個流程：**

```bash
# 等幾秒讓資料庫初始化完成，然後建立資料
docker exec -it pg-test psql -U postgres -c "
CREATE TABLE employees (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100),
    salary NUMERIC(10,2)
);
INSERT INTO employees (name, salary) VALUES
    ('Alice', 85000),
    ('Bob', 72000),
    ('Charlie', 93000);
"
```

**預期輸出：**
```
CREATE TABLE
INSERT 0 3
```

```bash
# 確認資料存在
docker exec -it pg-test psql -U postgres -c "SELECT * FROM employees;"
```

**預期輸出：**
```
 id |  name   |  salary
----+---------+----------
  1 | Alice   | 85000.00
  2 | Bob     | 72000.00
  3 | Charlie | 93000.00
(3 rows)
```

```bash
# 刪除容器（這次不怕了！）
docker rm -f pg-test
```

```bash
# 重新啟動，掛載同一個 Volume
docker run -d \
  --name pg-test \
  -e POSTGRES_PASSWORD=test \
  -v pgdata:/var/lib/postgresql/data \
  postgres:16
```

```bash
# 確認資料還在！
docker exec -it pg-test psql -U postgres -c "SELECT * FROM employees;"
```

**預期輸出：**
```
 id |  name   |  salary
----+---------+----------
  1 | Alice   | 85000.00
  2 | Bob     | 72000.00
  3 | Charlie | 93000.00
(3 rows)
```

> 🎉 **資料完整保留！** 容器被刪除了，但資料安全地保存在 Volume 裡。

**清理測試環境：**
```bash
docker rm -f pg-test
docker volume rm pgdata
```

---

## 5.4 Volume 類型詳解：Named Volume vs Bind Mount

Docker 提供兩種主要的資料持久化方式。理解它們的差異非常重要。

### Named Volume（具名資料捲）

```bash
docker run -d \
  --name postgres-dev \
  -v postgres-data:/var/lib/postgresql/data \
  -e POSTGRES_PASSWORD=secret123 \
  postgres:16
```

> 🏠 **比喻**：Named Volume 就像把東西存在銀行的保險箱裡。你知道保險箱的名字（`postgres-data`），但你不需要知道銀行把它放在哪個房間。Docker 自動幫你管理存放位置。

**特點：**
- Docker 自動管理資料存放位置
- 效能最佳（尤其在 Windows/macOS 上）
- 不需要關心檔案路徑
- 適合**生產環境**和**一般開發**

**管理 Named Volume 的指令：**

```bash
# 列出所有 Volume
docker volume ls
```

**預期輸出：**
```
DRIVER    VOLUME NAME
local     postgres-data
```

```bash
# 查看 Volume 的詳細資訊
docker volume inspect postgres-data
```

**預期輸出：**
```json
[
    {
        "CreatedAt": "2024-01-15T10:30:00+08:00",
        "Driver": "local",
        "Labels": null,
        "Mountpoint": "/var/lib/docker/volumes/postgres-data/_data",
        "Name": "postgres-data",
        "Options": null,
        "Scope": "local"
    }
]
```

```bash
# 刪除指定的 Volume（小心！資料會永久消失！）
docker volume rm postgres-data
```

**預期輸出：**
```
postgres-data
```

```bash
# 刪除所有「沒有被任何容器使用」的 Volume
docker volume prune
```

**預期輸出：**
```
WARNING! This will remove anonymous local volumes not used by at least one container.
Are you sure you want to continue? [y/N] y
Deleted Volumes:
abc123def456
xyz789ghi012

Total reclaimed space: 250MB
```

### Bind Mount（綁定掛載）

```bash
docker run -d \
  --name postgres-dev \
  -v ./my-pg-data:/var/lib/postgresql/data \
  -e POSTGRES_PASSWORD=secret123 \
  postgres:16
```

> 🏠 **比喻**：Bind Mount 就像把東西存在你家客廳的櫃子裡。你清楚知道東西放在哪裡（`./my-pg-data` 資料夾），可以隨時打開櫃子直接查看、修改。

**特點：**
- 資料存在你指定的目錄裡
- 可以直接在主機上查看和編輯檔案
- 適合開發時需要直接操作檔案的場景（如初始化腳本）
- ⚠️ 在 Windows/macOS 上效能較差

### 視覺化比較

```
Named Volume                           Bind Mount
═══════════                           ══════════

┌─────────────┐                     ┌─────────────┐
│   容器      │                     │   容器      │
│ PostgreSQL  │                     │ PostgreSQL  │
│             │                     │             │
│  /var/lib/  │                     │  /var/lib/  │
│  postgresql │                     │  postgresql │
│  /data      │                     │  /data      │
└──────┬──────┘                     └──────┬──────┘
       │                                   │
       ▼                                   ▼
┌──────────────┐                   ┌───────────────┐
│ Docker 管理  │                   │  你的電腦     │
│ 的儲存空間   │                   │  ./my-pg-data │
│              │                   │  目錄裡的檔案 │
│ （你看不到   │                   │              │
│  實際位置）  │                   │ （你可以直接  │
│              │                   │  看到和編輯） │
└──────────────┘                   └───────────────┘
```

### 什麼時候用哪個？

| 場景 | 推薦方式 | 原因 |
|------|----------|------|
| PostgreSQL 資料存儲 | Named Volume | 效能好，Docker 自動管理 |
| 初始化 SQL 腳本 | Bind Mount | 你需要在主機上編輯 .sql 檔案 |
| 自訂配置檔 | Bind Mount | 你需要直接修改設定檔 |
| 生產環境資料 | Named Volume | 穩定、效能好 |
| 備份用途 | Named Volume + pg_dump | 用指令備份比較可靠 |

> ⚠️ **Windows/macOS 使用者注意**：PostgreSQL 的資料目錄建議使用 Named Volume，因為 Bind Mount 在這些平台上透過虛擬機轉換，效能會明顯下降。

---

## 5.5 用 Docker Compose 管理 PostgreSQL

### 為什麼要用 Docker Compose？

到目前為止，我們都是用 `docker run` 加上一大堆參數來啟動容器。這有幾個問題：

1. 指令太長，容易打錯
2. 參數不好記
3. 沒有版本控制（指令寫在哪裡？）
4. 團隊成員要怎麼知道這些設定？

> 🏠 **比喻**：`docker run` 就像用口頭跟裝修工人說「這裡要刷白色、那裡要裝木地板」——容易漏掉東西。Docker Compose 就像一份正式的裝修設計圖——所有細節都寫得清清楚楚，誰來看都能照著做。

### 完整的 Docker Compose 設定（逐行詳解）

建立 `docker-compose.yml`：

```yaml
# docker-compose.yml

services:                              # 定義所有要啟動的服務
  postgres:                            # 服務名稱（也是容器間的主機名稱）
    image: postgres:16                 # 使用 PostgreSQL 16 版映像檔
    container_name: postgres-dev       # 固定容器名稱，方便操作

    environment:                       # 環境變數（等同 docker run 的 -e）
      POSTGRES_USER: admin            # 資料庫管理員帳號
      POSTGRES_PASSWORD: secret123    # 資料庫管理員密碼
      POSTGRES_DB: springboot_db      # 自動建立的資料庫名稱
      TZ: Asia/Taipei                 # 時區設定，讓時間戳記正確

    ports:                             # 連接埠映射（等同 docker run 的 -p）
      - "5432:5432"                   # 主機 5432 → 容器 5432

    volumes:                           # 資料捲掛載（等同 docker run 的 -v）
      - postgres-data:/var/lib/postgresql/data       # 資料持久化
      - ./init-scripts:/docker-entrypoint-initdb.d   # 初始化腳本

    healthcheck:                       # 健康檢查：Docker 會定期確認資料庫是否正常
      test: ["CMD-SHELL", "pg_isready -U admin -d springboot_db"]
      interval: 10s                   # 每 10 秒檢查一次
      timeout: 5s                     # 每次檢查最多等 5 秒
      retries: 5                      # 連續失敗 5 次才算不健康
      start_period: 30s               # 啟動後前 30 秒不算失敗（給初始化時間）

    restart: unless-stopped            # 除非手動停止，否則永遠自動重啟

volumes:                               # 宣告 Named Volume
  postgres-data:                       # 建立名為 postgres-data 的 Volume
    driver: local                      # 使用本機儲存驅動（預設值）
```

### 健康檢查的重要性

`healthcheck` 這個設定非常關鍵，讓我們詳細解釋：

```
pg_isready -U admin -d springboot_db
```

這個指令的意思是：「用 admin 帳號嘗試連線到 springboot_db 資料庫，看看資料庫是否準備好接受連線了。」

```
健康檢查的時間軸：

0s         30s        40s        50s        60s
|──────────|──────────|──────────|──────────|
 啟動中...   第一次檢查  第二次檢查  第三次檢查
 （不檢查）  ✅ healthy  ✅         ✅
             ❌ 再等等   ❌ 再等等   ❌ → 標記 unhealthy
```

**為什麼需要健康檢查？** 因為 PostgreSQL 容器「啟動了」不代表「準備好了」。資料庫啟動後需要時間初始化，`healthcheck` 確保其他依賴的服務（例如 Spring Boot）在資料庫真正就緒後才開始連線。

### 啟動與管理

```bash
# 啟動（第一次會自動拉取映像檔）
docker compose up -d
```

**預期輸出：**
```
[+] Running 2/2
 ✔ Network default         Created                                      0.1s
 ✔ Container postgres-dev  Started                                      0.5s
```

```bash
# 查看容器狀態（包含健康檢查結果）
docker compose ps
```

**預期輸出：**
```
NAME            IMAGE         COMMAND                  SERVICE    CREATED          STATUS                    PORTS
postgres-dev    postgres:16   "docker-entrypoint.s…"   postgres   30 seconds ago   Up 29 seconds (healthy)   0.0.0.0:5432->5432/tcp
```

> ✅ 看到 `(healthy)` 就表示資料庫已經完全就緒了！

```bash
# 查看日誌（看看資料庫啟動過程）
docker compose logs postgres
```

**預期輸出：**
```
postgres-dev  | PostgreSQL init process complete; ready for start up.
postgres-dev  |
postgres-dev  | 2024-01-15 10:30:00.000 CST [1] LOG:  starting PostgreSQL 16.x
postgres-dev  | 2024-01-15 10:30:00.000 CST [1] LOG:  listening on IPv4 address "0.0.0.0", port 5432
postgres-dev  | 2024-01-15 10:30:00.000 CST [1] LOG:  database system is ready to accept connections
```

```bash
# 停止服務（保留資料）
docker compose down
```

**預期輸出：**
```
[+] Running 2/2
 ✔ Container postgres-dev  Removed                                      0.5s
 ✔ Network default         Removed                                      0.1s
```

```bash
# 停止服務並刪除所有資料（⚠️ 小心！）
docker compose down -v
```

**預期輸出：**
```
[+] Running 3/3
 ✔ Container postgres-dev  Removed                                      0.5s
 ✔ Volume postgres-data    Removed                                      0.0s
 ✔ Network default         Removed                                      0.1s
```

> ⚠️ `-v` 選項會刪除 Volume，也就是**永久刪除所有資料**！除非你確定要從頭來過，否則不要用！

---

## 5.6 初始化腳本：自動建表和填資料

### `/docker-entrypoint-initdb.d/` 是什麼？

PostgreSQL 官方映像檔提供了一個強大的機制：你可以把 `.sql` 或 `.sh` 檔案放進 `/docker-entrypoint-initdb.d/` 目錄裡，**在資料庫第一次啟動時**，Docker 會自動按照檔名的字母順序執行這些檔案。

> 🏠 **比喻**：這就像新餐廳開業時的「開業準備清單」。裝修工人（Docker）會按照清單順序，把桌椅（資料表）擺好、把菜單（種子資料）準備好——但只在第一次開業時做這些事。之後每天開門營業，就不會再重新擺桌椅了。

### 執行規則

```
重要規則：
1. ✅ 只在「首次啟動」（Volume 裡沒有資料）時執行
2. ✅ 按照檔名的字母/數字順序執行（所以建議用 01-、02-、03- 開頭）
3. ✅ 支援 .sql 檔案和 .sh 腳本
4. ❌ 如果 Volume 已經有資料，所有初始化腳本都會被跳過
5. ❌ 如果任何一個腳本執行失敗，容器會停止啟動
```

### 建立初始化腳本的完整範例

**目錄結構：**
```
你的專案/
├── docker-compose.yml
└── init-scripts/
    ├── 01-create-tables.sql      # 第一步：建立資料表
    ├── 02-create-indexes.sql     # 第二步：建立索引
    ├── 03-seed-data.sql          # 第三步：填入預設資料
    └── 04-create-functions.sql   # 第四步：建立函式
```

**01-create-tables.sql（建立資料表）：**
```sql
-- ============================================
-- 01-create-tables.sql
-- 建立應用程式所需的所有資料表
-- ============================================

-- 使用者資料表
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(100),
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 文章資料表
CREATE TABLE IF NOT EXISTS posts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    content TEXT,
    status VARCHAR(20) DEFAULT 'draft' CHECK (status IN ('draft', 'published', 'archived')),
    view_count INTEGER DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 留言資料表
CREATE TABLE IF NOT EXISTS comments (
    id BIGSERIAL PRIMARY KEY,
    post_id BIGINT NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 標籤資料表
CREATE TABLE IF NOT EXISTS tags (
    id SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

-- 文章與標籤的多對多關聯表
CREATE TABLE IF NOT EXISTS post_tags (
    post_id BIGINT NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
    tag_id INTEGER NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
    PRIMARY KEY (post_id, tag_id)
);

RAISE NOTICE '✅ 所有資料表建立完成！';
```

**02-create-indexes.sql（建立索引以提升查詢效能）：**
```sql
-- ============================================
-- 02-create-indexes.sql
-- 建立索引以提升查詢效能
-- ============================================

CREATE INDEX IF NOT EXISTS idx_posts_user_id ON posts(user_id);
CREATE INDEX IF NOT EXISTS idx_posts_status ON posts(status);
CREATE INDEX IF NOT EXISTS idx_posts_created_at ON posts(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_comments_post_id ON comments(post_id);
CREATE INDEX IF NOT EXISTS idx_comments_user_id ON comments(user_id);

RAISE NOTICE '✅ 所有索引建立完成！';
```

**03-seed-data.sql（填入測試用的預設資料）：**
```sql
-- ============================================
-- 03-seed-data.sql
-- 填入開發和測試用的種子資料
-- ============================================

-- 插入使用者
INSERT INTO users (username, email, password_hash, display_name) VALUES
    ('alice',   'alice@example.com',   '$2a$10$fakehashalice',   'Alice Wang'),
    ('bob',     'bob@example.com',     '$2a$10$fakehashbob',     'Bob Chen'),
    ('charlie', 'charlie@example.com', '$2a$10$fakehashcharlie', 'Charlie Lin')
ON CONFLICT (username) DO NOTHING;

-- 插入標籤
INSERT INTO tags (name) VALUES
    ('Docker'),
    ('Spring Boot'),
    ('PostgreSQL'),
    ('Java'),
    ('DevOps')
ON CONFLICT (name) DO NOTHING;

-- 插入文章
INSERT INTO posts (user_id, title, content, status) VALUES
    (1, 'Docker 入門教學', '這篇文章將帶你認識 Docker 的基本概念...', 'published'),
    (1, 'Spring Boot 3 新功能', '讓我們來看看 Spring Boot 3 帶來了哪些新功能...', 'published'),
    (2, 'PostgreSQL 效能調優', '資料庫效能調優是每個後端工程師的必修課...', 'draft'),
    (3, 'DevOps 實踐指南', '持續整合與持續部署是現代軟體開發的核心...', 'published');

-- 插入文章標籤關聯
INSERT INTO post_tags (post_id, tag_id) VALUES
    (1, 1),   -- Docker 入門教學 → Docker
    (2, 2),   -- Spring Boot 3 新功能 → Spring Boot
    (2, 4),   -- Spring Boot 3 新功能 → Java
    (3, 3),   -- PostgreSQL 效能調優 → PostgreSQL
    (4, 5);   -- DevOps 實踐指南 → DevOps

-- 插入留言
INSERT INTO comments (post_id, user_id, content) VALUES
    (1, 2, '寫得很好！我終於搞懂 Docker 了'),
    (1, 3, '感謝分享，非常實用'),
    (2, 3, '期待更多 Spring Boot 的教學');

RAISE NOTICE '✅ 種子資料填入完成！';
```

**04-create-functions.sql（建立實用的資料庫函式）：**
```sql
-- ============================================
-- 04-create-functions.sql
-- 建立常用的資料庫函式
-- ============================================

-- 自動更新 updated_at 欄位的觸發函式
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- 在 users 表上建立觸發器
CREATE TRIGGER update_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- 在 posts 表上建立觸發器
CREATE TRIGGER update_posts_updated_at
    BEFORE UPDATE ON posts
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

RAISE NOTICE '✅ 所有函式和觸發器建立完成！';
```

### 使用 Shell 腳本進行更複雜的初始化

除了 `.sql` 檔案，你也可以使用 `.sh` 腳本做更複雜的事情：

```bash
#!/bin/bash
# init-scripts/05-setup-readonly-user.sh
# 建立一個只有讀取權限的使用者（用於報表查詢等場景）

set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    -- 建立唯讀使用者
    CREATE USER readonly_user WITH PASSWORD 'readonly_pass';

    -- 授予連線權限
    GRANT CONNECT ON DATABASE $POSTGRES_DB TO readonly_user;

    -- 授予 Schema 使用權限
    GRANT USAGE ON SCHEMA public TO readonly_user;

    -- 授予所有現有資料表的 SELECT 權限
    GRANT SELECT ON ALL TABLES IN SCHEMA public TO readonly_user;

    -- 讓未來新建的資料表也自動授予 SELECT 權限
    ALTER DEFAULT PRIVILEGES IN SCHEMA public
        GRANT SELECT ON TABLES TO readonly_user;
EOSQL

echo "✅ 唯讀使用者 readonly_user 建立完成！"
```

> 📌 **記得給 `.sh` 腳本執行權限**：`chmod +x init-scripts/05-setup-readonly-user.sh`

### 驗證初始化腳本是否成功執行

```bash
# 啟動服務（確保先刪除舊的 Volume）
docker compose down -v
docker compose up -d
```

```bash
# 等待容器就緒後，查看啟動日誌
docker compose logs postgres
```

**預期輸出（節錄）：**
```
postgres-dev  | /usr/local/bin/docker-entrypoint.sh: running /docker-entrypoint-initdb.d/01-create-tables.sql
postgres-dev  | NOTICE:  ✅ 所有資料表建立完成！
postgres-dev  | /usr/local/bin/docker-entrypoint.sh: running /docker-entrypoint-initdb.d/02-create-indexes.sql
postgres-dev  | NOTICE:  ✅ 所有索引建立完成！
postgres-dev  | /usr/local/bin/docker-entrypoint.sh: running /docker-entrypoint-initdb.d/03-seed-data.sql
postgres-dev  | NOTICE:  ✅ 種子資料填入完成！
postgres-dev  | /usr/local/bin/docker-entrypoint.sh: running /docker-entrypoint-initdb.d/04-create-functions.sql
postgres-dev  | NOTICE:  ✅ 所有函式和觸發器建立完成！
postgres-dev  | ...
postgres-dev  | PostgreSQL init process complete; ready for start up.
postgres-dev  | ...
postgres-dev  | LOG:  database system is ready to accept connections
```

```bash
# 確認資料表和資料都建立好了
docker exec -it postgres-dev psql -U admin -d springboot_db -c "\dt"
```

**預期輸出：**
```
           List of relations
 Schema |    Name    | Type  | Owner
--------+------------+-------+-------
 public | comments   | table | admin
 public | post_tags  | table | admin
 public | posts      | table | admin
 public | tags       | table | admin
 public | users      | table | admin
(5 rows)
```

```bash
docker exec -it postgres-dev psql -U admin -d springboot_db -c "SELECT username, email, display_name FROM users;"
```

**預期輸出：**
```
 username |        email         | display_name
----------+----------------------+--------------
 alice    | alice@example.com    | Alice Wang
 bob      | bob@example.com      | Bob Chen
 charlie  | charlie@example.com  | Charlie Lin
(3 rows)
```

### 🔧 疑難排解：初始化腳本沒有執行

**問題：修改了 .sql 檔案後重啟，但改動沒生效**

這是因為 Volume 裡已經有資料了，所以初始化腳本被跳過。解決方法：

```bash
# 方法 1：刪除 Volume 重來（⚠️ 會刪除所有資料）
docker compose down -v
docker compose up -d

# 方法 2：只想重新執行某個 SQL 檔案（不影響現有資料）
docker exec -i postgres-dev psql -U admin -d springboot_db < ./init-scripts/03-seed-data.sql
```

---

## 5.7 從 Spring Boot 連接 PostgreSQL

### 在本機開發時的配置

當你在本機（不是在 Docker 裡）執行 Spring Boot，而 PostgreSQL 跑在 Docker 容器中時：

```yaml
# src/main/resources/application.yml

spring:
  datasource:
    # 連線 URL：jdbc:postgresql://主機:連接埠/資料庫名稱
    url: jdbc:postgresql://localhost:5432/springboot_db
    # ↑ localhost 是因為 PostgreSQL 容器的 5432 埠映射到了你的主機

    username: admin          # 對應 docker-compose.yml 裡的 POSTGRES_USER
    password: secret123      # 對應 docker-compose.yml 裡的 POSTGRES_PASSWORD

    # JDBC 驅動程式（Spring Boot 通常能自動偵測，但明確寫出來更好）
    driver-class-name: org.postgresql.Driver

    # HikariCP 連線池設定（Spring Boot 預設使用 HikariCP）
    hikari:
      maximum-pool-size: 10         # 連線池最多保持 10 個連線
      minimum-idle: 5               # 最少保持 5 個閒置連線
      connection-timeout: 20000     # 等待連線的最長時間（20 秒）
      idle-timeout: 300000          # 閒置連線最長存活時間（5 分鐘）

  jpa:
    hibernate:
      ddl-auto: update       # update = 自動更新資料表結構（開發用）
                              # validate = 只驗證不修改（生產用）
                              # create-drop = 每次啟動重建（測試用）
    show-sql: true           # 在 console 顯示 SQL 語句（開發時方便除錯）
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect  # 告訴 Hibernate 使用 PG 方言
        format_sql: true     # 格式化 SQL 輸出（讓 SQL 更好讀）
```

### 連線 URL 各部分解析

```
jdbc:postgresql://localhost:5432/springboot_db
│    │            │         │    │
│    │            │         │    └── 資料庫名稱
│    │            │         └── 連接埠（PostgreSQL 預設 5432）
│    │            └── 主機名稱（本機用 localhost）
│    └── 資料庫類型
└── JDBC 協定
```

### 當 Spring Boot 也在 Docker 裡時

當整個應用都容器化後，Spring Boot 和 PostgreSQL 在同一個 Docker 網路中，此時不能用 `localhost`，要改用 Docker Compose 的**服務名稱**：

```yaml
# application-docker.yml（Docker 環境專用設定檔）

spring:
  datasource:
    url: jdbc:postgresql://postgres:5432/springboot_db
    #                      ^^^^^^^^
    #                      這裡用的是 docker-compose.yml 裡的服務名稱！
    #                      Docker 會自動把「postgres」解析到正確的容器 IP
    username: admin
    password: secret123
```

**對應的 docker-compose.yml：**

```yaml
services:
  postgres:                  # ← 這個名稱就是上面 URL 裡的主機名稱
    image: postgres:16
    environment:
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: secret123
      POSTGRES_DB: springboot_db
    volumes:
      - postgres-data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d springboot_db"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s

  app:                       # Spring Boot 應用
    build: .
    ports:
      - "8080:8080"
    environment:
      SPRING_PROFILES_ACTIVE: docker     # 啟用 docker profile
    depends_on:
      postgres:
        condition: service_healthy       # 等 PostgreSQL 健康後才啟動
    restart: unless-stopped

volumes:
  postgres-data:
```

> 🏠 **比喻**：`depends_on` 加上 `condition: service_healthy` 就像告訴服務生：「等廚房（PostgreSQL）說準備好了，再開始帶客人（請求）進來。」

### 使用環境變數讓設定更靈活

在實際專案中，密碼不應該寫死在設定檔裡：

```yaml
# application.yml（使用環境變數）
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:springboot_db}
    username: ${DB_USER:admin}
    password: ${DB_PASSWORD:secret123}
```

| 語法 | 含義 |
|------|------|
| `${DB_HOST:localhost}` | 讀取環境變數 `DB_HOST`，如果沒有就用預設值 `localhost` |
| `${DB_PORT:5432}` | 讀取環境變數 `DB_PORT`，如果沒有就用預設值 `5432` |

這樣在 Docker Compose 裡可以這樣傳遞：

```yaml
  app:
    environment:
      DB_HOST: postgres
      DB_PORT: 5432
      DB_NAME: springboot_db
      DB_USER: admin
      DB_PASSWORD: secret123
```

---

## 5.8 備份與還原

> 🏠 **比喻**：備份就像幫你的資料買保險。你希望永遠用不到它，但沒有它你會睡不著覺。

### 備份方式一覽

| 方式 | 格式 | 適用場景 | 檔案大小 |
|------|------|----------|----------|
| `pg_dump`（純文字） | `.sql` | 小型資料庫、需要查看/編輯備份內容 | 較大 |
| `pg_dump`（壓縮） | `.dump` | 中大型資料庫、正式備份 | 較小 |
| `pg_dumpall` | `.sql` | 需要備份所有資料庫和角色 | 最大 |

### 備份操作

**方法 1：備份為 SQL 純文字檔**
```bash
docker exec postgres-dev pg_dump -U admin springboot_db > backup.sql
```

**預期輸出：**
```
（無輸出表示成功）
```

```bash
# 確認備份檔案已建立
ls -lh backup.sql
```

**預期輸出（Linux/macOS）：**
```
-rw-r--r-- 1 user user 4.2K Jan 15 10:30 backup.sql
```

**在 Windows PowerShell 中：**
```powershell
Get-Item backup.sql | Select-Object Name, Length, LastWriteTime
```

**預期輸出：**
```
Name       Length LastWriteTime
----       ------ -------------
backup.sql   4300 2024/1/15 上午 10:30:00
```

```bash
# 查看備份檔案的前幾行
head -20 backup.sql
```

**預期輸出：**
```sql
--
-- PostgreSQL database dump
--

-- Dumped from database version 16.x
-- Dumped by pg_dump version 16.x

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
...
```

**方法 2：備份為壓縮格式（推薦用於正式備份）**
```bash
docker exec postgres-dev pg_dump -U admin -Fc springboot_db > backup.dump
```

**預期輸出：**
```
（無輸出表示成功）
```

> 💡 `-Fc` 代表 "Format custom"，這是 PostgreSQL 專屬的壓縮格式，支援選擇性還原（只還原特定資料表）。

**方法 3：只備份特定資料表**
```bash
docker exec postgres-dev pg_dump -U admin -t users -t posts springboot_db > backup_partial.sql
```

**方法 4：只備份資料表結構（不含資料）**
```bash
docker exec postgres-dev pg_dump -U admin --schema-only springboot_db > schema.sql
```

**方法 5：只備份資料（不含結構）**
```bash
docker exec postgres-dev pg_dump -U admin --data-only springboot_db > data.sql
```

### 還原操作

**從 SQL 純文字檔還原：**
```bash
docker exec -i postgres-dev psql -U admin -d springboot_db < backup.sql
```

**預期輸出：**
```
SET
SET
SET
...
CREATE TABLE
ALTER TABLE
COPY 3
...
```

**從壓縮格式還原：**
```bash
docker exec -i postgres-dev pg_restore -U admin -d springboot_db --clean --if-exists < backup.dump
```

| 參數 | 含義 |
|------|------|
| `--clean` | 還原前先刪除現有的資料表（避免衝突） |
| `--if-exists` | 刪除時加上 IF EXISTS（避免報錯） |

**預期輸出：**
```
（無輸出或少量警告表示成功）
```

### 完整的備份還原流程演示

```bash
# 步驟 1：確認現有資料
docker exec -it postgres-dev psql -U admin -d springboot_db -c "SELECT count(*) FROM users;"
```

**預期輸出：**
```
 count
-------
     3
(1 row)
```

```bash
# 步驟 2：執行備份
docker exec postgres-dev pg_dump -U admin -Fc springboot_db > backup_full.dump
echo "備份完成！"
```

```bash
# 步驟 3：模擬災難——刪除所有資料
docker exec -it postgres-dev psql -U admin -d springboot_db -c "DROP TABLE IF EXISTS comments, post_tags, posts, tags, users CASCADE;"
```

**預期輸出：**
```
DROP TABLE
```

```bash
# 步驟 4：確認資料已經消失
docker exec -it postgres-dev psql -U admin -d springboot_db -c "\dt"
```

**預期輸出：**
```
Did not find any relations.
```

```bash
# 步驟 5：從備份還原
docker exec -i postgres-dev pg_restore -U admin -d springboot_db < backup_full.dump
```

```bash
# 步驟 6：確認資料已經恢復
docker exec -it postgres-dev psql -U admin -d springboot_db -c "SELECT count(*) FROM users;"
```

**預期輸出：**
```
 count
-------
     3
(1 row)
```

> 🎉 資料完整恢復！

### 定期自動備份（進階）

你可以寫一個簡單的腳本來自動備份：

```bash
#!/bin/bash
# backup-postgres.sh
# 每日自動備份 PostgreSQL 資料庫

BACKUP_DIR="./backups"
DATE=$(date +%Y%m%d_%H%M%S)
FILENAME="springboot_db_${DATE}.dump"

# 確保備份目錄存在
mkdir -p $BACKUP_DIR

# 執行備份
docker exec postgres-dev pg_dump -U admin -Fc springboot_db > "${BACKUP_DIR}/${FILENAME}"

# 刪除 7 天前的備份
find $BACKUP_DIR -name "*.dump" -mtime +7 -delete

echo "✅ 備份完成：${FILENAME}"
```

---

## 5.9 pgAdmin：圖形化管理工具

### 什麼是 pgAdmin？

pgAdmin 是 PostgreSQL 官方推薦的圖形化管理工具。它提供了一個網頁介面，讓你可以用滑鼠點擊的方式管理資料庫，而不用記住所有的 SQL 指令。

> 🏠 **比喻**：psql 命令列就像用文字指令操作電腦（像 DOS 時代），而 pgAdmin 就像 Windows 的圖形化介面——功能一樣，但更直覺、更容易上手。

### Docker Compose 設定：PostgreSQL + pgAdmin

```yaml
# docker-compose.yml

services:
  postgres:
    image: postgres:16
    container_name: postgres-dev
    environment:
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: secret123
      POSTGRES_DB: springboot_db
      TZ: Asia/Taipei
    ports:
      - "5432:5432"
    volumes:
      - postgres-data:/var/lib/postgresql/data
      - ./init-scripts:/docker-entrypoint-initdb.d
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d springboot_db"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
    restart: unless-stopped

  pgadmin:
    image: dpage/pgadmin4:latest
    container_name: pgadmin
    environment:
      PGADMIN_DEFAULT_EMAIL: admin@example.com    # pgAdmin 登入信箱
      PGADMIN_DEFAULT_PASSWORD: admin123           # pgAdmin 登入密碼
      PGADMIN_CONFIG_SERVER_MODE: "False"          # 簡化模式（不需要額外設定）
    ports:
      - "5050:80"                                  # 網頁介面在 5050 埠
    depends_on:
      postgres:
        condition: service_healthy                 # 等 PostgreSQL 就緒才啟動
    volumes:
      - pgadmin-data:/var/lib/pgadmin              # 保存 pgAdmin 設定
    restart: unless-stopped

volumes:
  postgres-data:
  pgadmin-data:
```

### 啟動與連線步驟

```bash
docker compose up -d
```

**預期輸出：**
```
[+] Running 4/4
 ✔ Network default         Created                                      0.1s
 ✔ Volume postgres-data    Created                                      0.0s
 ✔ Volume pgadmin-data     Created                                      0.0s
 ✔ Container postgres-dev  Started                                      0.3s
 ✔ Container pgadmin       Started                                      0.5s
```

```bash
docker compose ps
```

**預期輸出：**
```
NAME            IMAGE                    COMMAND                  SERVICE    CREATED          STATUS                    PORTS
pgadmin         dpage/pgadmin4:latest    "/entrypoint.sh"         pgadmin    30 seconds ago   Up 29 seconds             0.0.0.0:5050->80/tcp
postgres-dev    postgres:16              "docker-entrypoint.s…"   postgres   30 seconds ago   Up 29 seconds (healthy)   0.0.0.0:5432->5432/tcp
```

### 登入 pgAdmin 的詳細步驟

**步驟 1：開啟瀏覽器**

前往 `http://localhost:5050`

**步驟 2：登入 pgAdmin**

| 欄位 | 填入 |
|------|------|
| Email Address | `admin@example.com` |
| Password | `admin123` |

**步驟 3：新增伺服器連線**

1. 在左側面板，右鍵點擊 **Servers** → **Register** → **Server...**
2. 在 **General** 頁籤：

   | 欄位 | 填入 |
   |------|------|
   | Name | `Docker PostgreSQL`（自己取個好記的名字） |

3. 切換到 **Connection** 頁籤：

   | 欄位 | 填入 | 說明 |
   |------|------|------|
   | Host name/address | `postgres` | Docker Compose 的服務名稱（不是 localhost！） |
   | Port | `5432` | PostgreSQL 預設連接埠 |
   | Maintenance database | `springboot_db` | 預設連接的資料庫 |
   | Username | `admin` | 對應 POSTGRES_USER |
   | Password | `secret123` | 對應 POSTGRES_PASSWORD |
   | Save password? | ✅ 打勾 | 下次不用再輸入 |

4. 點擊 **Save**

> ⚠️ **為什麼 Host 要填 `postgres` 而不是 `localhost`？** 因為 pgAdmin 也在 Docker 裡面，它要連線的是同一個 Docker 網路裡的 `postgres` 服務。如果填 `localhost`，它會試圖連線到 pgAdmin 自己的容器，那裡當然沒有 PostgreSQL。

**步驟 4：瀏覽資料庫**

連線成功後，你可以在左側面板展開：

```
Servers
 └── Docker PostgreSQL
      └── Databases
           └── springboot_db
                └── Schemas
                     └── public
                          └── Tables
                               ├── users
                               ├── posts
                               ├── comments
                               ├── tags
                               └── post_tags
```

---

## 5.10 效能調優

### 為什麼需要調優？

PostgreSQL 的預設配置是為了確保能在「任何」機器上運行，所以設定得很保守。就像一台新車出廠時油門被限制在一半——安全但不夠快。我們可以根據實際的硬體資源來調整設定。

### 方法一：透過啟動參數調優

```yaml
services:
  postgres:
    image: postgres:16
    command: >
      postgres
        -c shared_buffers=256MB
        -c effective_cache_size=768MB
        -c work_mem=4MB
        -c maintenance_work_mem=128MB
        -c max_connections=100
        -c random_page_cost=1.1
        -c effective_io_concurrency=200
        -c wal_buffers=16MB
        -c max_wal_size=1GB
        -c checkpoint_completion_target=0.9
    environment:
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: secret123
      POSTGRES_DB: springboot_db
    ports:
      - "5432:5432"
    volumes:
      - postgres-data:/var/lib/postgresql/data

volumes:
  postgres-data:
```

**各參數詳細說明：**

| 參數 | 預設值 | 建議值 | 說明 |
|------|--------|--------|------|
| `shared_buffers` | 128MB | RAM 的 25% | PostgreSQL 專用的記憶體緩衝區，越大越好（但不要超過 RAM 的 40%） |
| `effective_cache_size` | 4GB | RAM 的 50-75% | 告訴查詢計劃器可用的快取大小（不是實際分配） |
| `work_mem` | 4MB | 4-16MB | 每個排序/雜湊操作可用的記憶體。注意：每個連線可能同時有多個操作 |
| `maintenance_work_mem` | 64MB | 128-512MB | VACUUM、CREATE INDEX 等維護操作可用的記憶體 |
| `max_connections` | 100 | 依需求調整 | 最大連線數。每個連線約佔 5-10MB 記憶體 |
| `random_page_cost` | 4.0 | 1.1（SSD） | SSD 硬碟的隨機讀取成本低，調低此值讓計劃器更傾向使用索引 |
| `effective_io_concurrency` | 1 | 200（SSD） | SSD 可以處理的並行 I/O 請求數 |
| `wal_buffers` | -1（自動） | 16MB | WAL（預寫日誌）緩衝區大小 |
| `max_wal_size` | 1GB | 1-2GB | WAL 檔案最大總大小，影響 checkpoint 頻率 |
| `checkpoint_completion_target` | 0.9 | 0.9 | checkpoint 完成的目標時間比例 |

### 方法二：使用自訂配置檔

建立一個自訂的 PostgreSQL 設定檔：

```ini
# custom-postgresql.conf

# ============================================
# 記憶體設定
# ============================================
shared_buffers = 256MB
effective_cache_size = 768MB
work_mem = 4MB
maintenance_work_mem = 128MB

# ============================================
# 連線設定
# ============================================
max_connections = 100
superuser_reserved_connections = 3

# ============================================
# 磁碟設定（針對 SSD 優化）
# ============================================
random_page_cost = 1.1
effective_io_concurrency = 200

# ============================================
# WAL 設定
# ============================================
wal_buffers = 16MB
max_wal_size = 1GB
min_wal_size = 256MB
checkpoint_completion_target = 0.9

# ============================================
# 查詢計劃器設定
# ============================================
default_statistics_target = 100

# ============================================
# 日誌設定（開發時可以打開）
# ============================================
logging_collector = on
log_min_duration_statement = 1000
log_checkpoints = on
log_connections = on
log_disconnections = on
log_lock_waits = on
log_temp_files = 0

# ============================================
# 時區設定
# ============================================
timezone = 'Asia/Taipei'
```

```yaml
# docker-compose.yml 中使用自訂配置檔
services:
  postgres:
    image: postgres:16
    command: postgres -c config_file=/etc/postgresql/postgresql.conf
    volumes:
      - postgres-data:/var/lib/postgresql/data
      - ./custom-postgresql.conf:/etc/postgresql/postgresql.conf:ro
    environment:
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: secret123
      POSTGRES_DB: springboot_db
    ports:
      - "5432:5432"

volumes:
  postgres-data:
```

> 💡 `:ro` 代表 read-only（唯讀掛載），防止容器內部意外修改你的設定檔。

### 驗證配置是否生效

```bash
docker exec -it postgres-dev psql -U admin -d springboot_db -c "SHOW shared_buffers;"
```

**預期輸出：**
```
 shared_buffers
----------------
 256MB
(1 row)
```

```bash
docker exec -it postgres-dev psql -U admin -d springboot_db -c "SHOW effective_cache_size;"
```

**預期輸出：**
```
 effective_cache_size
----------------------
 768MB
(1 row)
```

### 記憶體配置快速參考

| 主機記憶體 | shared_buffers | effective_cache_size | work_mem | maintenance_work_mem |
|-----------|----------------|---------------------|----------|---------------------|
| 2 GB | 512 MB | 1.5 GB | 2 MB | 128 MB |
| 4 GB | 1 GB | 3 GB | 4 MB | 256 MB |
| 8 GB | 2 GB | 6 GB | 8 MB | 512 MB |
| 16 GB | 4 GB | 12 GB | 16 MB | 1 GB |

> 💡 如果是 Docker 環境，記得留足夠的記憶體給其他容器和主機作業系統。

---

## 5.11 常用 psql 指令速查表

在結束之前，這裡整理了進入 PostgreSQL 互動介面後最常用的指令：

```bash
# 進入 psql 互動介面
docker exec -it postgres-dev psql -U admin -d springboot_db
```

| 指令 | 功能 | 範例輸出 |
|------|------|----------|
| `\l` | 列出所有資料庫 | 顯示 springboot_db, postgres, template0... |
| `\dt` | 列出目前資料庫的所有資料表 | 顯示 users, posts, comments... |
| `\d users` | 查看 users 資料表的結構 | 顯示欄位名稱、型態、約束 |
| `\di` | 列出所有索引 | 顯示 idx_posts_user_id... |
| `\du` | 列出所有使用者/角色 | 顯示 admin, readonly_user... |
| `\dn` | 列出所有 Schema | 顯示 public... |
| `\df` | 列出所有函式 | 顯示 update_updated_at_column... |
| `\x` | 切換直式/橫式顯示 | 適合欄位很多的資料表 |
| `\timing` | 顯示查詢執行時間 | Time: 1.234 ms |
| `\conninfo` | 顯示目前連線資訊 | 顯示使用者、資料庫、連接埠 |
| `\q` | 離開 psql | 回到命令列 |

---

## 5.12 實作練習

### 練習 1：完整的 PostgreSQL 容器化流程

**目標：** 體驗從建立到驗證資料持久化的完整流程。

**步驟：**

1. 建立一個 `docker-compose.yml`，配置 PostgreSQL 16，帶有：
   - Named Volume 做資料持久化
   - 健康檢查
   - 時區設定為 `Asia/Taipei`
2. 使用 `docker compose up -d` 啟動
3. 進入 psql，建立一個 `products` 資料表：
   ```sql
   CREATE TABLE products (
       id SERIAL PRIMARY KEY,
       name VARCHAR(100) NOT NULL,
       price DECIMAL(10,2) NOT NULL,
       stock INTEGER DEFAULT 0
   );
   ```
4. 插入 3 筆產品資料
5. 用 `docker compose down` 停止（注意：不要加 `-v`！）
6. 用 `docker compose up -d` 重新啟動
7. 確認資料仍然存在

**驗證成功標準：** 步驟 7 能看到步驟 4 插入的 3 筆資料。

### 練習 2：初始化腳本實戰

**目標：** 學會使用初始化腳本自動建立資料庫結構。

**步驟：**

1. 建立 `init-scripts` 目錄
2. 撰寫 `01-schema.sql`，建立以下資料表：
   - `departments`（部門）：id, name, description
   - `employees`（員工）：id, name, email, department_id (外鍵), hire_date
3. 撰寫 `02-data.sql`，插入：
   - 3 個部門（工程部、行銷部、人資部）
   - 至少 5 名員工，分屬不同部門
4. 在 `docker-compose.yml` 裡掛載初始化腳本目錄
5. 用 `docker compose down -v` 刪除舊的 Volume
6. 用 `docker compose up -d` 啟動
7. 確認資料表和資料都自動建立好了
8. 執行一個 JOIN 查詢，列出每位員工和他們的部門名稱

**驗證成功標準：** 不需要手動執行任何 SQL，所有資料在啟動時自動就緒。

### 練習 3：備份與災難復原

**目標：** 熟練備份和還原操作，讓你在真正遇到問題時不會手忙腳亂。

**步驟：**

1. 延續練習 2 的環境
2. 再手動新增幾筆員工資料（模擬正常使用）
3. 使用 `pg_dump` 建立壓縮格式備份
4. 用 `docker compose down -v` 完全刪除一切（模擬災難）
5. 用 `docker compose up -d` 重新啟動（此時只有初始化腳本的資料）
6. 使用 `pg_restore` 從備份還原
7. 確認所有資料（包括手動新增的）都已經恢復

**驗證成功標準：** 步驟 7 能看到步驟 2 手動新增的資料。

### 練習 4：PostgreSQL + pgAdmin 完整環境

**目標：** 建立一個包含圖形化管理工具的完整開發環境。

**步驟：**

1. 修改 `docker-compose.yml`，加入 pgAdmin 服務
2. 啟動所有服務
3. 在瀏覽器中打開 pgAdmin（http://localhost:5050）
4. 登入並新增 PostgreSQL 伺服器連線
5. 在 pgAdmin 的 Query Tool 中執行以下 SQL：
   ```sql
   SELECT
       d.name AS department,
       COUNT(e.id) AS employee_count,
       AVG(EXTRACT(YEAR FROM AGE(e.hire_date))) AS avg_years
   FROM departments d
   LEFT JOIN employees e ON d.id = e.department_id
   GROUP BY d.name
   ORDER BY employee_count DESC;
   ```
6. 透過 pgAdmin 的 GUI 瀏覽資料表結構

**驗證成功標準：** 能夠在 pgAdmin 的網頁介面中看到資料庫結構和查詢結果。

---

[← 上一章：Docker Compose](04-docker-compose.md) | [下一章：NoSQL 資料庫 →](06-nosql-database.md)
