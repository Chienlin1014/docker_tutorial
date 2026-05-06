# 第二章：Docker 映像檔與容器

## Image（映像檔）

### 什麼是映像檔？

映像檔是一個**唯讀的模板**，包含了執行應用所需的一切：
- 作業系統基礎層
- 應用程式碼
- 依賴套件
- 環境變數
- 執行命令

### 映像檔的分層結構

Docker 映像檔採用**分層（Layer）**架構：

```
┌─────────────────────────────┐
│   應用程式碼 (Your Code)     │  ← Layer 4 (可寫層 - 容器)
├─────────────────────────────┤
│   依賴套件 (Dependencies)    │  ← Layer 3
├─────────────────────────────┤
│   JDK 21                    │  ← Layer 2
├─────────────────────────────┤
│   Ubuntu / Alpine Linux     │  ← Layer 1 (Base Image)
└─────────────────────────────┘
```

**分層的好處**：
- 層可以被不同映像檔共享，節省空間
- 只有修改的層需要重新下載/建構
- 加速建構和部署

### 映像檔操作

```bash
# 搜尋映像檔
docker search openjdk

# 下載映像檔
docker pull eclipse-temurin:21-jdk
docker pull postgres:16
docker pull mongo:7
docker pull redis:7

# 列出本機映像檔
docker images
# REPOSITORY          TAG       IMAGE ID       CREATED        SIZE
# eclipse-temurin     21-jdk    abc123def456   2 days ago     450MB
# postgres            16        789ghi012jkl   1 week ago     430MB

# 查看映像檔詳細資訊
docker inspect eclipse-temurin:21-jdk

# 查看映像檔的分層歷史
docker history eclipse-temurin:21-jdk

# 刪除映像檔
docker rmi eclipse-temurin:21-jdk

# 為映像檔加標籤
docker tag myapp:latest myapp:v1.0

# 匯出/匯入映像檔
docker save -o myapp.tar myapp:latest
docker load -i myapp.tar
```

### 映像檔命名規則

```
[registry/]repository[:tag]
```

範例：
- `ubuntu:22.04` - 官方映像檔，tag 為 22.04
- `eclipse-temurin:21-jdk-alpine` - 官方映像檔，Alpine 版本
- `myregistry.com/myteam/myapp:v1.0` - 自訂 registry

**常見 tag 慣例**：
- `latest` - 最新版本（預設）
- `21-jdk` - 特定版本
- `21-jdk-alpine` - Alpine Linux 基礎的精簡版
- `v1.0.0` - 語意化版本號

## Container（容器）

### 什麼是容器？

容器是映像檔的**執行實例**。你可以把它想像成：
- 映像檔是「Class（類別）」
- 容器是「Object（物件）」

一個映像檔可以建立多個容器，每個容器都是獨立的。

### 容器的生命週期

```
Created → Running → Paused → Running → Stopped → Removed
           ↓                              ↑
           └──────── Stopped ─────────────┘
```

### 基本容器操作

#### 建立並執行容器

```bash
# 基本執行
docker run eclipse-temurin:21-jdk java -version

# 背景執行 (-d = detach)
docker run -d --name my-postgres postgres:16

# 互動模式 (-it = interactive + tty)
docker run -it eclipse-temurin:21-jdk bash

# 指定端口映射 (-p 主機端口:容器端口)
docker run -d -p 5432:5432 --name my-postgres postgres:16

# 設定環境變數 (-e)
docker run -d \
  --name my-postgres \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=secret \
  -e POSTGRES_DB=mydb \
  -p 5432:5432 \
  postgres:16

# 掛載 Volume (-v 主機路徑:容器路徑)
docker run -d \
  --name my-postgres \
  -v postgres-data:/var/lib/postgresql/data \
  -p 5432:5432 \
  postgres:16

# 自動移除容器 (--rm: 容器停止後自動刪除)
docker run --rm eclipse-temurin:21-jdk java -version
```

#### 管理容器

```bash
# 列出執行中的容器
docker ps

# 列出所有容器
docker ps -a

# 停止容器
docker stop my-postgres

# 啟動已停止的容器
docker start my-postgres

# 重啟容器
docker restart my-postgres

# 刪除容器（需先停止）
docker stop my-postgres && docker rm my-postgres

# 強制刪除執行中的容器
docker rm -f my-postgres
```

#### 容器互動

