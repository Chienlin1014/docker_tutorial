# 第六章：NoSQL 資料庫 - MongoDB & Redis

## MongoDB

### MongoDB 簡介

MongoDB 是一個文件型（Document）NoSQL 資料庫：
- 儲存 JSON/BSON 格式的文件
- 彈性的 Schema（不需要預先定義結構）
- 適合儲存非結構化或半結構化資料
- 水平擴展能力強

### Docker 啟動 MongoDB

```bash
docker run -d \
  --name mongodb-dev \
  -e MONGO_INITDB_ROOT_USERNAME=admin \
  -e MONGO_INITDB_ROOT_PASSWORD=secret123 \
  -e MONGO_INITDB_DATABASE=springboot_db \
  -p 27017:27017 \
  -v mongodb-data:/data/db \
  mongo:7
```

### Docker Compose 配置

```yaml
services:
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
      # 資料持久化
      - mongodb-data:/data/db
      # 初始化腳本
      - ./mongo-init:/docker-entrypoint-initdb.d
    healthcheck:
      test: ["CMD", "mongosh", "--eval", "db.adminCommand('ping')"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
    restart: unless-stopped

volumes:
  mongodb-data:
    driver: local
```

### MongoDB 資料持久化

```
MongoDB 資料存儲路徑: /data/db
```

```yaml
volumes:
  # Named Volume（推薦）
  - mongodb-data:/data/db

  # 或 Bind Mount
  - ./mongodb-data:/data/db
```

### 初始化腳本

```javascript
// mongo-init/01-init.js
// 此腳本在容器首次啟動時自動執行

db = db.getSiblingDB('springboot_db');

// 建立集合
db.createCollection('sessions');

// 建立索引
db.sessions.createIndex({ "userId": 1 });
db.sessions.createIndex({ "expiresAt": 1 }, { expireAfterSeconds: 0 });

// 插入初始資料
db.sessions.insertMany([
  {
    userId: "user-001",
    token: "abc123",
    device: "Chrome/Windows",
    loginAt: new Date(),
    expiresAt: new Date(Date.now() + 86400000)
  },
  {
    userId: "user-002",
    token: "def456",
    device: "Safari/macOS",
    loginAt: new Date(),
    expiresAt: new Date(Date.now() + 86400000)
  }
]);

print('MongoDB initialization completed!');
```

### Spring Boot 連接 MongoDB

#### application.yml

```yaml
spring:
  data:
    mongodb:
      uri: mongodb://admin:secret123@localhost:27017/springboot_db?authSource=admin
      # 或分開寫
      # host: localhost
      # port: 27017
      # database: springboot_db
      # username: admin
      # password: secret123
      # authentication-database: admin
```

#### Docker 環境中

```yaml
spring:
  data:
    mongodb:
      uri: mongodb://admin:secret123@mongodb:27017/springboot_db?authSource=admin
      # 'mongodb' 是 docker-compose.yml 中的服務名稱
```

### 常用操作

```bash
# 進入 MongoDB Shell
docker exec -it mongodb-dev mongosh -u admin -p secret123 --authenticationDatabase admin

# 在 mongosh 中：
use springboot_db
show collections
db.sessions.find()
db.sessions.find({ userId: "user-001" })
db.sessions.countDocuments()

# 備份
docker exec mongodb-dev mongodump --uri="mongodb://admin:secret123@localhost:27017" --out=/tmp/backup
docker cp mongodb-dev:/tmp/backup ./mongo-backup

# 還原
docker cp ./mongo-backup mongodb-dev:/tmp/backup
docker exec mongodb-dev mongorestore --uri="mongodb://admin:secret123@localhost:27017" /tmp/backup
```

### 搭配 Mongo Express（Web 管理介面）

```yaml
services:
  mongodb:
    image: mongo:7
    environment:
      MONGO_INITDB_ROOT_USERNAME: admin
      MONGO_INITDB_ROOT_PASSWORD: secret123
    ports:
      - "27017:27017"
    volumes:
      - mongodb-data:/data/db

  mongo-express:
    image: mongo-express:latest
    environment:
      ME_CONFIG_MONGODB_ADMINUSERNAME: admin
      ME_CONFIG_MONGODB_ADMINPASSWORD: secret123
      ME_CONFIG_MONGODB_URL: mongodb://admin:secret123@mongodb:27017/
      ME_CONFIG_BASICAUTH: "false"
    ports:
      - "8081:8081"
    depends_on:
      - mongodb

volumes:
  mongodb-data:
```

