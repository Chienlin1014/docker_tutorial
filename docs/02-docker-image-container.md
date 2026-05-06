# 第二章：Docker 映像檔與容器

## 前言

上一章我們了解了 Docker 的基本概念和安裝方式。
這一章我們要**動手操作**——深入學習映像檔（Image）和容器（Container）的各種操作。

> 💡 建議：請一邊閱讀一邊在終端機中跟著操作，光看不練是學不會的！

---

## 映像檔（Image）深入理解

### 回顧：什麼是映像檔？

映像檔是一個**唯讀的模板**，包含了執行應用所需的一切：作業系統基礎層、應用程式碼、依賴套件、環境變數和執行命令。

你可以把映像檔想像成一張「光碟」——裡面的內容是固定的，但你可以用同一張光碟安裝很多台電腦。

### 映像檔的分層結構（Layer System）

這是 Docker 最聰明的設計之一。映像檔不是一個巨大的檔案，而是由**多層（Layer）**疊加而成的：

```
┌─────────────────────────────┐
│   Layer 4: COPY app.jar     │  ← 你的應用程式（每次修改程式碼都會變）
├─────────────────────────────┤
│   Layer 3: RUN mvn install  │  ← 依賴套件（pom.xml 不變就不會重建）
├─────────────────────────────┤
│   Layer 2: JDK 21           │  ← Java 環境（幾乎不變）
├─────────────────────────────┤
│   Layer 1: Ubuntu Linux     │  ← 基礎 OS（幾乎不變）
└─────────────────────────────┘
```

#### 為什麼要分層？三個好處：

**好處 1：空間共享**

假設你有兩個 Java 應用，都基於 `eclipse-temurin:21-jdk`：

```
App A                          App B
┌──────────────┐              ┌──────────────┐
│ App A 程式碼  │ ← 不同       │ App B 程式碼  │ ← 不同
├──────────────┤              ├──────────────┤
│              │              │              │
│ eclipse-temurin:21-jdk      │ ← 完全相同！只儲存一份
│ (共享！不會重複佔空間)       │
│              │              │              │
└──────────────┘              └──────────────┘
```

兩個應用共用同一份 JDK 層，省了 400MB！

**好處 2：建構加速**

只有修改過的層需要重新建構。如果你只改了 Java 程式碼，Docker 只需要重建最上面那一層。

**好處 3：下載加速**

從 Docker Hub 下載映像檔時，已有的層不需要重新下載。

### 從 Docker Hub 下載映像檔

Docker Hub（https://hub.docker.com）是最大的公開映像檔倉庫。讓我們下載一些常用的映像檔：

```bash
# 下載 Java 21 JDK
docker pull eclipse-temurin:21-jdk
```

你會看到這樣的輸出（注意每一行都是一個「層」）：
```
21-jdk: Pulling from library/eclipse-temurin
6a299ae9cfd5: Pull complete       ← Layer 1: 基礎 OS
1234abcd5678: Pull complete       ← Layer 2: 一些工具
abcdef123456: Pull complete       ← Layer 3: JDK 檔案
Digest: sha256:abc123...
Status: Downloaded newer image for eclipse-temurin:21-jdk
docker.io/library/eclipse-temurin:21-jdk
```

繼續下載教學中會用到的映像檔：

```bash
# 下載 PostgreSQL 16
docker pull postgres:16

# 下載 MongoDB 7
docker pull mongo:7

# 下載 Redis 7（Alpine 精簡版）
docker pull redis:7-alpine
```

### 查看本機映像檔

```bash
docker images
```

輸出範例：
```
REPOSITORY          TAG         IMAGE ID       CREATED        SIZE
eclipse-temurin     21-jdk      abc123def456   2 days ago     450MB
postgres            16          789ghi012jkl   1 week ago     430MB
mongo               7           mno345pqr678   3 days ago     750MB
redis               7-alpine    stu901vwx234   5 days ago     40MB
hello-world         latest      yz5678abc901   2 months ago   13.3kB
ubuntu              latest      def234ghi567   1 week ago     77.9MB
```

