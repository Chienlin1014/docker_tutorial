# 第九章：DevContainer 開發環境

> **學習目標**：學會使用 VS Code DevContainer，讓整個開發團隊在完全一致的容器化環境中進行開發，實現「clone 就能跑」的零配置體驗。

---

## 9.1 什麼是 DevContainer？

### 真實世界的比喻

想像你是一位木工師傅，要教十個學徒做木工：

**沒有 DevContainer 的情境**（傳統開發）：
- 每個學徒要自己去五金行買鋸子、榔頭、捲尺…
- 有人買到公制捲尺，有人買英制的
- 有人的鋸子是舊款，切出來的邊不同
- 花了三天準備工具，結果每個人的工具組都不一樣
- 師傅說「照我的步驟做」，但每個人做出來的結果都不同
- 學徒說：「在我的工具組上明明可以用啊！」😫

**有 DevContainer 的情境**（容器化開發）：
- 師傅準備了一個**標準化工具箱**，裡面有所有需要的工具
- 每個學徒收到**完全相同**的工具箱
- 打開就能用，不需要自己去買任何工具
- 師傅的教學步驟在每個人身上都能完美執行
- 新學徒加入？給他一個工具箱就好！📦

**DevContainer 就是那個「標準化工具箱」**——它把整個開發環境（程式語言、工具、資料庫、設定）打包成一個容器，確保每個開發者的環境完全一致。

### 技術定義

DevContainer（Development Container）是一個由 VS Code 驅動的技術標準，它：

1. **將開發環境定義為程式碼**：用 `devcontainer.json` 描述需要什麼工具、什麼設定
2. **在 Docker 容器內執行 VS Code**：你的編輯器在本機，但所有程式碼執行和工具都在容器內
3. **自動安裝一切**：語言執行環境、套件管理器、VS Code 擴充套件、資料庫——全部自動化
4. **與版本控制整合**：`.devcontainer/` 目錄放在 Git 裡，所有人共用同一份設定

```
┌─────────────────────────────────────────────────────────┐
│                    你的電腦（Host）                       │
│                                                         │
│   ┌──────────────────┐        ┌──────────────────────┐  │
│   │    VS Code UI     │◄──────►│   Docker 容器         │  │
│   │   （在本機執行）    │ 遠端連線 │                      │  │
│   │                  │        │  📂 你的程式碼          │  │
│   │  你看到的介面      │        │  ☕ Java 21            │  │
│   │  在這裡            │        │  📦 Maven             │  │
│   │                  │        │  🔧 Git               │  │
│   │                  │        │  🐘 PostgreSQL         │  │
│   │                  │        │  🍃 MongoDB            │  │
│   │                  │        │  📮 Redis              │  │
│   └──────────────────┘        └──────────────────────┘  │
│                                                         │
└─────────────────────────────────────────────────────────┘
```

---

## 9.2 DevContainer vs Docker Compose：有什麼不同？

很多人會問：「我們第八章不是已經用 Docker Compose 了嗎？為什麼還需要 DevContainer？」

好問題！它們的目的完全不同：

| 比較項目 | Docker Compose（第八章） | DevContainer（本章） |
|---------|------------------------|---------------------|
| **主要目的** | 執行和部署應用 | 開發應用 |
| **程式碼在哪裡？** | 打包進映像檔（COPY） | 掛載到容器中（Volume） |
| **包含什麼？** | 應用 + 依賴服務 | IDE 工具 + 應用 + 依賴服務 |
| **給誰用？** | 部署工程師、測試人員、CI/CD | 開發者 |
| **修改程式碼後？** | 需要重新建構映像檔 | 即時生效（熱重載） |
| **有 IDE 整合嗎？** | 沒有 | 有！VS Code 擴充套件、設定全自動 |
| **能除錯嗎？** | 很困難 | 像本機一樣方便（中斷點、監控） |
| **典型指令** | `docker compose up -d` | 在 VS Code 中點擊 "Reopen in Container" |

### 用一張圖來理解

```
Docker Compose（部署/測試用）         DevContainer（開發用）
┌─────────────────────┐            ┌─────────────────────┐
│  📦 App Container    │            │  💻 Dev Container    │
│  ┌─────────────┐    │            │  ┌─────────────┐    │
│  │ 編譯好的 JAR  │    │            │  │ 原始碼 (掛載) │    │
│  │  (不能修改)  │    │            │  │  (可即時修改) │    │
│  └─────────────┘    │            │  ├─────────────┤    │
│                     │            │  │ Java + Maven │    │
│                     │            │  │ Git + Docker │    │
│                     │            │  │ VS Code 工具  │    │
│                     │            │  └─────────────┘    │
├─────────────────────┤            ├─────────────────────┤
│  🐘 PostgreSQL       │            │  🐘 PostgreSQL       │
│  🍃 MongoDB          │            │  🍃 MongoDB          │
│  📮 Redis            │            │  📮 Redis            │
└─────────────────────┘            └─────────────────────┘
```

> **💡 結論**：Docker Compose 是給「跑應用」的人用的，DevContainer 是給「寫程式」的人用的。兩者可以並存在同一個專案中。

---

## 9.3 前置需求（Step by Step 安裝）

### 第一步：安裝 VS Code

1. 前往 https://code.visualstudio.com/
2. 下載並安裝適合你作業系統的版本
3. 安裝完成後啟動 VS Code

驗證安裝：
```bash
code --version
```

預期輸出：
```
1.85.1
e7e037083ff4455cf320e344325dacb480062c3c
x64
```

### 第二步：確認 Docker Desktop 正在執行

```bash
docker --version
```

預期輸出：
```
Docker version 24.0.7, build afdd53b
```

```bash
# 確認 Docker 正在運行
docker ps
```

預期輸出：
```
CONTAINER ID   IMAGE   COMMAND   CREATED   STATUS   PORTS   NAMES
```

