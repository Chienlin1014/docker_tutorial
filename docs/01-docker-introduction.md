# 第一章：Docker 簡介與安裝

## 什麼是 Docker？

Docker 是一個開源的**容器化平台**，能將應用程式及其所有依賴項打包到一個標準化的單元中（稱為**容器**），確保應用在任何環境中都能一致地運行。

### 傳統部署的問題

```
開發者: "在我的電腦上可以跑啊！"
維運人員: "但在伺服器上跑不起來..."
```

傳統部署面臨的挑戰：
- 環境不一致（開發、測試、正式環境差異）
- 依賴衝突（不同專案需要不同版本的依賴）
- 部署流程複雜
- 資源利用率低

### Docker 如何解決這些問題

Docker 透過**容器化**技術：
1. **環境一致性**: 應用連同其環境一起打包
2. **隔離性**: 每個容器互不干擾
3. **輕量化**: 共享主機 OS 核心，比虛擬機更輕量
4. **可攜性**: 一次建構，到處運行

## Docker vs 虛擬機

| 特性 | Docker 容器 | 虛擬機 (VM) |
|------|-------------|-------------|
| 啟動速度 | 秒級 | 分鐘級 |
| 大小 | MB 級 | GB 級 |
| 效能 | 接近原生 | 有虛擬化開銷 |
| 隔離程度 | 程序級隔離 | 完全隔離 |
| OS | 共享主機核心 | 獨立 OS |

## Docker 核心概念

### 三大核心元件

```
┌─────────────────────────────────────────────┐
│              Docker 架構                      │
├─────────────────────────────────────────────┤
│                                             │
│  Dockerfile ──build──> Image ──run──> Container │
│  (設計圖)              (映像檔)        (容器)    │
│                                             │
└─────────────────────────────────────────────┘
```

1. **Dockerfile**: 建構映像檔的腳本（像是食譜）
2. **Image (映像檔)**: 唯讀的模板（像是類別 Class）
3. **Container (容器)**: 映像檔的執行實例（像是物件 Object）

### 其他重要概念

- **Registry**: 映像檔倉庫（如 Docker Hub）
- **Volume**: 資料持久化機制
- **Network**: 容器間的網路通訊
- **Docker Compose**: 多容器編排工具

## 安裝 Docker

### Windows

1. **系統需求**:
   - Windows 10/11 64-bit (Pro, Enterprise, Education)
   - 啟用 WSL 2 (Windows Subsystem for Linux)
   - 啟用 Hyper-V（Docker Desktop 會自動處理）

2. **安裝步驟**:
   ```powershell
   # 1. 啟用 WSL 2
   wsl --install

   # 2. 下載並安裝 Docker Desktop
   # 前往: https://www.docker.com/products/docker-desktop/
   # 下載 Windows 版本並執行安裝程式

   # 3. 重啟電腦後驗證安裝
   docker --version
   docker compose version
   ```

3. **設定建議**:
   - 開啟 Docker Desktop → Settings → General → 勾選 "Use WSL 2 based engine"
   - Resources → WSL Integration → 啟用你使用的 Linux 發行版

### macOS

```bash
# 使用 Homebrew 安裝
brew install --cask docker

# 或從官網下載 Docker Desktop for Mac
# https://www.docker.com/products/docker-desktop/

# 驗證安裝
docker --version
docker compose version
```

### Linux (Ubuntu/Debian)

```bash
# 移除舊版本
sudo apt-get remove docker docker-engine docker.io containerd runc

# 設定 Docker 官方 apt repository
sudo apt-get update
sudo apt-get install ca-certificates curl gnupg
sudo install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | sudo gpg --dearmor -o /etc/apt/keyrings/docker.gpg
sudo chmod a+r /etc/apt/keyrings/docker.gpg

echo \
  "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/ubuntu \
  $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | \
  sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

# 安裝 Docker Engine
sudo apt-get update
sudo apt-get install docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin

# 將使用者加入 docker 群組（免 sudo）
sudo usermod -aG docker $USER
newgrp docker

# 驗證安裝
docker --version
docker compose version
```

## 驗證安裝

安裝完成後，執行以下命令確認 Docker 正常運作：

```bash
# 查看 Docker 版本
docker --version
# Docker version 24.x.x, build xxxxxxx

# 查看 Docker Compose 版本
docker compose version
# Docker Compose version v2.x.x

# 執行測試容器
docker run hello-world
```

如果看到以下輸出，表示安裝成功：

```
Hello from Docker!
This message shows that your installation appears to be working correctly.
...
```

## Docker Desktop 簡介

Docker Desktop 提供了圖形化介面，方便管理：

- **Containers**: 查看和管理所有容器
- **Images**: 管理本機映像檔
- **Volumes**: 管理資料卷
- **Dev Environments**: 開發環境（後面章節會介紹）

## 常用 Docker 指令速查

```bash
# 系統資訊
docker info                  # Docker 系統資訊
docker version               # 詳細版本資訊

# 映像檔
docker images                # 列出本機映像檔
docker pull <image>          # 下載映像檔
docker rmi <image>           # 刪除映像檔

# 容器
docker ps                    # 列出執行中的容器
docker ps -a                 # 列出所有容器（含停止的）
docker run <image>           # 建立並執行容器
docker stop <container>      # 停止容器
docker rm <container>        # 刪除容器

# 清理
docker system prune          # 清理未使用的資源
docker system prune -a       # 清理所有未使用的資源（含映像檔）
```

## 練習

1. 安裝 Docker Desktop 並確認 `docker --version` 正常顯示
2. 執行 `docker run hello-world` 確認 Docker 運作正常
3. 嘗試 `docker run -it ubuntu bash` 進入一個 Ubuntu 容器
4. 使用 `docker ps -a` 查看你建立過的容器

---

[下一章：映像檔與容器 →](02-docker-image-container.md)