**欄位說明**：
- `REPOSITORY`: 映像檔名稱
- `TAG`: 版本標籤（如 `21-jdk`、`16`、`latest`）
- `IMAGE ID`: 映像檔唯一 ID（12 碼縮寫）
- `CREATED`: 映像檔建立時間（在 Docker Hub 上的建構時間，不是你下載的時間）
- `SIZE`: 映像檔大小

### 映像檔命名規則詳解

映像檔的完整名稱格式是：

```
[registry主機/][使用者名/]映像檔名[:標籤]
```

讓我們用範例來理解：

```bash
# 1. 官方映像檔（省略 registry 和使用者名）
ubuntu:22.04
# 完整寫法其實是: docker.io/library/ubuntu:22.04

# 2. 使用者映像檔
bitnami/postgresql:16
# 完整寫法: docker.io/bitnami/postgresql:16

# 3. 私有 Registry
mycompany.com/backend/user-service:v1.2.3

# 4. 不寫 tag 預設是 latest
ubuntu
# 等同於: ubuntu:latest
```

#### 常見標籤（Tag）命名慣例：

```bash
eclipse-temurin:21-jdk          # 含完整 JDK（能編譯 Java）
eclipse-temurin:21-jre          # 只含 JRE（只能執行 Java，更小）
eclipse-temurin:21-jdk-alpine   # Alpine Linux 版（超精簡，約 200MB）
eclipse-temurin:21-jdk-jammy    # 基於 Ubuntu Jammy 的版本

postgres:16                     # PostgreSQL 16 最新小版本
postgres:16.1                   # 指定精確版本號
postgres:16-alpine              # Alpine 精簡版

redis:7                         # Redis 7 最新小版本
redis:7-alpine                  # Alpine 精簡版（只有 ~40MB！）
```

> ⚠️ **最佳實踐**: 不要在正式環境使用 `latest` 標籤！因為 `latest` 會隨時間改變，可能造成不可預期的問題。請使用具體版本號（如 `postgres:16`）。

### 映像檔詳細資訊

```bash
# 查看映像檔的完整資訊（JSON 格式）
docker inspect eclipse-temurin:21-jdk
```

輸出會很長，但有幾個重要的部分：

```json
{
    "Id": "sha256:abc123...",
    "Created": "2024-01-15T10:30:00Z",
    "Config": {
        "Env": [
            "JAVA_HOME=/opt/java/openjdk",
            "PATH=/opt/java/openjdk/bin:/usr/local/sbin:..."
        ],
        "Cmd": ["jshell"],
        "WorkingDir": "",
        "ExposedPorts": {}
    },
    "Architecture": "amd64",
    "Os": "linux",
    "Size": 450000000
}
```

```bash
# 查看映像檔的建構歷史（每一層做了什麼）
docker history eclipse-temurin:21-jdk
```

輸出範例：
```
IMAGE          CREATED       CREATED BY                                      SIZE
abc123def456   2 days ago    CMD ["jshell"]                                  0B
<missing>      2 days ago    ENV JAVA_HOME=/opt/java/openjdk                 0B
<missing>      2 days ago    COPY --from=... /opt/java/openjdk /opt/java...  300MB
<missing>      2 days ago    RUN apt-get update && apt-get install -y...     50MB
<missing>      3 days ago    /bin/sh -c #(nop) ADD file:xxx in /             100MB
```

### 映像檔管理操作

```bash
# 為映像檔加標籤（不會複製，只是別名）
docker tag eclipse-temurin:21-jdk my-java:latest
docker images
# 你會看到兩個名字指向同一個 IMAGE ID

# 刪除映像檔
docker rmi hello-world
# 如果有容器正在使用這個映像檔，需要先刪除容器，或用 -f 強制刪除

# 匯出映像檔為檔案（可以用隨身碟帶走！）
docker save -o my-java.tar eclipse-temurin:21-jdk
# 會產生一個 my-java.tar 檔案

# 從檔案匯入映像檔
docker load -i my-java.tar
# 適合在沒有網路的環境中使用
```

