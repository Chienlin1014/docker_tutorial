# 第七章：Spring Boot 與 Docker

## 專案概述

本章將建立一個完整的 Spring Boot 3.x + Java 21 專案，並將其容器化。
專案同時使用 PostgreSQL、MongoDB 和 Redis，展示真實世界的多資料庫架構。

### 專案功能
- **使用者管理 (PostgreSQL)**: CRUD 操作，關聯式資料
- **Session 管理 (MongoDB)**: 使用者登入 Session 記錄
- **快取層 (Redis)**: 使用者資料快取

### 技術堆疊
- Java 21 (LTS)
- Spring Boot 3.x
- Spring Data JPA (PostgreSQL)
- Spring Data MongoDB
- Spring Data Redis
- Maven

## 專案結構

```
spring-boot-demo/
├── Dockerfile
├── .dockerignore
├── docker-compose.yml
├── pom.xml
├── src/
│   └── main/
│       ├── java/com/example/demo/
│       │   ├── DemoApplication.java
│       │   ├── controller/
│       │   │   └── UserController.java
│       │   ├── model/
│       │   │   ├── User.java
│       │   │   └── Session.java
│       │   ├── repository/
│       │   │   ├── UserRepository.java
│       │   │   └── SessionRepository.java
│       │   └── service/
│       │       └── UserService.java
│       └── resources/
│           └── application.yml
└── .devcontainer/
    ├── devcontainer.json
    └── docker-compose.yml
```

## Dockerfile（多階段建構）

```dockerfile
# ===== 建構階段 =====
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /app

# 複製 Maven Wrapper 和 pom.xml
COPY mvnw pom.xml ./
COPY .mvn .mvn

# 確保 mvnw 有執行權限
RUN chmod +x mvnw

# 下載依賴（利用 Docker 快取層）
RUN ./mvnw dependency:go-offline -B

# 複製原始碼
COPY src ./src

# 打包（跳過測試，加速建構）
RUN ./mvnw package -DskipTests -B

# ===== 執行階段 =====
FROM eclipse-temurin:21-jre

WORKDIR /app

# 從建構階段複製 JAR 檔
COPY --from=builder /app/target/*.jar app.jar

# 建立非 root 使用者
RUN addgroup --system spring && adduser --system --ingroup spring spring
USER spring

# 暴露端口
EXPOSE 8080

# JVM 調優參數
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC"

# 健康檢查
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

# 啟動應用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

## .dockerignore

```
target/
.git/
.gitignore
.idea/
*.iml
*.md
docker-compose*.yml
.env
.devcontainer/
```

## docker-compose.yml

```yaml
services:
  # Spring Boot 應用
  app:
    build:
      context: .
      dockerfile: Dockerfile
    container_name: spring-app
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/springboot_db
      SPRING_DATASOURCE_USERNAME: admin
      SPRING_DATASOURCE_PASSWORD: secret123
      SPRING_DATA_MONGODB_URI: mongodb://admin:secret123@mongodb:27017/springboot_db?authSource=admin
      SPRING_DATA_REDIS_HOST: redis
      SPRING_DATA_REDIS_PASSWORD: secret123
    depends_on:
      postgres:
        condition: service_healthy
      mongodb:
        condition: service_healthy
      redis:
        condition: service_healthy
    networks:
      - app-network
    restart: unless-stopped

  # PostgreSQL
  postgres:
    image: postgres:16
    container_name: postgres-dev
    environment:
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: secret123
      POSTGRES_DB: springboot_db
    ports:
      - "5432:5432"
    volumes:
      - postgres-data:/var/lib/postgresql/data
    networks:
      - app-network
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d springboot_db"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
    restart: unless-stopped

  # MongoDB
  mongodb:
    image: mongo:7
    container_name: mongodb-dev
    environment:
      MONGO_INITDB_ROOT_USERNAME: admin
      MONGO_INITDB_ROOT_PASSWORD: secret123
      MONGO_INITDB_DATABASE: springboot_db
    ports:
      - "27017:27017"
    volumes:
      - mongodb-data:/data/db
    networks:
      - app-network
    healthcheck:
      test: ["CMD", "mongosh", "--eval", "db.adminCommand('ping')"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
    restart: unless-stopped

  # Redis
  redis:
    image: redis:7-alpine
    container_name: redis-dev
    command: redis-server --requirepass secret123 --appendonly yes
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    networks:
      - app-network
    healthcheck:
      test: ["CMD", "redis-cli", "-a", "secret123", "ping"]
      interval: 10s
      timeout: 5s
      retries: 5
    restart: unless-stopped

volumes:
  postgres-data:
  mongodb-data:
  redis-data:

networks:
  app-network:
    driver: bridge
```

## 建構與執行

```bash
# 進入專案目錄
cd spring-boot-demo

# 建構並啟動所有服務
docker compose up -d --build

# 查看狀態
docker compose ps

# 查看應用日誌
docker compose logs -f app

# 測試 API
curl http://localhost:8080/api/users
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"username": "docker_user", "email": "user@docker.com"}'

# 停止所有服務
docker compose down

# 停止並刪除資料
docker compose down -v
```

## 開發流程

### 只啟動資料庫（本地開發）

開發時，通常只需要容器化的資料庫，應用本身在 IDE 中執行：

```bash
# 只啟動資料庫服務
docker compose up -d postgres mongodb redis

# 在 IDE 中啟動 Spring Boot（使用 localhost 連接資料庫）
./mvnw spring-boot:run
```

### 開發 vs 正式環境配置

```yaml
# application.yml - 預設（開發環境，連接本地資料庫）
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/springboot_db

---
# application-docker.yml - Docker 環境
spring:
  config:
    activate:
      on-profile: docker
  datasource:
    url: jdbc:postgresql://postgres:5432/springboot_db
```

在 docker-compose.yml 中指定 profile：
```yaml
environment:
  SPRING_PROFILES_ACTIVE: docker
```

## 實作練習

1. 按照本章內容建構完整的 Spring Boot 映像檔
2. 使用 `docker compose up -d` 啟動完整堆疊
3. 測試各個 API 端點
4. 觀察資料在 PostgreSQL 和 MongoDB 中的儲存
5. 修改程式碼後重新建構，觀察 Docker 快取機制

---

[← 上一章：NoSQL 資料庫](06-nosql-database.md) | [下一章：多容器應用整合 →](08-multi-container.md)