> 如果看到錯誤訊息 `Cannot connect to the Docker daemon`，請啟動 Docker Desktop。

### 第三步：安裝 Dev Containers 擴充套件

**方法 1：在 VS Code 中安裝**

1. 開啟 VS Code
2. 按 `Ctrl+Shift+X` 開啟擴充套件面板
3. 搜尋 `Dev Containers`
4. 找到 **Dev Containers**（發行者：Microsoft），點擊 **Install**

**方法 2：用命令列安裝**

```bash
code --install-extension ms-vscode-remote.remote-containers
```

預期輸出：
```
Installing extensions...
Installing extension 'ms-vscode-remote.remote-containers' v0.327.0...
Extension 'ms-vscode-remote.remote-containers' v0.327.0 was successfully installed.
```

**驗證安裝成功**：

在 VS Code 左下角，你應該會看到一個 **綠色的 `><` 圖示**。這就是 Remote 功能的標誌：

```
┌─────────────────────────────────────────────────────────┐
│  VS Code                                                │
│                                                         │
│                                                         │
│                     （VS Code 主畫面）                    │
│                                                         │
│                                                         │
├─────────────────────────────────────────────────────────┤
│ ><  ← 這個綠色圖示表示 Dev Containers 擴充套件已安裝      │
└─────────────────────────────────────────────────────────┘
```

---

## 9.4 DevContainer 專案結構

在我們的 Spring Boot 專案中，DevContainer 的配置檔案放在 `.devcontainer/` 目錄：

```
spring-boot-demo/
├── .devcontainer/               ← DevContainer 配置目錄
│   ├── devcontainer.json        ← 主配置檔（定義整個開發環境）
│   └── docker-compose.yml       ← 開發環境的 Docker Compose（定義所有容器）
├── src/                         ← 程式原始碼
├── pom.xml                      ← Maven 配置
├── Dockerfile                   ← 生產用的 Dockerfile
├── docker-compose.yml           ← 生產用的 Docker Compose
└── ...
```

> **💡 兩個 docker-compose.yml 的差異**
>
> | 檔案 | 位置 | 用途 |
> |------|------|------|
> | `docker-compose.yml` | 專案根目錄 | 生產部署用（第八章） |
> | `.devcontainer/docker-compose.yml` | .devcontainer/ 目錄 | 開發環境用（本章） |

---

## 9.5 devcontainer.json 完整解說

`devcontainer.json` 是 DevContainer 的靈魂，每一個欄位都有特定的意義。以下是完整配置與逐行解說：

```jsonc
{
  // ============================================================
  // 基本設定
  // ============================================================

  // 開發環境的名稱，會顯示在 VS Code 左下角的 >< 圖示旁邊
  // 你可以取任何容易辨識的名稱
  "name": "Spring Boot Dev Environment",

  // ============================================================
  // 容器定義方式
  // ============================================================
  // 有三種方式定義容器：
  //   1. "image": 直接指定映像檔（最簡單）
  //   2. "build": 用 Dockerfile 建構（中等複雜）
  //   3. "dockerComposeFile": 用 Docker Compose（最彈性，適合多容器）
  //
  // 我們用第 3 種，因為我們有 PostgreSQL、MongoDB、Redis 三個資料庫

  // 指定 Docker Compose 檔案的路徑（相對於 .devcontainer/ 目錄）
  "dockerComposeFile": "docker-compose.yml",

  // 指定「你要在哪個容器裡面開發」
  // Docker Compose 可能有多個容器，但你只能在一個容器裡寫程式
  // "devcontainer" 對應 docker-compose.yml 中的 service 名稱
  "service": "devcontainer",

  // 容器內的工作目錄
  // VS Code 會在這個目錄開啟，就像你在本機用 VS Code 開資料夾一樣
  "workspaceFolder": "/workspace",

  // ============================================================
  // Features：自動安裝開發工具
  // ============================================================
  // Features 是預先封裝好的工具安裝腳本
  // 不需要自己寫 Dockerfile 安裝這些工具！
  "features": {
    // 安裝 Java 21 和 Maven
    // 這一行等同於：手動下載 JDK、設定 JAVA_HOME、設定 PATH...
    "ghcr.io/devcontainers/features/java:1": {
      "version": "21",           // Java 版本
      "installMaven": "true",    // 同時安裝 Maven
      "installGradle": "false"   // 不安裝 Gradle（我們專案用 Maven）
    },

    // 安裝 Docker-in-Docker
    // 讓你在開發容器內也能使用 docker 和 docker compose 命令
    // 用途：在容器內建構映像檔、執行其他容器
    "ghcr.io/devcontainers/features/docker-in-docker:2": {
      "version": "latest"
    },

    // 安裝 Git
    // 讓你在容器內使用 git commit、git push 等命令
    "ghcr.io/devcontainers/features/git:1": {
      "version": "latest"
    }
  },

  // ============================================================
  // VS Code 自訂設定
  // ============================================================
  "customizations": {
    "vscode": {
      // VS Code 設定（等同於你手動在 Settings 裡調整的項目）
      "settings": {
        // 告訴 Java 語言伺服器 JDK 的安裝位置
        "java.jdt.ls.java.home": "/usr/local/sdkman/candidates/java/current",

        // 存檔時自動格式化程式碼
        "editor.formatOnSave": true,

        // Tab 寬度設為 4 個空格（Java 慣例）
        "editor.tabSize": 4,

        // 終端機預設使用 bash
        "terminal.integrated.defaultProfile.linux": "bash"
      },

      // 自動安裝的 VS Code 擴充套件
      // 這些擴充套件會被安裝到「容器內的 VS Code Server」
      // 不會影響你本機的 VS Code 擴充套件
      "extensions": [
        // Java 開發套件（語法高亮、自動完成、重構）
        "vscjava.vscode-java-pack",

        // Spring Boot 支援（啟動、設定提示）
        "vmware.vscode-spring-boot",

        // Spring Initializr（快速建立 Spring 專案）
        "vscjava.vscode-spring-initializr",

        // Spring Boot Dashboard（視覺化管理 Spring Boot 應用）
        "vscjava.vscode-spring-boot-dashboard",

        // Docker 支援（管理容器、映像檔）
        "ms-azuretools.vscode-docker",

        // REST Client（在 VS Code 中直接發送 HTTP 請求）
        "humao.rest-client",

        // 拼字檢查（避免變數命名拼錯）
        "streetsidesoftware.code-spell-checker"
      ]
    }
  },

  // ============================================================
  // 端口轉發
  // ============================================================
  // 自動將容器內的端口轉發到本機
  // 效果：你在瀏覽器輸入 localhost:8080 就能存取容器內的應用
  "forwardPorts": [
    8080,   // Spring Boot 應用
    5432,   // PostgreSQL（可用 DBeaver 等工具連線）
    27017,  // MongoDB（可用 MongoDB Compass 連線）
    6379    // Redis（可用 RedisInsight 連線）
  ],

  // ============================================================
  // 生命週期腳本
  // ============================================================

  // 容器首次建立時執行（只在 build 或 rebuild 時執行一次）
  // 用途：下載所有 Maven 依賴，這樣後續編譯會快很多
  "postCreateCommand": "chmod +x mvnw && ./mvnw dependency:go-offline -B",
  // chmod +x mvnw: 確保 Maven Wrapper 有執行權限
  // ./mvnw dependency:go-offline -B: 下載所有依賴到本地快取
  // -B: 批次模式（不需要互動輸入）

  // 容器每次啟動時執行
  "postStartCommand": "echo '🚀 開發環境就緒！'",

  // ============================================================
  // 使用者設定
  // ============================================================

  // 在容器內使用非 root 使用者
  // 安全最佳實踐：避免用 root 權限開發
  // "vscode" 是 DevContainer 映像檔內建的普通使用者
  "remoteUser": "vscode"
}
```