---

## 容器（Container）深入理解

### 回顧：什麼是容器？

容器是映像檔的**執行實例**。

如果映像檔是「Class」，容器就是「Object（物件）」：
- 一個 Class 可以 new 出多個 Object
- 一個映像檔可以 run 出多個容器
- 每個容器都是獨立的

### 容器的生命週期

```
                ┌─ docker pause ─→ Paused ─ docker unpause ─┐
                │                                            │
Created ─ docker start ─→ Running ─ docker stop ─→ Stopped ─→ docker rm ─→ Removed
    ↑                        │                        ↑
    │                        └── docker restart ──────┘
    │
docker create（只建立不執行）
docker run = docker create + docker start
```

讓我們逐一實際操作：

### docker run 完整教學

`docker run` 是最常用的命令。它做三件事：
1. 下載映像檔（如果本機沒有）
2. 建立容器
3. 啟動容器

#### 最基本的用法

```bash
docker run eclipse-temurin:21-jdk java -version
```

輸出：
```
openjdk version "21.0.2" 2024-01-16 LTS
OpenJDK Runtime Environment Temurin-21.0.2+13 (build 21.0.2+13-LTS)
OpenJDK 64-Bit Server VM Temurin-21.0.2+13 (build 21.0.2+13-LTS, mixed mode, sharing)
```

Java 程式執行完就結束了，容器也隨之停止。

#### 常用參數詳解

讓我們一個一個學習 `docker run` 的重要參數：

##### `-d`（detach）：背景執行

```bash
# 前景執行（會佔住終端機）
docker run postgres:16

# 背景執行（終端機可以繼續用）
docker run -d postgres:16
```

背景執行會輸出容器 ID：
```
a1b2c3d4e5f6789012345678901234567890abcdefghijklmnop
```

##### `--name`：自訂容器名稱

```bash
# 沒有指定名稱 → Docker 隨機命名（如 "angry_beaver"）
docker run -d postgres:16

# 指定名稱 → 容易識別和管理
docker run -d --name my-database postgres:16
```

> ⚠️ 容器名稱必須唯一！如果已經有一個叫 `my-database` 的容器，需要先刪除才能建立同名的。

##### `-p`（port）：端口映射

容器預設是**完全隔離**的，外面的世界連不到容器裡面。
我們需要端口映射來「開一扇門」：

```
格式: -p <主機端口>:<容器端口>

                   主機 (你的電腦)
                   ┌──────────────────────────┐
 瀏覽器 ──→ :8080  │                          │
                   │  ┌────────────────────┐  │
                   │  │    Docker 容器       │  │
                   │  │                    │  │
     :8080 ═══════════→ :8080 (App)        │  │
                   │  │                    │  │
                   │  └────────────────────┘  │
                   └──────────────────────────┘
```

```bash
# 將主機的 5432 端口對應到容器的 5432 端口
docker run -d --name my-pg -p 5432:5432 postgres:16
# 現在你可以用 localhost:5432 連接容器裡的 PostgreSQL

# 你也可以用不同的主機端口
docker run -d --name my-pg2 -p 5433:5432 postgres:16
# 用 localhost:5433 連接這個容器的 PostgreSQL

# 同時映射多個端口
docker run -d --name my-app -p 8080:8080 -p 8443:8443 my-web-app
```

##### `-e`（environment）：設定環境變數

```bash
docker run -d \
  --name my-postgres \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=secret123 \
  -e POSTGRES_DB=mydb \
  -p 5432:5432 \
  postgres:16
```

> 📌 每個映像檔支援的環境變數不同，可以在 Docker Hub 的映像檔頁面找到說明。

##### `-v`（volume）：掛載資料卷

容器刪除後，裡面的資料會消失。使用 Volume 可以讓資料持久保存：

```bash
docker run -d \
  --name my-postgres \
  -v postgres-data:/var/lib/postgresql/data \
  -p 5432:5432 \
  -e POSTGRES_PASSWORD=secret123 \
  postgres:16
```

