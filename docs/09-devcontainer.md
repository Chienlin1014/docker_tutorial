# 第九章：DevContainer 開發環境

## 什麼是 DevContainer？

DevContainer（Development Container）是一種將**完整開發環境容器化**的方案。
透過 VS Code 的 Dev Containers 擴充套件，你可以：

- 在容器中進行開發，確保團隊環境一致
- 一鍵建立包含所有工具和依賴的開發環境
- 新成員加入時零配置即可開始開發
- 不污染本機環境

### DevContainer vs Docker Compose

| | Docker Compose | DevContainer |
|---|---|---|
| 目的 | 執行應用 | 開發應用 |
| 包含 | 應用 + 依賴服務 | IDE + 工具 + 依賴服務 |
| 使用者 | 部署/測試 | 開發者 |
| 程式碼 | 打包進映像檔 | 掛載到容器中 |

## 前置需求

1. **VS Code** 安裝完成
2. **Docker Desktop** 執行中
3. **Dev Containers 擴充套件** 安裝完成
   ```
   擴充套件 ID: ms-vscode-remote.remote-containers
   ```

## DevContainer 配置結構

```
spring-boot-demo/
└── .devcontainer/
    ├── devcontainer.json       # DevContainer 主配置檔
    └── docker-compose.yml      # 開發環境的 Docker Compose
```

## devcontainer.json 詳解

```jsonc
{
  "name": "Spring Boot Dev Environment",

  // 使用 Docker Compose 配置
  "dockerComposeFile": "docker-compose.yml",
  "service": "devcontainer",
  "workspaceFolder": "/workspace",

  // 容器內的功能（Features）
  "features": {
    "ghcr.io/devcontainers/features/java:1": {
      "version": "21",
      "installMaven": "true",
      "installGradle": "false"
    },
    "ghcr.io/devcontainers/features/docker-in-docker:2": {
      "version": "latest"
    },
    "ghcr.io/devcontainers/features/git:1": {
      "version": "latest"
    }
  },

  // VS Code 自訂設定
  "customizations": {
    "vscode": {
      "settings": {
        "java.jdt.ls.java.home": "/usr/local/sdkman/candidates/java/current",
        "editor.formatOnSave": true,
        "editor.tabSize": 4,
        "terminal.integrated.defaultProfile.linux": "bash"
      },
      "extensions": [
        "vscjava.vscode-java-pack",
        "vmware.vscode-spring-boot",
        "vscjava.vscode-spring-initializr",
        "vscjava.vscode-spring-boot-dashboard",
        "ms-azuretools.vscode-docker",
        "humao.rest-client",
        "streetsidesoftware.code-spell-checker"
      ]
    }
  },

  // 端口轉發
  "forwardPorts": [8080, 5432, 27017, 6379],

  // 容器建立後執行的命令
  "postCreateCommand": "chmod +x mvnw && ./mvnw dependency:go-offline -B",

  // 容器啟動後執行的命令
  "postStartCommand": "echo '🚀 開發環境就緒！'",

  // 非 root 使用者
  "remoteUser": "vscode"
}
```

## 開發環境的 docker-compose.yml

```yaml
services:
  # 主要開發容器
  devcontainer:
    image: mcr.microsoft.com/devcontainers/java:21
    volumes:
      - ..:/workspace:cached
      - maven-cache:/home/vscode/.m2
    command: sleep infinity
    networks:
      - dev-network
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/springboot_db
      SPRING_DATASOURCE_USERNAME: admin
      SPRING_DATASOURCE_PASSWORD: secret123
      SPRING_DATA_MONGODB_URI: mongodb://admin:secret123@mongodb:27017/springboot_db?authSource=admin
      SPRING_DATA_REDIS_HOST: redis
      SPRING_DATA_REDIS_PASSWORD: secret123

  # PostgreSQL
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
    networks:
      - dev-network
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d springboot_db"]
      interval: 10s
      timeout: 5s
      retries: 5

  # MongoDB
  mongodb:
    image: mongo:7
    environment:
      MONGO_INITDB_ROOT_USERNAME: admin
      MONGO_INITDB_ROOT_PASSWORD: secret123
      MONGO_INITDB_DATABASE: springboot_db
    ports:
      - "27017:27017"
    volumes:
      - mongodb-data:/data/db
    networks:
      - dev-network
    healthcheck:
      test: ["CMD", "mongosh", "--eval", "db.adminCommand('ping')"]
      interval: 10s
      timeout: 5s
      retries: 5

  # Redis
  redis:
    image: redis:7-alpine
    command: redis-server --requirepass secret123 --appendonly yes
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    networks:
      - dev-network

volumes:
  postgres-data:
  mongodb-data:
  redis-data:
  maven-cache:

networks:
  dev-network:
    driver: bridge
```

## 使用 DevContainer

### 開啟專案