---

## 9.6 DevContainer 的 docker-compose.yml

DevContainer 的 Docker Compose 和生產用的有幾個關鍵差異。以下是完整配置與詳細說明：

```yaml
# .devcontainer/docker-compose.yml
# ============================================================
# 開發環境專用的 Docker Compose
# 和生產用的 docker-compose.yml 有幾個重要差異：
#   1. 多了一個 devcontainer 服務（VS Code 連進去開發的容器）
#   2. 程式碼是「掛載」的，不是「打包」的
#   3. 多了 Maven 快取卷（加速建構）
#   4. 沒有 app 服務（你在 devcontainer 裡面手動啟動 Spring Boot）
# ============================================================

services:
  # ============================================================
  # 開發容器（VS Code 會連線到這個容器）
  # ============================================================
  devcontainer:
    # 使用 Microsoft 官方的 Java 開發容器映像檔
    # 已預裝常用開發工具（curl、wget、jq 等）
    image: mcr.microsoft.com/devcontainers/java:21

    volumes:
      # 🔑 關鍵差異！掛載專案目錄到容器內
      # ".." 是指 .devcontainer/ 的上一層（也就是專案根目錄）
      # "/workspace" 是容器內的工作目錄（對應 devcontainer.json 的 workspaceFolder）
      # ":cached" 是 macOS 上的效能優化（Windows/Linux 可省略，但加了也沒關係）
      - ..:/workspace:cached

      # Maven 快取卷：避免每次重建容器都重新下載所有依賴
      # 沒有這個卷的話，每次 rebuild container 都要重新下載幾百 MB 的 JAR 檔案
      - maven-cache:/home/vscode/.m2

    # 保持容器運行（不執行任何應用）
    # DevContainer 需要一個長駐程序來保持容器活著
    # sleep infinity 就是「永遠不結束」的意思
    command: sleep infinity

    # 加入開發網路，讓容器能存取資料庫
    networks:
      - dev-network

    # Spring Boot 連線資料庫所需的環境變數
    # 當你在容器內執行 ./mvnw spring-boot:run 時，
    # Spring Boot 會自動讀取這些環境變數
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/springboot_db
      SPRING_DATASOURCE_USERNAME: admin
      SPRING_DATASOURCE_PASSWORD: secret123
      SPRING_DATA_MONGODB_URI: mongodb://admin:secret123@mongodb:27017/springboot_db?authSource=admin
      SPRING_DATA_REDIS_HOST: redis
      SPRING_DATA_REDIS_PASSWORD: secret123

  # ============================================================
  # PostgreSQL（與生產版本相同）
  # ============================================================
  postgres:
    image: postgres:16
    environment:
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: secret123
      POSTGRES_DB: springboot_db
    ports:
      - "5432:5432"     # 開放端口讓你從本機用 DBeaver 連線
    volumes:
      - postgres-data:/var/lib/postgresql/data
    networks:
      - dev-network
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d springboot_db"]
      interval: 10s
      timeout: 5s
      retries: 5

  # ============================================================
  # MongoDB（與生產版本相同）
  # ============================================================
  mongodb:
    image: mongo:7
    environment:
      MONGO_INITDB_ROOT_USERNAME: admin
      MONGO_INITDB_ROOT_PASSWORD: secret123
      MONGO_INITDB_DATABASE: springboot_db
    ports:
      - "27017:27017"   # 開放端口讓你從本機用 MongoDB Compass 連線
    volumes:
      - mongodb-data:/data/db
    networks:
      - dev-network
    healthcheck:
      test: ["CMD", "mongosh", "--eval", "db.adminCommand('ping')"]
      interval: 10s
      timeout: 5s
      retries: 5

  # ============================================================
  # Redis（與生產版本相同）
  # ============================================================
  redis:
    image: redis:7-alpine
    command: redis-server --requirepass secret123 --appendonly yes
    ports:
      - "6379:6379"     # 開放端口讓你從本機用 RedisInsight 連線
    volumes:
      - redis-data:/data
    networks:
      - dev-network

# ============================================================
# 資料卷
# ============================================================
volumes:
  postgres-data:        # PostgreSQL 資料持久化
  mongodb-data:         # MongoDB 資料持久化
  redis-data:           # Redis 資料持久化
  maven-cache:          # ⭐ 開發專用！Maven 依賴快取
                        # 生產版本不需要這個卷

# ============================================================
# 網路
# ============================================================
networks:
  dev-network:
    driver: bridge
```