這樣即使刪除容器，資料也保存在 `postgres-data` 這個 Volume 中。
（Volume 會在第五章詳細講解）

##### `--rm`：容器停止後自動刪除

```bash
# 一次性使用（執行完就自動刪除容器）
docker run --rm eclipse-temurin:21-jdk java -version
# 執行完後 docker ps -a 不會看到這個容器
```

##### `-it`（interactive + tty）：互動模式

```bash
# 進入容器的 Shell（就像 SSH 到一台遠端機器）
docker run -it ubuntu bash

# 進入後你可以做任何事：
root@abc123:/# ls
root@abc123:/# apt-get update
root@abc123:/# exit   # 離開
```

#### 完整範例：啟動一個 PostgreSQL 資料庫

讓我們結合以上所有參數，啟動一個完整配置的 PostgreSQL：

```bash
docker run -d \
  --name my-postgres \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=secret123 \
  -e POSTGRES_DB=mydb \
  -p 5432:5432 \
  -v postgres-data:/var/lib/postgresql/data \
  postgres:16
```

**逐行解釋**：
- `docker run -d`: 在背景執行
- `--name my-postgres`: 容器命名為 my-postgres
- `-e POSTGRES_USER=admin`: 資料庫使用者名稱設為 admin
- `-e POSTGRES_PASSWORD=secret123`: 密碼設為 secret123
- `-e POSTGRES_DB=mydb`: 預設建立一個名為 mydb 的資料庫
- `-p 5432:5432`: 主機 5432 端口映射到容器 5432 端口
- `-v postgres-data:/var/lib/postgresql/data`: 資料儲存到名為 postgres-data 的 Volume
- `postgres:16`: 使用 PostgreSQL 16 映像檔

輸出：
```
Unable to find image 'postgres:16' locally
16: Pulling from library/postgres
...（下載過程）...
Status: Downloaded newer image for postgres:16
a1b2c3d4e5f6789012345678901234567890abcdefghijklmnop
```

驗證是否啟動成功：
```bash
docker ps
```

```
CONTAINER ID   IMAGE         COMMAND                  CREATED         STATUS         PORTS                    NAMES
a1b2c3d4e5f6   postgres:16   "docker-entrypoint.s…"   5 seconds ago   Up 3 seconds   0.0.0.0:5432->5432/tcp   my-postgres
```

看到 `STATUS` 是 `Up X seconds` 就代表正在執行 ✅

### 容器管理操作

#### 查看容器

```bash
# 查看正在執行的容器
docker ps

# 查看所有容器（包含已停止的）
docker ps -a

# 只顯示容器 ID（適合用在腳本中）
docker ps -q

# 格式化輸出（自訂顯示欄位）
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"
```

最後一個命令的輸出更簡潔：
```
NAMES          STATUS         PORTS
my-postgres    Up 5 minutes   0.0.0.0:5432->5432/tcp
```

#### 停止和啟動容器

```bash
# 停止容器（會發送 SIGTERM 信號，讓程式優雅結束）
docker stop my-postgres
# 預設等待 10 秒，如果程式沒結束就強制終止

# 查看狀態
docker ps -a
# STATUS 會變成 Exited (0)

# 重新啟動容器（之前的資料都還在！）
docker start my-postgres

# 重啟容器（= stop + start）
docker restart my-postgres
```

#### 刪除容器

```bash
# 刪除已停止的容器
docker stop my-postgres
docker rm my-postgres

# 強制刪除正在執行的容器
docker rm -f my-postgres

# 刪除所有已停止的容器
docker container prune
```

你會看到：
```
WARNING! This will remove all stopped containers.
Are you sure you want to continue? [y/N] y
Deleted Containers:
a1b2c3d4e5f6
f6e5d4c3b2a1
Total reclaimed space: 120MB
```

### 容器互動操作

#### docker exec：在容器中執行命令

`docker exec` 讓你在**已經執行中**的容器裡面執行命令：

