# 第八章：多容器應用整合

## 架構概覽

本章將完整的 Spring Boot 應用與所有資料庫服務整合，
展示一個接近真實生產環境的多容器架構。

```
┌─────────────────────────────────────────────────────────────┐
│                     Docker Network                           │
│                                                             │
│  ┌──────────┐    ┌──────────┐    ┌────────┐    ┌────────┐  │
│  │  Spring  │───→│PostgreSQL│    │MongoDB │    │ Redis  │  │
│  │   Boot   │───→│  :5432   │    │ :27017 │    │ :6379  │  │
│  │  :8080   │───→│          │    │        │    │        │  │
│  └──────────┘    └──────────┘    └────────┘    └────────┘  │
│       ↑              ↑               ↑             ↑        │
│       │              │               │             │        │
│  ┌────┴───┐     ┌────┴────┐    ┌────┴───┐    ┌───┴────┐   │
│  │Port Map│     │ Volume  │    │ Volume │    │ Volume │   │
│  │  8080  │     │pg-data  │    │mg-data │    │rd-data │   │
│  └────────┘     └─────────┘    └────────┘    └────────┘   │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

## 資料流設計

| 資料類型 | 儲存位置 | 原因 |
|---------|---------|------|
| 使用者資料 | PostgreSQL | 結構化資料、需要事務和關聯 |
| Session 記錄 | MongoDB | 半結構化、Schema 彈性、TTL 索引 |
| 快取 | Redis | 高效能讀取、自動過期 |

## 完整的 docker-compose.yml

這是整合所有服務的完整配置檔，包含：
- 應用本身
- 三個資料庫
- 健康檢查
- 資料持久化
- 網路隔離

```yaml
services:
  # ===== 應用層 =====
  app:
    build:
      context: .
      dockerfile: Dockerfile
    container_name: spring-app
    ports:
      - "8080:8080"
    environment:
      SPRING_PROFILES_ACTIVE: docker
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/springboot_db
      SPRING_DATASOURCE_USERNAME: admin
      SPRING_DATASOURCE_PASSWORD: secret123
      SPRING_DATA_MONGODB_URI: mongodb://admin:secret123@mongodb:27017/springboot_db?authSource=admin
      SPRING_DATA_REDIS_HOST: redis
      SPRING_DATA_REDIS_PORT: 6379
      SPRING_DATA_REDIS_PASSWORD: secret123
      JAVA_OPTS: "-Xms256m -Xmx512m"
    depends_on:
      postgres:
        condition: service_healthy
      mongodb:
        condition: service_healthy
      redis:
        condition: service_healthy
    networks:
      - backend
    restart: unless-stopped
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
      interval: 30s
      timeout: 10s
      retries: 3
      start_period: 40s

  # ===== 資料層 =====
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
      - ./init-scripts/postgres:/docker-entrypoint-initdb.d
    networks:
      - backend
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d springboot_db"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
    restart: unless-stopped

  mongodb:
    image: mongo:7
    container_name: mongodb-dev
    environment:
      MONGO_INITDB_ROOT_USERNAME: admin
      MONGO_INITDB_ROOT_PASSWORD: secret123
      MONGO_INITDB_DATABASE: springboot_db
      TZ: Asia/Taipei
    ports:
      - "27017:27017"
    volumes:
      - mongodb-data:/data/db
      - ./init-scripts/mongo:/docker-entrypoint-initdb.d
    networks:
      - backend
    healthcheck:
      test: ["CMD", "mongosh", "--eval", "db.adminCommand('ping')"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
    restart: unless-stopped

  redis:
    image: redis:7-alpine
    container_name: redis-dev
    command: >
      redis-server
        --requirepass secret123
        --appendonly yes
        --maxmemory 256mb
        --maxmemory-policy allkeys-lru
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    networks:
      - backend
    healthcheck:
      test: ["CMD", "redis-cli", "-a", "secret123", "ping"]
      interval: 10s
      timeout: 5s
      retries: 5
    restart: unless-stopped

# ===== 資料卷（持久化）=====
volumes:
  postgres-data:
    driver: local
  mongodb-data:
    driver: local
  redis-data:
    driver: local

# ===== 網路 =====
networks:
  backend:
    driver: bridge
```

## 啟動順序與依賴管理

### depends_on + healthcheck

Docker Compose 的 `depends_on` 搭配 `condition: service_healthy` 確保：

```
Redis (啟動) ─┐
               ├─→ App (等待所有資料庫健康後才啟動)
MongoDB (啟動)─┤
               │
PostgreSQL (啟動)─┘
```

### 應用層重試機制

即使有健康檢查，應用啟動時仍建議加入連線重試：

```yaml
# application.yml
spring:
  datasource:
    hikari:
      connection-timeout: 30000
      maximum-pool-size: 10
      minimum-idle: 5
      initialization-fail-timeout: -1  # 不要在連線失敗時立即終止
```

## 開發環境 vs 生產環境

### docker-compose.override.yml（開發覆疊）

```yaml
# docker-compose.override.yml
# 自動被 docker compose up 載入

services:
  app:
    build:
      context: .
      target: builder  # 使用建構階段，方便除錯
    volumes:
      - ./src:/app/src  # 掛載原始碼（熱重載）
    environment:
      SPRING_DEVTOOLS_RESTART_ENABLED: "true"
      JAVA_OPTS: "-Xms128m -Xmx256m -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"
    ports:
      - "8080:8080"
      - "5005:5005"  # 遠端除錯端口
```

### docker-compose.prod.yml（生產配置）

```yaml
# docker-compose.prod.yml
services:
  app:
    image: myregistry.com/myapp:${VERSION:-latest}
    deploy:
      resources:
        limits:
          cpus: "2.0"
          memory: 1G
        reservations:
          cpus: "1.0"
          memory: 512M
      replicas: 2
    environment:
      JAVA_OPTS: "-Xms512m -Xmx1g -XX:+UseG1GC -XX:MaxGCPauseMillis=200"
    logging:
      driver: json-file
      options:
        max-size: "10m"
        max-file: "3"

  postgres:
    deploy:
      resources:
        limits:
          memory: 1G
```

啟動生產環境：
```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

## 監控與日誌

### 查看所有服務日誌

```bash
# 所有服務
docker compose logs -f

# 特定服務
docker compose logs -f app
docker compose logs -f postgres

# 最後 N 行
docker compose logs --tail 50 app
```

### 資源監控

```bash
# 即時資源使用
docker stats

# 特定容器
docker stats spring-app postgres-dev mongodb-dev redis-dev
```

## 常見問題排除

### 容器啟動失敗

```bash
# 查看容器狀態
docker compose ps -a

# 查看失敗容器日誌
docker compose logs app

# 進入容器排查
docker compose exec app sh
```

### 資料庫連線失敗

```bash
# 確認資料庫容器正在執行
docker compose ps postgres

# 從 app 容器測試連線
docker compose exec app sh -c "curl -v telnet://postgres:5432"

# 確認網路
docker network inspect spring-boot-demo_backend
```

### 重建特定服務

```bash
# 重建 app 服務（不影響資料庫）
docker compose up -d --build app

# 重建所有服務
docker compose up -d --build --force-recreate
```

## 實作練習

1. 使用完整的 docker-compose.yml 啟動所有服務
2. 透過 API 建立使用者、查詢使用者
3. 使用 `docker stats` 觀察資源使用
4. 練習 `docker compose down` 後重啟，確認資料持久化
5. 修改程式碼後只重建 app 服務

---

[← 上一章：Spring Boot 與 Docker](07-spring-boot-docker.md) | [下一章：DevContainer →](09-devcontainer.md)