### 和生產版 Docker Compose 的主要差異

| 差異項目 | 生產版（根目錄） | DevContainer 版（.devcontainer/） |
|---------|----------------|----------------------------------|
| app 服務 | ✅ 有（從 Dockerfile 建構） | ❌ 沒有（你手動在容器內啟動） |
| devcontainer 服務 | ❌ 沒有 | ✅ 有（VS Code 連線的目標） |
| 程式碼 | COPY 進映像檔 | Volume 掛載 |
| Maven 快取 | 不需要 | 有 maven-cache 卷 |
| command | 執行 JAR 檔案 | `sleep infinity`（保持容器運行） |

---

## 9.7 使用 DevContainer（完整步驟指南）

### 步驟 1：用 VS Code 開啟專案

```bash
# 在命令列開啟專案
code spring-boot-demo
```

或者：在 VS Code 中按 `Ctrl+K Ctrl+O`，選擇 `spring-boot-demo` 資料夾。

### 步驟 2：VS Code 偵測到 DevContainer 配置

VS Code 開啟後，會在右下角顯示提示：

```
┌──────────────────────────────────────────────────────────┐
│                                                          │
│  📁 spring-boot-demo                                     │
│                                                          │
│                                                          │
│                   ┌─────────────────────────────────┐    │
│                   │ Folder contains a Dev Container  │    │
│                   │ configuration file.              │    │
│                   │                                  │    │
│                   │ [Reopen in Container]  [Cancel]   │    │
│                   └─────────────────────────────────┘    │
│                                                          │
│ ><                                                       │
└──────────────────────────────────────────────────────────┘
```

點擊 **「Reopen in Container」**。

> **如果沒看到提示**，可以手動觸發：
> 1. 按 `Ctrl+Shift+P` 開啟命令面板
> 2. 輸入 `Dev Containers: Reopen in Container`
> 3. 按 Enter

### 步驟 3：首次啟動（需要等待 5-15 分鐘）

首次啟動時，VS Code 會顯示進度視窗。你可以點擊 "show log" 查看詳細過程：

```
Starting Dev Container (show log)...
```

點擊 "show log" 後，你會看到以下過程：

```
[2024-01-15T10:00:01] Starting Docker Compose...

================ 階段 1：拉取映像檔 ================
[2024-01-15T10:00:02] Pulling devcontainer (mcr.microsoft.com/devcontainers/java:21)...
21: Pulling from devcontainers/java
Digest: sha256:abc123...
Status: Downloaded newer image for mcr.microsoft.com/devcontainers/java:21

[2024-01-15T10:00:30] Pulling postgres (postgres:16)...
Status: Downloaded newer image for postgres:16

[2024-01-15T10:00:45] Pulling mongodb (mongo:7)...
Status: Downloaded newer image for mongo:7

[2024-01-15T10:00:55] Pulling redis (redis:7-alpine)...
Status: Downloaded newer image for redis:7-alpine

================ 階段 2：啟動服務容器 ================
[2024-01-15T10:01:00] Creating network "devcontainer_dev-network"
[2024-01-15T10:01:01] Creating volume "devcontainer_postgres-data"
[2024-01-15T10:01:01] Creating volume "devcontainer_mongodb-data"
[2024-01-15T10:01:01] Creating volume "devcontainer_redis-data"
[2024-01-15T10:01:01] Creating volume "devcontainer_maven-cache"
[2024-01-15T10:01:02] Starting postgres ... done
[2024-01-15T10:01:02] Starting mongodb ... done
[2024-01-15T10:01:02] Starting redis ... done
[2024-01-15T10:01:03] Starting devcontainer ... done

================ 階段 3：安裝 Features ================
[2024-01-15T10:01:10] Installing Feature: Java (version 21)...
[2024-01-15T10:01:30] Installing Feature: Docker-in-Docker...
[2024-01-15T10:01:45] Installing Feature: Git...

================ 階段 4：安裝 VS Code Extensions ================
[2024-01-15T10:02:00] Installing extension: vscjava.vscode-java-pack
[2024-01-15T10:02:10] Installing extension: vmware.vscode-spring-boot
[2024-01-15T10:02:15] Installing extension: ms-azuretools.vscode-docker
... (其他擴充套件)

================ 階段 5：執行 postCreateCommand ================
[2024-01-15T10:02:30] Running: chmod +x mvnw && ./mvnw dependency:go-offline -B
[INFO] Scanning for projects...
[INFO] Downloading from central: https://repo.maven.apache.org/...
... (下載所有 Maven 依賴，可能需要幾分鐘)
[INFO] BUILD SUCCESS

================ 階段 6：轉發端口 ================
[2024-01-15T10:05:00] Forwarding port 8080 -> localhost:8080
[2024-01-15T10:05:00] Forwarding port 5432 -> localhost:5432
[2024-01-15T10:05:00] Forwarding port 27017 -> localhost:27017
[2024-01-15T10:05:00] Forwarding port 6379 -> localhost:6379

================ 階段 7：執行 postStartCommand ================
[2024-01-15T10:05:01] Running: echo '🚀 開發環境就緒！'
🚀 開發環境就緒！

✅ Dev Container 啟動完成！
```