```bash
# 首先確保 PostgreSQL 容器正在執行
docker run -d --name my-postgres -e POSTGRES_PASSWORD=secret123 -p 5432:5432 postgres:16

# 在容器中執行一個命令
docker exec my-postgres psql -U postgres -c "SELECT version();"
```

輸出：
```
                                                 version
---------------------------------------------------------------------------------------------------------
 PostgreSQL 16.1 on x86_64-pc-linux-gnu, compiled by gcc (Debian 12.2.0-14) 12.2.0, 64-bit
(1 row)
```

```bash
# 進入容器的互動式 Shell
docker exec -it my-postgres bash
```

現在你在容器裡面了：
```bash
# 容器內部
root@a1b2c3d4:/# whoami
root

root@a1b2c3d4:/# psql -U postgres
psql (16.1 (Debian 16.1-1.pgdg120+1))
Type "help" for help.

postgres=# \l
                                  List of databases
   Name    |  Owner   | Encoding | Locale Provider |   Collate   |    Ctype    |
-----------+----------+----------+-----------------+-------------+-------------+
 postgres  | postgres | UTF8     | libc            | en_US.utf8  | en_US.utf8  |
 template0 | postgres | UTF8     | libc            | en_US.utf8  | en_US.utf8  |
 template1 | postgres | UTF8     | libc            | en_US.utf8  | en_US.utf8  |

postgres=# CREATE DATABASE testdb;
CREATE DATABASE

postgres=# \q

root@a1b2c3d4:/# exit
```

#### docker logs：查看容器日誌

```bash
# 查看所有日誌
docker logs my-postgres

# 持續輸出新的日誌（像 tail -f）
docker logs -f my-postgres
# 按 Ctrl+C 停止

# 只看最後 20 行
docker logs --tail 20 my-postgres

# 顯示時間戳
docker logs -t my-postgres

# 組合使用：有時間戳、只看最後 10 行、持續輸出
docker logs -t --tail 10 -f my-postgres
```

日誌輸出範例：
```
2024-01-15 10:30:00.123 UTC [1] LOG:  starting PostgreSQL 16.1
2024-01-15 10:30:00.456 UTC [1] LOG:  listening on IPv4 address "0.0.0.0", port 5432
2024-01-15 10:30:00.789 UTC [1] LOG:  database system is ready to accept connections
```

#### docker stats：即時監控資源使用

```bash
docker stats my-postgres
```

輸出（會持續更新）：
```
CONTAINER ID   NAME          CPU %   MEM USAGE / LIMIT     MEM %   NET I/O          BLOCK I/O
a1b2c3d4e5f6   my-postgres   0.15%   35.2MiB / 7.775GiB   0.44%   1.45kB / 0B      8.19MB / 40.96kB
```

按 `Ctrl+C` 停止。

#### docker cp：在主機和容器之間複製檔案

```bash
# 從主機複製檔案到容器
echo "SELECT 1;" > test.sql
docker cp test.sql my-postgres:/tmp/test.sql
# 現在容器的 /tmp/ 目錄下有 test.sql 了

# 驗證
docker exec my-postgres ls /tmp/
# test.sql

# 從容器複製檔案到主機
docker cp my-postgres:/var/lib/postgresql/data/postgresql.conf ./pg-config-backup.conf
# 把容器裡的 PostgreSQL 設定檔複製出來
```

---

## 端口映射（Port Mapping）詳解

### 為什麼需要端口映射？

容器有自己獨立的網路空間。就像容器住在一間「密室」裡：
- 密室裡面的人可以對外面喊話（容器可以存取外部網路）
- 但外面的人看不到密室的門（外部無法存取容器內的服務）
- 端口映射就是在牆上開一扇門（讓外部可以連進來）