```bash
# 進入執行中的容器
docker exec -it my-postgres bash

# 在容器中執行命令
docker exec my-postgres psql -U admin -d mydb -c "SELECT 1;"

# 查看容器日誌
docker logs my-postgres
docker logs -f my-postgres          # 持續輸出（follow）
docker logs --tail 100 my-postgres  # 最後 100 行

# 查看容器資源使用
docker stats my-postgres

# 查看容器詳細資訊
docker inspect my-postgres

# 複製檔案 (主機 ↔ 容器)
docker cp ./local-file.sql my-postgres:/tmp/
docker cp my-postgres:/var/log/postgresql/ ./logs/
```

## 端口映射（Port Mapping）

容器預設是隔離的，需要透過端口映射讓外部存取：

```
┌────────────────────────────────────────┐
│            Host (主機)                  │
│                                        │
│  localhost:5432 ─────┐                 │
│  localhost:8080 ───┐ │                 │
│                    │ │                 │
│  ┌─────────────────┼─┼──────────────┐ │
│  │   Docker        │ │              │ │
│  │                 │ │              │ │
│  │  ┌──────────┐  │ │  ┌────────┐  │ │
│  │  │ App:8080 │←─┘ │  │PG:5432 │←─┘ │ │
│  │  └──────────┘    │  └────────┘    │ │
│  └───────────────────────────────────┘ │
└────────────────────────────────────────┘
```

```bash
# -p <host_port>:<container_port>
docker run -d -p 8080:8080 myapp         # 指定主機端口
docker run -d -p 127.0.0.1:8080:8080 myapp  # 綁定特定 IP
docker run -d -P myapp                      # 隨機主機端口
```

## Volume（資料卷）

容器刪除後資料會遺失，Volume 提供資料持久化：

### Volume 類型

```bash
# 1. Named Volume（命名卷）- Docker 管理，推薦用於資料庫
docker run -d -v postgres-data:/var/lib/postgresql/data postgres:16

# 2. Bind Mount（綁定掛載）- 主機目錄，推薦用於開發
docker run -d -v $(pwd)/data:/var/lib/postgresql/data postgres:16

# 3. tmpfs Mount - 記憶體中，容器停止即消失
docker run -d --tmpfs /tmp myapp
```

### Volume 操作

```bash
# 建立 Volume
docker volume create my-data

# 列出所有 Volume
docker volume ls

# 查看 Volume 詳細資訊
docker volume inspect my-data

# 刪除 Volume
docker volume rm my-data

# 清理未使用的 Volume
docker volume prune
```

## Network（網路）

### Docker 網路類型

```bash
# 列出網路
docker network ls

# 建立自訂網路
docker network create my-network

# 將容器加入網路
docker run -d --name app --network my-network myapp
docker run -d --name db --network my-network postgres:16

# 在同一網路中，容器可以用名稱互相連線
# app 容器中可以用 "db:5432" 連接 PostgreSQL
```

## 實作練習

### 練習 1: 執行 PostgreSQL 容器

```bash
# 建立並執行 PostgreSQL
docker run -d \
  --name practice-postgres \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=secret123 \
  -e POSTGRES_DB=practice \
  -p 5432:5432 \
  -v practice-pg-data:/var/lib/postgresql/data \
  postgres:16

# 進入容器操作資料庫
docker exec -it practice-postgres psql -U admin -d practice

# 在 psql 中執行:
# CREATE TABLE users (id SERIAL PRIMARY KEY, name VARCHAR(100));
# INSERT INTO users (name) VALUES ('Docker User');
# SELECT * FROM users;
# \q
```

### 練習 2: 執行 Java 容器

```bash
# 建立一個簡單的 Java 檔案
echo 'public class Hello { public static void main(String[] args) { System.out.println("Hello from Docker with Java 21!"); } }' > Hello.java

# 使用 Java 21 容器編譯並執行
docker run --rm -v $(pwd):/app -w /app eclipse-temurin:21-jdk sh -c "javac Hello.java && java Hello"
```

### 練習 3: 容器間通訊

```bash
# 建立網路
docker network create practice-net

# 啟動 PostgreSQL
docker run -d \
  --name pg-server \
  --network practice-net \
  -e POSTGRES_PASSWORD=secret \
  postgres:16

# 從另一個容器連線
docker run --rm \
  --network practice-net \
  postgres:16 \
  psql -h pg-server -U postgres -c "SELECT version();"

# 清理
docker stop pg-server && docker rm pg-server
docker network rm practice-net
```

---

[← 上一章：Docker 簡介與安裝](01-docker-introduction.md) | [下一章：Dockerfile 撰寫 →](03-dockerfile.md)