> **⏳ 提示**：首次啟動需要下載映像檔和依賴，可能需要 5-15 分鐘（取決於網速）。
> 第二次以後啟動通常只需要 10-30 秒，因為映像檔和依賴都已快取。

### 步驟 4：確認你已經在容器內

啟動完成後，VS Code 的介面會有以下變化：

```
┌──────────────────────────────────────────────────────────┐
│  VS Code                                                 │
│                                                          │
│  📁 EXPLORER                 │  編輯區                    │
│  ├── .devcontainer/          │                           │
│  ├── src/                    │                           │
│  ├── pom.xml                 │                           │
│  └── ...                     │                           │
│                              │                           │
│                              │                           │
│  ─────────────────────────────────────────────────────── │
│  TERMINAL                                                │
│                                                          │
│  vscode@abc123:/workspace$   ← 注意！你在容器內！          │
│  vscode@abc123:/workspace$ _                              │
│                                                          │
├──────────────────────────────────────────────────────────┤
│ >< Dev Container: Spring Boot Dev Environment   ← 左下角  │
└──────────────────────────────────────────────────────────┘
```

**三個確認你在容器內的跡象**：

1. **左下角**顯示 `Dev Container: Spring Boot Dev Environment`（而不是空的 `><`）
2. **終端機提示符**顯示 `vscode@abc123:/workspace$`（不是你的 Windows 使用者名稱）
3. **檔案路徑**是 `/workspace`（Linux 路徑，不是 Windows 路徑）

### 步驟 5：驗證開發環境

在容器內的終端機執行以下命令：

```bash
# 確認 Java 版本
java -version
```

預期輸出：
```
openjdk version "21.0.1" 2023-10-17 LTS
OpenJDK Runtime Environment (build 21.0.1+12-LTS)
OpenJDK 64-Bit Server VM (build 21.0.1+12-LTS, mixed mode, sharing)
```

```bash
# 確認 Maven
./mvnw --version
```

預期輸出：
```
Apache Maven 3.9.6 (bc0240f3c744dd6b6ec2920b3cd08dcc295161ae)
Maven home: /home/vscode/.m2/wrapper/dists/apache-maven-3.9.6/...
Java version: 21.0.1, vendor: Eclipse Adoptium
OS name: "linux", version: "5.15.0", arch: "amd64", family: "unix"
```

```bash
# 確認 Git
git --version
```

預期輸出：
```
git version 2.43.0
```

```bash
# 確認 Docker（Docker-in-Docker）
docker --version
```

預期輸出：
```
Docker version 24.0.7, build afdd53b
```

```bash
# 確認能連到 PostgreSQL
pg_isready -h postgres -U admin
```

預期輸出：
```
postgres:5432 - accepting connections
```

---

## 9.8 在 DevContainer 中工作

### 啟動 Spring Boot

```bash
# 在容器內的終端機中
./mvnw spring-boot:run
```

預期輸出：
```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/
 :: Spring Boot ::                (v3.2.1)

2024-01-15 10:10:01 INFO  --- [main] c.e.demo.DemoApplication: Starting DemoApplication
2024-01-15 10:10:05 INFO  --- [main] o.s.b.w.embedded.tomcat.TomcatWebServer: Tomcat started on port 8080
2024-01-15 10:10:06 INFO  --- [main] c.e.demo.DemoApplication: Started DemoApplication in 5.234 seconds
```

```bash
# 開啟另一個終端機（Ctrl+Shift+`），測試 API
curl http://localhost:8080/actuator/health
```

預期輸出：
```json
{
  "status": "UP",
  "components": {
    "db": { "status": "UP" },
    "mongo": { "status": "UP" },
    "redis": { "status": "UP" }
  }
}
```

### 除錯（設定中斷點）

1. **設定除錯配置**：

在 `.vscode/launch.json` 中（DevContainer 會自動建立或你可以手動建立）：

```jsonc
// .vscode/launch.json
{
  "version": "0.2.0",
  "configurations": [
    {
      "type": "java",
      "name": "Spring Boot - Debug",
      "request": "launch",
      "mainClass": "com.example.demo.DemoApplication",
      "projectName": "demo",
      "args": "",
      "envFile": "${workspaceFolder}/.env"
    }
  ]
}
```

2. **設定中斷點**：
   - 在程式碼編輯器中，點擊行號左邊的空白處
   - 會出現一個 🔴 紅色圓點，表示中斷點已設定

3. **啟動除錯模式**：
   - 按 `F5` 啟動除錯
   - 或從選單：Run → Start Debugging

4. **除錯操作**：

```
┌──────────────────────────────────────────────────────────┐
│  VS Code 除錯工具列                                       │
│                                                          │
│  ▶ Continue (F5)     → 繼續執行到下一個中斷點               │
│  ⏭ Step Over (F10)   → 執行當前行，跳到下一行              │
│  ⏬ Step Into (F11)   → 進入函式內部                       │
│  ⏫ Step Out (⇧F11)  → 跳出當前函式                       │
│  🔄 Restart (⇧⌘F5)  → 重新啟動除錯                       │
│  ⏹ Stop (⇧F5)       → 停止除錯                           │
│                                                          │
│  左側面板：                                                │
│  ├── VARIABLES    → 查看當前所有變數的值                    │
│  ├── WATCH        → 監控特定變數或表達式                    │
│  ├── CALL STACK   → 查看函式呼叫堆疊                       │
│  └── BREAKPOINTS  → 管理所有中斷點                         │
└──────────────────────────────────────────────────────────┘
```

### 使用 Git

DevContainer 內建 Git 支援。你的本機 Git 認證資訊會被自動轉發到容器內：

```bash
# 查看狀態
git status
```

預期輸出：
```
On branch main
Your branch is up to date with 'origin/main'.

Changes not staged for commit:
  modified:   src/main/java/com/example/demo/UserController.java