```
                    你的電腦 (主機)
                    ┌──────────────────────────────────────────┐
                    │                                          │
  瀏覽器/curl ─→ localhost:5432 ─────┐                        │
                    │                │                        │
  瀏覽器/curl ─→ localhost:8080 ───┐ │                        │
                    │              │ │                        │
                    │  ┌───────────┼─┼──────────────────┐     │
                    │  │  Docker   │ │                  │     │
                    │  │           │ │                  │     │
                    │  │  ┌────────┼─┼────────┐        │     │
                    │  │  │        │ │        │        │     │
                    │  │  │ App ←──┘ │ PG ←───┘        │     │
                    │  │  │ :8080    │ :5432            │     │
                    │  │  │          │                  │     │
                    │  │  └──────────┴────────┘        │     │
                    │  └───────────────────────────────┘     │
                    └──────────────────────────────────────────┘
```

### 端口映射的各種寫法

```bash
# 基本映射：主機 5432 → 容器 5432
docker run -d -p 5432:5432 postgres:16

# 不同端口：主機 15432 → 容器 5432
# （當主機的 5432 已經被佔用時很有用）
docker run -d -p 15432:5432 postgres:16

# 只允許本機連線（更安全）
docker run -d -p 127.0.0.1:5432:5432 postgres:16

# 讓 Docker 自動分配主機端口
docker run -d -P postgres:16
# 用 docker ps 查看分配到的端口

# 多個端口映射
docker run -d -p 8080:8080 -p 8443:8443 -p 9090:9090 my-app
```

---

## 資料卷（Volume）概念預覽

> 📌 資料卷會在第五章詳細講解，這裡先建立基本概念。

### 容器資料的致命問題

```bash
# 啟動一個 PostgreSQL，不掛載 Volume
docker run -d --name test-pg -e POSTGRES_PASSWORD=test postgres:16

# 等幾秒讓資料庫啟動
docker exec test-pg psql -U postgres -c "CREATE TABLE demo(id int); INSERT INTO demo VALUES(42);"
docker exec test-pg psql -U postgres -c "SELECT * FROM demo;"
# 輸出: 42 ✅

# 刪除容器
docker rm -f test-pg

# 重新建立同名容器
docker run -d --name test-pg -e POSTGRES_PASSWORD=test postgres:16

# 查詢資料
docker exec test-pg psql -U postgres -c "SELECT * FROM demo;"
# ❌ ERROR: relation "demo" does not exist
# 資料沒了！
```

### Volume 的解決方式

```bash
# 使用 Named Volume
docker run -d --name test-pg \
  -e POSTGRES_PASSWORD=test \
  -v my-pg-data:/var/lib/postgresql/data \
  postgres:16

# 建立資料
docker exec test-pg psql -U postgres -c "CREATE TABLE demo(id int); INSERT INTO demo VALUES(42);"

# 刪除容器
docker rm -f test-pg

# 重新建立（掛載同一個 Volume）
docker run -d --name test-pg \
  -e POSTGRES_PASSWORD=test \
  -v my-pg-data:/var/lib/postgresql/data \
  postgres:16

# 查詢資料
docker exec test-pg psql -U postgres -c "SELECT * FROM demo;"
# 輸出: 42 ✅ 資料還在！
```

### Volume 管理

```bash
# 列出所有 Volume
docker volume ls

# 查看 Volume 詳細資訊
docker volume inspect my-pg-data

# 刪除 Volume（⚠️ 資料會永久消失）
docker volume rm my-pg-data

# 清理所有未使用的 Volume
docker volume prune
```

---

## 容器網路（Network）概念預覽

### 容器之間如何通訊？

預設情況下，每個容器都有自己獨立的網路。要讓容器之間通訊，最好的方式是建立**自訂網路**：

```bash
# 建立一個自訂網路
docker network create my-network

# 啟動 PostgreSQL，加入這個網路
docker run -d \
  --name pg-server \
  --network my-network \
  -e POSTGRES_PASSWORD=secret123 \
  postgres:16

# 從另一個容器連線到 PostgreSQL（透過容器名稱！）
docker run --rm \
  --network my-network \
  postgres:16 \
  psql -h pg-server -U postgres -c "SELECT version();"
```

**重點：在同一個網路中，容器可以用「容器名稱」當作主機名稱來互相連線！**