1. 在 VS Code 中開啟 `spring-boot-demo` 資料夾
2. VS Code 偵測到 `.devcontainer` 資料夾，會提示「Reopen in Container」
3. 點擊「Reopen in Container」或使用命令面板：
   - `Ctrl+Shift+P` → `Dev Containers: Reopen in Container`

### 首次啟動流程

```
1. 拉取/建構 Docker 映像檔
2. 啟動所有服務（PostgreSQL, MongoDB, Redis）
3. 建立開發容器
4. 安裝 VS Code Extensions
5. 執行 postCreateCommand（下載 Maven 依賴）
6. 轉發端口
7. ✅ 開發環境就緒！
```

### 在 DevContainer 中開發

開發容器啟動後，你會發現：
- Terminal 已經在容器內
- Java 21 + Maven 已安裝
- Git 可用
- 資料庫都已啟動
- VS Code Java 擴充套件已載入

```bash
# 在 DevContainer Terminal 中

# 確認 Java 版本
java -version
# openjdk version "21"

# 確認 Maven
./mvnw --version

# 啟動 Spring Boot
./mvnw spring-boot:run

# 測試資料庫連線
curl http://localhost:8080/actuator/health
```

### 常用操作

| 操作 | 方式 |
|------|------|
| 重建容器 | Ctrl+Shift+P → `Rebuild Container` |
| 重建並清除快取 | Ctrl+Shift+P → `Rebuild Without Cache` |
| 查看日誌 | Ctrl+Shift+P → `Show Container Log` |
| 回到本機 | Ctrl+Shift+P → `Reopen Folder Locally` |

## DevContainer Features

Features 是預先封裝好的工具安裝腳本：

```jsonc
"features": {
  // Java 21 + Maven
  "ghcr.io/devcontainers/features/java:1": {
    "version": "21",
    "installMaven": "true"
  },
  // Docker in Docker（在容器中使用 Docker）
  "ghcr.io/devcontainers/features/docker-in-docker:2": {},
  // Node.js（前端工具需要）
  "ghcr.io/devcontainers/features/node:1": {
    "version": "20"
  },
  // GitHub CLI
  "ghcr.io/devcontainers/features/github-cli:1": {}
}
```

瀏覽更多 Features: https://containers.dev/features

## 進階配置

### 生命週期腳本

```jsonc
{
  // 映像檔建構時執行（寫入映像檔層）
  "onCreateCommand": "echo 'Container created'",

  // 容器建立後執行（首次或重建時）
  "postCreateCommand": "./mvnw dependency:go-offline -B",

  // 容器每次啟動時執行
  "postStartCommand": "git config --global core.autocrlf input",

  // VS Code 連接到容器後執行
  "postAttachCommand": "echo '👋 Welcome to the dev container!'"
}
```

### 多使用者協作

`.devcontainer` 目錄提交到 Git，團隊成員 clone 後：
1. 用 VS Code 開啟專案
2. 點擊 "Reopen in Container"
3. 完成！環境完全一致

### Prebuilds（預先建構）

對於大型專案，可以使用 GitHub Codespaces Prebuilds 或類似服務，
預先建構好開發容器映像檔，讓啟動時間從數分鐘降到數秒。

## 除錯配置

在 DevContainer 中除錯 Spring Boot：

```jsonc
// .vscode/launch.json
{
  "version": "0.2.0",
  "configurations": [
    {
      "type": "java",
      "name": "Spring Boot - Demo",
      "request": "launch",
      "mainClass": "com.example.demo.DemoApplication",
      "projectName": "demo"
    }
  ]
}
```

按 F5 即可啟動除錯模式，支援中斷點、變數監控等。

## 實作練習

### 練習 1: 基本 DevContainer
1. 確認 `.devcontainer` 目錄配置正確
2. 使用 VS Code 開啟 `spring-boot-demo`
3. Reopen in Container
4. 在容器中執行 `java -version` 確認環境

### 練習 2: 完整開發流程
1. 在 DevContainer 中啟動 Spring Boot
2. 修改程式碼，觀察熱重載
3. 使用中斷點除錯
4. 連接資料庫確認資料

### 練習 3: 團隊協作
1. 將專案推送到 Git
2. 在另一台電腦 clone 並開啟
3. 確認環境完全一致

---

[← 上一章：多容器應用整合](08-multi-container.md)

---

## 🎉 恭喜完成！

你已經學習了從 Docker 基礎到 DevContainer 的完整知識：

1. ✅ Docker 基本概念與安裝
2. ✅ 映像檔與容器操作
3. ✅ Dockerfile 撰寫與最佳化
4. ✅ Docker Compose 多容器管理
5. ✅ SQL 資料庫容器化與持久化
6. ✅ NoSQL 資料庫容器化與持久化
7. ✅ Spring Boot 專案完整容器化
8. ✅ 多容器應用整合架構
9. ✅ DevContainer 開發環境配置

接下來的進階主題（可自行探索）：
- Docker Swarm / Kubernetes 容器編排
- CI/CD 與 Docker（GitHub Actions）
- Docker 安全最佳實踐
- 容器監控（Prometheus + Grafana）