no changes added to commit
```

```bash
# 提交變更
git add .
git commit -m "feat: add user endpoint"
git push
```

> **💡 Git 認證轉發**
>
> DevContainer 會自動將你本機的 SSH keys 和 Git credential helper 轉發到容器內。
> 你不需要在容器內重新設定 Git 帳號！

### 常用操作速查表

| 操作 | 方式 |
|------|------|
| 開啟命令面板 | `Ctrl+Shift+P` |
| 重建容器 | `Ctrl+Shift+P` → 輸入 `Rebuild Container` |
| 重建並清除快取 | `Ctrl+Shift+P` → 輸入 `Rebuild Without Cache` |
| 查看容器日誌 | `Ctrl+Shift+P` → 輸入 `Show Container Log` |
| 回到本機開發 | `Ctrl+Shift+P` → 輸入 `Reopen Folder Locally` |
| 新增終端機 | `` Ctrl+Shift+` `` |
| 開啟設定 | `Ctrl+,` |
| 查看端口轉發 | 點擊底部面板的 `PORTS` 分頁 |

---

## 9.9 DevContainer Features 詳解

### 什麼是 Features？

Features 就像「外掛模組」——你只需要宣告「我需要 Java」，DevContainer 就會自動幫你安裝和設定 Java，不需要寫任何安裝腳本。

### 比喻

想像你在組裝電腦：
- **不用 Features**：你需要自己去買 CPU、記憶體、硬碟，然後一一安裝、設定 BIOS…
- **用 Features**：你只要說「我要 i7 處理器、32GB 記憶體、1TB SSD」，有人會幫你組裝好

### 常用 Features 列表

```jsonc
"features": {
  // ====== 程式語言 ======

  // Java（安裝 JDK + 可選 Maven/Gradle）
  "ghcr.io/devcontainers/features/java:1": {
    "version": "21",
    "installMaven": "true"
  },

  // Node.js（前端開發或工具需要時安裝）
  "ghcr.io/devcontainers/features/node:1": {
    "version": "20"
  },

  // Python
  "ghcr.io/devcontainers/features/python:1": {
    "version": "3.12"
  },

  // Go
  "ghcr.io/devcontainers/features/go:1": {
    "version": "1.21"
  },

  // ====== 開發工具 ======

  // Docker-in-Docker（在容器內使用 Docker）
  "ghcr.io/devcontainers/features/docker-in-docker:2": {},

  // Git
  "ghcr.io/devcontainers/features/git:1": {},

  // GitHub CLI（gh 命令）
  "ghcr.io/devcontainers/features/github-cli:1": {},

  // Azure CLI
  "ghcr.io/devcontainers/features/azure-cli:1": {},

  // AWS CLI
  "ghcr.io/devcontainers/features/aws-cli:1": {},

  // kubectl（Kubernetes 管理）
  "ghcr.io/devcontainers/features/kubectl-helm-minikube:1": {}
}
```

> **💡 瀏覽所有可用的 Features**：https://containers.dev/features
>
> 目前有 200+ 個 Features 可用，涵蓋各種程式語言和工具。
> 社群也可以建立自己的 Features 並分享。

### 如何新增 Feature

1. 開啟 `.devcontainer/devcontainer.json`
2. 在 `"features"` 區塊中新增你需要的 Feature
3. 按 `Ctrl+Shift+P` → `Dev Containers: Rebuild Container`
4. 等待容器重建完成

---

## 9.10 生命週期腳本（Lifecycle Scripts）

DevContainer 提供四種生命週期腳本，在不同時機執行：

### 執行時機圖

```
容器映像檔建構
       │
       ▼
┌──────────────────┐
│ onCreateCommand   │ ← 容器首次建立時（映像檔建構完成後）
│                  │   只在 build/rebuild 時執行
│  用途：初始化環境  │   例如：建立必要目錄、設定權限
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│postCreateCommand  │ ← 容器建立完成後
│                  │   只在 build/rebuild 時執行
│  用途：安裝依賴   │   例如：下載 Maven 依賴、npm install
└────────┬─────────┘
         │
    （容器建好了，之後每次啟動都會跳到這裡）
         │
         ▼
┌──────────────────┐
│ postStartCommand  │ ← 容器每次啟動時執行
│                  │   包括首次建立和之後每次重啟
│  用途：啟動設定   │   例如：設定 git config、啟動背景服務
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│postAttachCommand  │ ← VS Code 連接到容器後執行
│                  │   每次 VS Code 連上容器時執行
│  用途：歡迎訊息   │   例如：顯示使用說明、檢查狀態
└──────────────────┘
```

### 詳細範例

```jsonc
{
  // ============================================================
  // onCreateCommand - 容器首次建立時執行
  // ============================================================
  // 時機：docker build 完成後，還在設定容器時
  // 特性：只執行一次（rebuild 時會再次執行）
  // 用途：需要較長時間的一次性設定
  "onCreateCommand": {
    // 可以用物件格式同時執行多個命令
    "setup-dirs": "mkdir -p /workspace/logs /workspace/temp",
    "setup-git": "git config --global core.autocrlf input"
  },

  // ============================================================
  // postCreateCommand - 容器建立完成後執行
  // ============================================================
  // 時機：容器和 Features 都安裝完成後
  // 特性：只執行一次（rebuild 時會再次執行）
  // 用途：安裝專案依賴
  "postCreateCommand": "chmod +x mvnw && ./mvnw dependency:go-offline -B",
  // 為什麼用 dependency:go-offline？
  // 它會下載所有依賴（包括 plugin），之後編譯時不需要網路
  // -B 是 batch 模式，不需要互動輸入

  // ============================================================
  // postStartCommand - 容器每次啟動時執行
  // ============================================================
  // 時機：容器啟動完成後（每次，包括重啟）
  // 特性：每次容器啟動都會執行
  // 用途：設定環境、啟動背景服務
  "postStartCommand": "echo '🚀 開發環境就緒！Java $(java -version 2>&1 | head -1)' && git config --global core.autocrlf input",

  // ============================================================
  // postAttachCommand - VS Code 連接後執行
  // ============================================================
  // 時機：VS Code 的介面連接到容器後
  // 特性：每次連接都會執行（包括重新連接）
  // 用途：顯示歡迎訊息、啟動需要終端機的服務
  "postAttachCommand": "echo '👋 歡迎使用 Spring Boot 開發環境！輸入 ./mvnw spring-boot:run 啟動應用'"
}
```

