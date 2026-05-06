# Docker 完整教學 - 從入門到 DevContainer

## 📖 教學目標

本教學以 **Java 21 + Spring Boot** 專案為範例，從 Docker 基礎概念到 DevContainer 開發環境，
完整涵蓋容器化開發的核心知識。

## 📚 章節目錄

| 章節 | 主題 | 說明 |
|------|------|------|
| [第一章](docs/01-docker-introduction.md) | Docker 簡介與安裝 | Docker 是什麼？為什麼需要它？如何安裝？ |
| [第二章](docs/02-docker-image-container.md) | 映像檔與容器 | Image 與 Container 的關係與基本操作 |
| [第三章](docs/03-dockerfile.md) | Dockerfile 撰寫 | 如何撰寫 Dockerfile 建立自訂映像檔 |
| [第四章](docs/04-docker-compose.md) | Docker Compose | 多容器編排與管理 |
| [第五章](docs/05-sql-database.md) | SQL 資料庫 (PostgreSQL) | 容器化 PostgreSQL 與資料持久化 |
| [第六章](docs/06-nosql-database.md) | NoSQL 資料庫 (MongoDB & Redis) | 容器化 NoSQL 與資料持久化 |
| [第七章](docs/07-spring-boot-docker.md) | Spring Boot 與 Docker | Java 21 Spring Boot 專案容器化 |
| [第八章](docs/08-multi-container.md) | 多容器應用整合 | Spring Boot + PostgreSQL + MongoDB + Redis |
| [第九章](docs/09-devcontainer.md) | DevContainer 開發環境 | VS Code DevContainer 完整配置 |

## 🛠 技術堆疊

- **語言**: Java 21 (LTS)
- **框架**: Spring Boot 3.x
- **SQL 資料庫**: PostgreSQL 16
- **NoSQL 資料庫**: MongoDB 7 / Redis 7
- **容器化**: Docker & Docker Compose
- **IDE**: VS Code + DevContainer

## 📁 專案結構

```
docker_tutor/
├── README.md                  # 本檔案
├── docs/                      # 教學文件
│   ├── 01-docker-introduction.md
│   ├── 02-docker-image-container.md
│   ├── 03-dockerfile.md
│   ├── 04-docker-compose.md
│   ├── 05-sql-database.md
│   ├── 06-nosql-database.md
│   ├── 07-spring-boot-docker.md
│   ├── 08-multi-container.md
│   └── 09-devcontainer.md
├── spring-boot-demo/          # 完整 Spring Boot 範例專案
│   ├── Dockerfile
│   ├── docker-compose.yml
│   ├── .dockerignore
│   ├── pom.xml
│   ├── src/
│   └── .devcontainer/
├── examples/                  # 各章節獨立範例
│   ├── 01-basic-dockerfile/
│   ├── 02-postgres/
│   ├── 03-mongodb/
│   ├── 04-redis/
│   └── 05-full-stack/
└── .gitignore
```

## 🚀 快速開始

### 前置需求
1. 安裝 [Docker Desktop](https://www.docker.com/products/docker-desktop/)
2. 安裝 [VS Code](https://code.visualstudio.com/) (選用，DevContainer 章節需要)
3. 安裝 [Dev Containers 擴充套件](https://marketplace.visualstudio.com/items?itemName=ms-vscode-remote.remote-containers) (選用)

### 啟動範例專案
```bash
cd spring-boot-demo
docker compose up -d
```

## 📝 學習建議

1. 依照章節順序閱讀
2. 動手操作每個範例
3. 嘗試修改配置觀察變化
4. 完成各章節練習題

---

> 💡 **提示**: 每個章節都是獨立的 Markdown 文件，可以搭配範例程式碼一起學習。