這就是為什麼在 Docker Compose 中，Spring Boot 的資料庫連線是：
```
jdbc:postgresql://postgres:5432/mydb
                  ^^^^^^^^
                  這裡用的是容器/服務名稱，不是 localhost！
```

```bash
# 清理
docker rm -f pg-server
docker network rm my-network
```

---

## 實作練習

### 練習 1: PostgreSQL 完整操作流程

跟著做一遍完整的流程：

```bash
# 1. 建立並啟動 PostgreSQL
docker run -d \
  --name practice-pg \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=mypassword \
  -e POSTGRES_DB=practice \
  -p 5432:5432 \
  -v practice-data:/var/lib/postgresql/data \
  postgres:16

# 2. 確認容器執行中
docker ps

# 3. 進入資料庫
docker exec -it practice-pg psql -U admin -d practice

# 4. 在 psql 中操作（SQL 命令）：
CREATE TABLE students (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    age INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO students (name, age) VALUES ('小明', 20);
INSERT INTO students (name, age) VALUES ('小華', 22);
INSERT INTO students (name, age) VALUES ('小美', 21);

SELECT * FROM students;

-- 離開 psql
\q

# 5. 停止容器
docker stop practice-pg

# 6. 確認容器已停止
docker ps -a

# 7. 重新啟動
docker start practice-pg

# 8. 驗證資料還在
docker exec practice-pg psql -U admin -d practice -c "SELECT * FROM students;"

# 9. 清理（練習完成後）
docker rm -f practice-pg
# 注意：Volume 還在，資料不會消失
docker volume ls | findstr practice-data
```

### 練習 2: 在 Java 容器中寫程式

```bash
# 1. 啟動一個 Java 21 容器（互動模式）
docker run -it --rm eclipse-temurin:21-jdk bash

# 2. 在容器中建立並執行 Java 程式
cat > Hello.java << 'EOF'
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Hello {
    public static void main(String[] args) {
        var now = LocalDateTime.now();
        var formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        
        System.out.println("Hello from Docker!");
        System.out.println("Java version: " + System.getProperty("java.version"));
        System.out.println("OS: " + System.getProperty("os.name"));
        System.out.println("Current time: " + now.format(formatter));
        System.out.println("Available processors: " + Runtime.getRuntime().availableProcessors());
        System.out.println("Max memory: " + Runtime.getRuntime().maxMemory() / 1024 / 1024 + "MB");
    }
}
EOF

# 3. 編譯並執行
javac Hello.java
java Hello

# 4. 離開容器
exit
```

### 練習 3: 容器間通訊

```bash
# 1. 建立網路
docker network create practice-net

# 2. 啟動 PostgreSQL
docker run -d \
  --name pg-server \
  --network practice-net \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=secret \
  -e POSTGRES_DB=testdb \
  postgres:16

# 3. 等待 PostgreSQL 啟動（約 3-5 秒）

# 4. 從另一個容器透過名稱連線
docker run --rm \
  --network practice-net \
  postgres:16 \
  psql -h pg-server -U admin -d testdb -c "
    CREATE TABLE test (message TEXT);
    INSERT INTO test VALUES ('Hello from another container!');
    SELECT * FROM test;
  "

# 你應該會看到：
#       message
# --------------------------
#  Hello from another container!
# (1 row)

# 5. 清理
docker rm -f pg-server
docker network rm practice-net
```

## 本章重點回顧

1. **映像檔是分層的**：共享、快取、加速
2. **docker run 是最重要的命令**：`-d`（背景）、`-p`（端口）、`-e`（環境變數）、`-v`（資料卷）、`--name`（命名）
3. **docker exec 進入容器**：用 `-it` 參數進入互動模式
4. **docker logs 查看日誌**：用 `-f` 持續輸出
5. **Volume 保護資料**：容器可以刪除重建，資料不會消失
6. **Network 讓容器互通**：同一網路中用容器名稱當主機名

---

[← 上一章：Docker 簡介與安裝](01-docker-introduction.md) | [下一章：Dockerfile 撰寫 →](03-dockerfile.md)