### 什麼時候用哪個腳本？

| 腳本 | 執行頻率 | 適合做什麼 | 不適合做什麼 |
|------|---------|-----------|------------|
| `onCreateCommand` | 只在建立/重建時 | 建立目錄、設定權限 | 下載依賴（太早，Features 可能還沒裝） |
| `postCreateCommand` | 只在建立/重建時 | 安裝依賴（npm install、mvn install） | 每次都要跑的設定 |
| `postStartCommand` | 每次啟動 | 設定 Git config、啟動背景程式 | 耗時操作（會拖慢每次啟動） |
| `postAttachCommand` | 每次 VS Code 連上 | 顯示歡迎訊息、提示說明 | 重要的初始化（可能被跳過） |

---

## 9.11 團隊協作：零配置上手

### DevContainer 如何解決「在我的電腦可以跑」的問題

```
傳統開發流程（新成員加入）：                 DevContainer 流程：
                                          
1. 安裝 Java 21                           1. 安裝 VS Code + Docker
2. 設定 JAVA_HOME                         2. Clone 專案
3. 安裝 Maven                             3. 點擊 "Reopen in Container"
4. 安裝 PostgreSQL                        4. ☕ 喝杯咖啡
5. 設定資料庫帳號密碼                       5. ✅ 開始開發！
6. 安裝 MongoDB                           
7. 安裝 Redis                             總時間：15 分鐘
8. 設定各種連線字串                         （大部分是等下載）
9. 安裝 VS Code 擴充套件                   
10. 設定 VS Code                          
11. 遇到版本衝突問題...                    
12. 上 Stack Overflow 查解法...            
13. ??? 
                                          
總時間：半天到一天                          
```

### 如何實現團隊共享

**關鍵**：將 `.devcontainer/` 目錄提交到 Git 儲存庫

```bash
# 確認 .devcontainer 被 Git 追蹤（不在 .gitignore 中）
git status
```

```
On branch main
Untracked files:
  .devcontainer/devcontainer.json
  .devcontainer/docker-compose.yml
```

```bash
# 提交 DevContainer 配置
git add .devcontainer/
git commit -m "chore: add DevContainer configuration for team dev environment"
git push
```

### 新成員上手流程

新成員只需要：

```bash
# 步驟 1：Clone 專案
git clone https://github.com/your-org/spring-boot-demo.git

# 步驟 2：用 VS Code 開啟
code spring-boot-demo
```

步驟 3：VS Code 自動偵測到 `.devcontainer/`，提示 "Reopen in Container" → 點擊

步驟 4：等待 5-15 分鐘（首次），環境自動建立完成 ✅

```
新成員的感受：
「我剛 clone 了專案，VS Code 問我要不要在容器裡開啟，
我點了確認，去泡了杯咖啡回來，一切就都裝好了。
Java、Maven、資料庫都有了，直接就能跑！太神奇了！」
```

### 環境一致性保證

```
團隊成員 A 的環境               團隊成員 B 的環境
┌────────────────────┐         ┌────────────────────┐
│ Java 21.0.1         │    =    │ Java 21.0.1         │
│ Maven 3.9.6         │    =    │ Maven 3.9.6         │
│ PostgreSQL 16        │    =    │ PostgreSQL 16        │
│ MongoDB 7            │    =    │ MongoDB 7            │
│ Redis 7              │    =    │ Redis 7              │
│ VS Code Extensions   │    =    │ VS Code Extensions   │
│ VS Code Settings     │    =    │ VS Code Settings     │
└────────────────────┘         └────────────────────┘

         因為它們都來自同一份 .devcontainer/ 配置！
```

---

## 9.12 疑難排解

### 問題 1：DevContainer 建立失敗

**症狀**：VS Code 顯示 "Dev Container failed to start"

**解決步驟**：

```bash
# 步驟 1：查看詳細日誌
# Ctrl+Shift+P → "Dev Containers: Show Container Log"

# 步驟 2：確認 Docker 正在運行
docker ps
```

如果看到 `Cannot connect to the Docker daemon`：
- 啟動 Docker Desktop
- 等待 Docker Desktop 完全啟動後重試

```bash
# 步驟 3：清理並重試
# Ctrl+Shift+P → "Dev Containers: Rebuild Without Cache"
```

### 問題 2：端口衝突

**症狀**：
```
Error: Bind for 0.0.0.0:5432 failed: port is already allocated
```

**解決**：
```bash
# 查看誰在用 5432 端口
docker ps | findstr 5432

# 如果是之前的容器，先停止它
docker stop <容器ID>
```

或者修改 `.devcontainer/docker-compose.yml` 中的端口映射：
```yaml
ports:
  - "5433:5432"    # 改用 5433
```

### 問題 3：容器內找不到 Java

**症狀**：
```bash
java -version
# bash: java: command not found
```

**原因**：Features 安裝失敗

**解決**：
```bash
# 重建容器（清除快取）
# Ctrl+Shift+P → "Dev Containers: Rebuild Without Cache and Reopen in Container"
```

### 問題 4：Maven 依賴下載很慢

**症狀**：`postCreateCommand` 執行很久

**解決**：確認有 `maven-cache` 卷

```yaml
# .devcontainer/docker-compose.yml
volumes:
  - maven-cache:/home/vscode/.m2   # ← 確認這行存在
```

> 有了快取卷，第一次需要下載（慢），之後重建容器時依賴已在快取中（快）。

