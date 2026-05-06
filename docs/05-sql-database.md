# 第五章：SQL 資料庫 - PostgreSQL

## 為什麼用 Docker 跑資料庫？

- **快速建立**: 一行指令即可啟動資料庫
- **環境一致**: 團隊成員使用相同版本和配置
- **隔離性**: 不同專案可以使用不同版本的資料庫
- **易於重建**: 出問題時可以快速重建全新的資料庫
- **資料持久化**: 透過 Volume 確保資料不會因容器刪除而消失

## PostgreSQL 容器化

### 基本啟動

```bash
docker run -d \
  --name postgres-dev \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=secret123 \
  -e POSTGRES_DB=springboot_db \
  -p 5432:5432 \
  postgres:16
```

### 環境變數說明

| 變數 | 說明 | 預設值 |
|------|------|--------|
| `POSTGRES_USER` | 超級使用者名稱 | postgres |
| `POSTGRES_PASSWORD` | 超級使用者密碼 | (必填) |
| `POSTGRES_DB` | 預設資料庫名稱 | 同 POSTGRES_USER |
| `POSTGRES_INITDB_ARGS` | initdb 額外參數 | - |
| `PGDATA` | 資料儲存路徑 | /var/lib/postgresql/data |

## 資料持久化 ⭐

### 問題：資料遺失

```bash
# 啟動容器，建立一些資料
docker run -d --name pg-test -e POSTGRES_PASSWORD=test postgres:16
docker exec -it pg-test psql -U postgres -c "CREATE TABLE test(id int); INSERT INTO test VALUES(1);"
docker exec -it pg-test psql -U postgres -c "SELECT * FROM test;"
# 結果: 1

# 刪除容器
docker rm -f pg-test

# 重新啟動
docker run -d --name pg-test -e POSTGRES_PASSWORD=test postgres:16
docker exec -it pg-test psql -U postgres -c "SELECT * FROM test;"
# ❌ ERROR: relation "test" does not exist
```

### 解決方案：使用 Volume

```bash
# 使用 Named Volume 持久化資料
docker run -d \
  --name postgres-dev \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=secret123 \
  -e POSTGRES_DB=springboot_db \
  -p 5432:5432 \
  -v postgres-data:/var/lib/postgresql/data \
  postgres:16
```

現在即使刪除容器，資料依然保留在 `postgres-data` volume 中。

### 使用 Bind Mount（開發時查看資料）

```bash
# 將資料存在本機指定目錄
docker run -d \
  --name postgres-dev \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=secret123 \
  -e POSTGRES_DB=springboot_db \
  -p 5432:5432 \
  -v ./postgres-data:/var/lib/postgresql/data \
  postgres:16
```

> ⚠️ 注意: 在 Windows/macOS 上使用 Bind Mount 效能較差，建議使用 Named Volume。

## Docker Compose 配置

### 完整的 PostgreSQL 配置

```yaml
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
      # 資料持久化
      - postgres-data:/var/lib/postgresql/data
      # 初始化腳本（容器首次啟動時執行）
      - ./init-scripts:/docker-entrypoint-initdb.d
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d springboot_db"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
    restart: unless-stopped

volumes:
  postgres-data:
    driver: local
```

### 初始化腳本

Docker 官方 PostgreSQL 映像檔支援在首次啟動時自動執行 `/docker-entrypoint-initdb.d/` 目錄下的 `.sql` 和 `.sh` 檔案：

```sql
-- init-scripts/01-create-tables.sql
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS posts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id),
    title VARCHAR(200) NOT NULL,
    content TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

```sql
-- init-scripts/02-seed-data.sql
INSERT INTO users (username, email) VALUES
    ('alice', 'alice@example.com'),
    ('bob', 'bob@example.com');
```

> 📌 初始化腳本只在**首次建立資料庫**時執行。若 Volume 中已有資料，腳本不會重新執行。

## Spring Boot 連接 PostgreSQL

### application.yml 配置

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/springboot_db
    username: admin
    password: secret123
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        format_sql: true
```

### Docker 環境中的配置

當 Spring Boot 也跑在 Docker 中時，主機名稱要改為服務名稱：

```yaml
spring:
  datasource:
    url: jdbc:postgresql://postgres:5432/springboot_db
    # 'postgres' 是 docker-compose.yml 中的服務名稱
```

## 常用操作

### 備份資料庫

```bash
# 備份為 SQL 檔案
docker exec postgres-dev pg_dump -U admin springboot_db > backup.sql

# 備份為壓縮格式
docker exec postgres-dev pg_dump -U admin -Fc springboot_db > backup.dump
```

### 還原資料庫

```bash
# 從 SQL 檔案還原
docker exec -i postgres-dev psql -U admin springboot_db < backup.sql

# 從壓縮格式還原
docker exec -i postgres-dev pg_restore -U admin -d springboot_db < backup.dump
```

### 進入 psql 互動介面

```bash
docker exec -it postgres-dev psql -U admin -d springboot_db
```

常用 psql 指令：
```sql
\l          -- 列出所有資料庫
\dt         -- 列出所有資料表
\d users    -- 查看 users 資料表結構
\q          -- 離開
```

## 搭配 pgAdmin（圖形化管理工具）

```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: secret123
      POSTGRES_DB: springboot_db
    ports:
      - "5432:5432"
    volumes:
      - postgres-data:/var/lib/postgresql/data

  pgadmin:
    image: dpage/pgadmin4:latest
    environment:
      PGADMIN_DEFAULT_EMAIL: admin@example.com
      PGADMIN_DEFAULT_PASSWORD: admin123
    ports:
      - "5050:80"
    depends_on:
      - postgres
    volumes:
      - pgadmin-data:/var/lib/pgadmin

volumes:
  postgres-data:
  pgadmin-data:
```

啟動後：
1. 開啟 http://localhost:5050
2. 使用 admin@example.com / admin123 登入
3. 新增伺服器：主機名稱填 `postgres`，使用者填 `admin`

## 效能調優

### 自訂 PostgreSQL 配置

```yaml
services:
  postgres:
    image: postgres:16
    command: >
      postgres
        -c shared_buffers=256MB
        -c effective_cache_size=768MB
        -c work_mem=4MB
        -c max_connections=100
    volumes:
      - postgres-data:/var/lib/postgresql/data
```

或使用自訂配置檔：

```yaml
volumes:
  - ./custom-postgresql.conf:/etc/postgresql/postgresql.conf
command: postgres -c config_file=/etc/postgresql/postgresql.conf
```

## 實作練習

### 練習 1: 基本 PostgreSQL 容器
1. 使用 Docker Compose 啟動 PostgreSQL
2. 建立資料表並插入資料
3. 刪除容器後重新啟動，確認資料仍在

### 練習 2: 初始化腳本
1. 建立 `init-scripts` 目錄
2. 撰寫建表和種子資料的 SQL
3. 刪除 Volume 後重啟，觀察初始化腳本執行

### 練習 3: 備份與還原
1. 建立一些測試資料
2. 執行備份
3. 刪除 Volume，重建容器
4. 從備份還原資料

---

[← 上一章：Docker Compose](04-docker-compose.md) | [下一章：NoSQL 資料庫 →](06-nosql-database.md)