啟動後開啟 http://localhost:8081 即可使用圖形化介面。

---

## Redis

### Redis 簡介

Redis 是一個高效能的鍵值（Key-Value）記憶體資料庫：
- 極高的讀寫效能（10萬+ ops/sec）
- 支援多種資料結構（String, List, Set, Hash, Sorted Set）
- 常用於快取、Session 管理、排行榜、訊息佇列
- 支援資料持久化（RDB/AOF）

### Docker 啟動 Redis

```bash
docker run -d \
  --name redis-dev \
  -p 6379:6379 \
  -v redis-data:/data \
  redis:7-alpine \
  redis-server --requirepass secret123 --appendonly yes
```

**參數說明**：
- `--requirepass secret123`: 設定密碼
- `--appendonly yes`: 啟用 AOF 持久化

### Docker Compose 配置

```yaml
services:
  redis:
    image: redis:7-alpine
    container_name: redis-dev
    command: redis-server --requirepass secret123 --appendonly yes --maxmemory 256mb --maxmemory-policy allkeys-lru
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    healthcheck:
      test: ["CMD", "redis-cli", "-a", "secret123", "ping"]
      interval: 10s
      timeout: 5s
      retries: 5
    restart: unless-stopped

volumes:
  redis-data:
    driver: local
```

### Redis 資料持久化

Redis 提供兩種持久化方式：

#### RDB（快照）

```bash
# 在 redis.conf 或 command 中設定
redis-server --save 60 1000  # 每 60 秒，若有 1000 次寫入則快照
```

#### AOF（追加日誌）⭐ 推薦

```bash
redis-server --appendonly yes --appendfsync everysec
```

| 方式 | 優點 | 缺點 |
|------|------|------|
| RDB | 檔案小、恢復快 | 可能遺失最後幾分鐘資料 |
| AOF | 資料更完整 | 檔案較大、恢復較慢 |

**Volume 掛載**：
```yaml
volumes:
  - redis-data:/data  # RDB 和 AOF 檔案都存在 /data 目錄
```

### 使用自訂 redis.conf

```yaml
services:
  redis:
    image: redis:7-alpine
    command: redis-server /usr/local/etc/redis/redis.conf
    volumes:
      - ./redis.conf:/usr/local/etc/redis/redis.conf
      - redis-data:/data
```

```conf
# redis.conf
requirepass secret123
maxmemory 256mb
maxmemory-policy allkeys-lru
appendonly yes
appendfsync everysec
```

### Spring Boot 連接 Redis

#### application.yml

```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
      password: secret123
      timeout: 2000ms
      lettuce:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 2
```

#### Docker 環境中

```yaml
spring:
  data:
    redis:
      host: redis        # docker-compose 服務名稱
      port: 6379
      password: secret123
```

### 常用操作

```bash
# 進入 Redis CLI
docker exec -it redis-dev redis-cli -a secret123

# 基本操作
SET greeting "Hello Docker!"
GET greeting
DEL greeting

# 查看所有 key
KEYS *

# 查看資訊
INFO server
INFO memory

# 清空資料庫
FLUSHDB    # 清空當前資料庫
FLUSHALL   # 清空所有資料庫

# 監控即時命令
MONITOR
```

### 搭配 RedisInsight（官方 GUI 工具）

```yaml
services:
  redis:
    image: redis:7-alpine
    command: redis-server --requirepass secret123 --appendonly yes
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data

  redis-insight:
    image: redis/redisinsight:latest
    ports:
      - "5540:5540"
    depends_on:
      - redis

volumes:
  redis-data:
```

啟動後開啟 http://localhost:5540，新增連線：host=`redis`, port=`6379`, password=`secret123`。

---

## 實作練習

### 練習 1: MongoDB 資料持久化
1. 啟動 MongoDB 容器（含 Volume）
2. 建立集合並插入文件
3. 刪除容器，重新啟動
4. 確認資料仍然存在

### 練習 2: Redis 快取
1. 啟動 Redis 容器（啟用 AOF）
2. 設定一些 Key-Value
3. 停止容器，重新啟動
4. 確認資料被持久化保留

### 練習 3: 組合使用
建立一個 docker-compose.yml 同時啟動：
- PostgreSQL（主要資料儲存）
- MongoDB（Session / 日誌儲存）
- Redis（快取）
- 各自搭配管理介面

---

[← 上一章：SQL 資料庫](05-sql-database.md) | [下一章：Spring Boot 與 Docker →](07-spring-boot-docker.md)