### 問題 5：Git push 需要密碼

**症狀**：
```bash
git push
# Username for 'https://github.com':
```

**解決**：確認本機已設定 Git credential helper

```bash
# 在本機（不是容器內）執行
git config --global credential.helper manager-core   # Windows
git config --global credential.helper osxkeychain     # macOS
```

DevContainer 會自動將本機的認證資訊轉發到容器內。

### 問題 6：容器重建後資料遺失

**症狀**：資料庫中的測試資料消失了

**原因**：可能使用了 "Rebuild Without Cache"，它會刪除所有卷

**預防**：
- 使用 "Rebuild Container"（不加 Without Cache）通常會保留卷
- 重要的初始資料放在 init-scripts 中，每次自動重建
- 如果需要保留資料，在重建前用 `docker volume ls` 確認卷是否會被影響

---

## 9.13 實作練習

### 練習 1：啟動 DevContainer（基礎）

1. 確認已安裝 VS Code + Docker Desktop + Dev Containers 擴充套件
2. 用 VS Code 開啟 `spring-boot-demo` 資料夾
3. 點擊 "Reopen in Container"
4. 等待容器建立完成
5. 在容器內執行以下命令，確認環境正確：
   ```bash
   java -version          # 應顯示 Java 21
   ./mvnw --version       # 應顯示 Maven 3.9.x
   git --version          # 應顯示 Git 2.x
   docker --version       # 應顯示 Docker（Docker-in-Docker）
   ```

### 練習 2：完整開發流程（中級）

1. 在 DevContainer 中啟動 Spring Boot：`./mvnw spring-boot:run`
2. 用 `curl` 測試 API：`curl http://localhost:8080/actuator/health`
3. 修改一個 Java 檔案（例如加一行日誌），觀察是否需要手動重啟
4. 設定一個中斷點，用 F5 啟動除錯，發送請求觸發中斷點
5. 在 VARIABLES 面板查看變數值

### 練習 3：資料庫操作（中級）

1. 在 DevContainer 終端機中連線到 PostgreSQL：
   ```bash
   psql -h postgres -U admin -d springboot_db
   ```
2. 執行一些 SQL 查詢
3. 用 VS Code 的 PORTS 面板，確認 5432 端口已轉發
4. 嘗試從本機用 DBeaver 或 pgAdmin 連線到 `localhost:5432`

### 練習 4：團隊協作模擬（進階）

1. 將專案推送到 GitHub
2. 在另一個目錄重新 clone 專案
3. 用 VS Code 開啟，點擊 "Reopen in Container"
4. 確認環境完全一致（Java 版本、Maven 版本、擴充套件都相同）

### 練習 5：自訂 DevContainer（進階）

1. 在 `devcontainer.json` 中新增一個 Feature（例如 Node.js）
2. 新增一個 VS Code 擴充套件
3. 修改 `postStartCommand` 為自訂的歡迎訊息
4. 重建容器，驗證所有修改生效

---

[← 上一章：多容器應用整合](08-multi-container.md)

---

## 🎉 恭喜完成 Docker 完整教程！

你已經從零開始，走過了 Docker 的完整學習旅程：

| 章節 | 主題 | 你學到了什麼 |
|------|------|------------|
| 第 1 章 | ✅ Docker 基本概念與安裝 | 什麼是容器、Docker 的核心組件 |
| 第 2 章 | ✅ 映像檔與容器操作 | pull、run、stop、rm 等基本命令 |
| 第 3 章 | ✅ Dockerfile 撰寫與最佳化 | 多階段建構、層快取、最佳實踐 |
| 第 4 章 | ✅ Docker Compose 多容器管理 | docker-compose.yml、services、networks、volumes |
| 第 5 章 | ✅ SQL 資料庫容器化 | PostgreSQL 容器化、資料持久化 |
| 第 6 章 | ✅ NoSQL 資料庫容器化 | MongoDB、Redis 容器化與配置 |
| 第 7 章 | ✅ Spring Boot 容器化 | Dockerfile 撰寫、環境變數注入 |
| 第 8 章 | ✅ 多容器應用整合 | 完整架構、依賴管理、生產配置 |
| 第 9 章 | ✅ DevContainer 開發環境 | 容器化開發環境、團隊協作 |

### 你現在的技能樹

```
Docker 技能樹
│
├── 🟢 基礎（你已掌握）
│   ├── 理解容器 vs 虛擬機
│   ├── 映像檔和容器操作
│   └── Dockerfile 撰寫
│
├── 🟢 進階（你已掌握）
│   ├── Docker Compose 多容器管理
│   ├── 資料持久化（Volumes）
│   ├── 網路管理（Networks）
│   └── 健康檢查（Healthcheck）
│
├── 🟢 實戰（你已掌握）
│   ├── 資料庫容器化
│   ├── Spring Boot 容器化
│   ├── 多容器架構設計
│   └── DevContainer 開發環境
│
└── 🔵 未來可探索的方向
    ├── Docker Swarm / Kubernetes 容器編排
    ├── CI/CD 與 Docker（GitHub Actions）
    ├── Docker 安全最佳實踐
    ├── 容器監控（Prometheus + Grafana）
    ├── 服務網格（Service Mesh）
    └── 雲端容器服務（AWS ECS、Azure ACI、GCP Cloud Run）
```

### 接下來的建議

1. **實際動手做**：把你的工作專案容器化，沒有比實作更好的學習方式
2. **學習 Kubernetes**：當你需要管理多台機器上的容器時
3. **了解 CI/CD**：用 GitHub Actions + Docker 自動化建構和部署
4. **加入社群**：Docker 社群、Kubernetes 社群有大量學習資源

> **「工具會過時，但概念不會。你在這個教程中學到的容器化思維——隔離、可重複、自動化——將會伴隨你的整個職業生涯。」** 🚀
