# 第四章：Docker Compose

## 什麼是 Docker Compose？

Docker Compose 是一個用於定義和管理**多容器應用**的工具。
透過一個 `docker-compose.yml`（或 `compose.yml`）檔案，你可以一次啟動、停止和管理所有相關服務。

### 為什麼需要 Docker Compose？

想像一個典型的 Spring Boot 應用需要：
- Spring Boot 應用程式本身
- PostgreSQL 資料庫
- MongoDB
- Redis 快取

手動管理每個容器：
```bash
# 😰 手動方式 - 又長又容易出錯
docker network create myapp-net
docker run -d --name postgres --network myapp-net -e POSTGRES_PASSWORD=... postgres:16
docker run -d --name mongodb --network myapp-net mongo:7
docker run -d --name redis --network myapp-net redis:7
docker run -d --name app --network myapp-net -p 8080:8080 myapp
```

使用 Docker Compose：
```bash
# 😊 一行搞定
docker compose up -d
```

## docker-compose.yml 結構

```yaml
# Docker Compose 檔案版本（v2+ 可省略 version 欄位）

services:
  # 服務名稱（即容器名稱）
  service-name:
    image: image-name:tag        # 使用現有映像檔
    # 或
    build: ./path                # 從 Dockerfile 建構
    ports:
      - "host:container"         # 端口映射
    environment:                 # 環境變數
      - KEY=value
    volumes:                     # 資料卷
      - volume-name:/path
    networks:                    # 網路
      - network-name
    depends_on:                  # 依賴關係
      - other-service
    restart: unless-stopped      # 重啟策略

volumes:
  volume-name:                   # 宣告命名卷

networks:
  network-name:                  # 宣告自訂網路
```

## 完整範例

以下是一個 Spring Boot + PostgreSQL + Redis 的完整範例：

```yaml
services:
  # Spring Boot 應用
  app:
    build:
      context: .
      dockerfile: Dockerfile
    ports:
      - "8080:8080"
    environment:
      - SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/mydb
      - SPRING_DATASOURCE_USERNAME=admin
      - SPRING_DATASOURCE_PASSWORD=secret
      - SPRING_DATA_REDIS_HOST=redis
    depends_on:
      postgres:
        condition: service_healthy
      redis:
        condition: service_started
    networks:
      - app-network
    restart: unless-stopped

  # PostgreSQL 資料庫
  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: mydb
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: secret
    ports:
      - "5432:5432"
    volumes:
      - postgres-data:/var/lib/postgresql/data
    networks:
      - app-network
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d mydb"]
      interval: 10s
      timeout: 5s
      retries: 5
    restart: unless-stopped

  # Redis 快取
  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    networks:
      - app-network
    restart: unless-stopped

volumes:
  postgres-data:
  redis-data:

networks:
  app-network:
    driver: bridge
```

## Docker Compose 常用命令

### 基本操作

```bash
# 啟動所有服務（背景模式）
docker compose up -d

# 啟動並重建映像檔
docker compose up -d --build

# 查看服務狀態
docker compose ps

# 查看日誌
docker compose logs
docker compose logs -f           # 持續輸出
docker compose logs app          # 特定服務

# 停止所有服務
docker compose down

# 停止並刪除 volumes
docker compose down -v

# 停止並刪除映像檔
docker compose down --rmi all
```

### 管理個別服務

```bash
# 啟動特定服務
docker compose up -d postgres

# 停止特定服務
docker compose stop app

# 重啟特定服務
docker compose restart app

# 進入容器
docker compose exec postgres bash
docker compose exec postgres psql -U admin -d mydb

# 執行一次性命令
docker compose run --rm app java -version
```

### 擴展服務

```bash
# 擴展服務實例（水平擴展）
docker compose up -d --scale app=3
```

## 進階配置

### 環境變數管理

#### 方式 1: 直接在 yaml 中定義
```yaml
services:
  app:
    environment:
      - SPRING_PROFILES_ACTIVE=dev
```

#### 方式 2: 使用 .env 檔案
```yaml
# docker-compose.yml
services:
  postgres:
    environment:
      POSTGRES_PASSWORD: ${DB_PASSWORD}
```

```bash
# .env（與 docker-compose.yml 同目錄）
DB_PASSWORD=my-secret-password
```

#### 方式 3: env_file 指定外部檔案
```yaml
services:
  app:
    env_file:
      - ./config/app.env
```

### depends_on 與健康檢查

```yaml
services:
  app:
    depends_on:
      postgres:
        condition: service_healthy    # 等待 postgres 健康
      redis:
        condition: service_started    # 只需 redis 啟動

  postgres:
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
```

### 多個 Compose 檔案（覆疊配置）

```bash
# 基礎配置
# docker-compose.yml

# 開發環境覆疊
# docker-compose.override.yml（自動載入）

# 正式環境配置
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

### 資源限制

```yaml
services:
  app:
    deploy:
      resources:
        limits:
          cpus: "1.0"
          memory: 512M
        reservations:
          cpus: "0.5"
          memory: 256M
```

## Compose 檔案實用技巧

### 使用 profiles

```yaml
services:
  app:
    # 永遠啟動（無 profile）
    build: .

  debug-tools:
    image: busybox
    profiles:
      - debug    # 只在 debug profile 啟動

# 啟動包含 debug profile 的服務
# docker compose --profile debug up -d
```

### 共享配置（YAML anchors）

```yaml
x-common-env: &common-env
  TZ: Asia/Taipei
  LANG: C.UTF-8

services:
  app:
    environment:
      <<: *common-env
      SPRING_PROFILES_ACTIVE: dev

  worker:
    environment:
      <<: *common-env
      WORKER_THREADS: 4
```

## 實作練習

### 練習 1: 基本 Compose 檔案
建立一個 `docker-compose.yml` 啟動 PostgreSQL + pgAdmin：

```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_PASSWORD: admin123
    ports:
      - "5432:5432"
    volumes:
      - pg-data:/var/lib/postgresql/data

  pgadmin:
    image: dpage/pgadmin4
    environment:
      PGADMIN_DEFAULT_EMAIL: admin@example.com
      PGADMIN_DEFAULT_PASSWORD: admin123
    ports:
      - "5050:80"
    depends_on:
      - postgres

volumes:
  pg-data:
```

### 練習 2: 使用環境變數
1. 建立 `.env` 檔案存放密碼
2. 在 `docker-compose.yml` 中引用環境變數
3. 確認密碼不會出現在版本控制中

---

[← 上一章：Dockerfile 撰寫](03-dockerfile.md) | [下一章：SQL 資料庫 →](05-sql-database.md)
