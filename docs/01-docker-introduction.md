# 第一章：Docker 簡介與安裝

## 什麼是 Docker？

想像你是一個廚師。你在自己的廚房裡做了一道菜，味道非常棒。
但是當你把食譜交給另一個廚師，在另一個廚房裡重做時，味道卻不一樣了。
為什麼？因為爐具不同、食材品牌不同、水質不同、甚至連鍋子都不一樣。

**Docker 就是把你的整個廚房（包括爐具、食材、調味料、鍋碗瓢盆）全部打包成一個箱子**，
讓任何人在任何地方打開這個箱子，都能做出一模一樣的菜。

用技術語言來說：Docker 是一個開源的**容器化平台**，能將應用程式及其所有依賴項
（作業系統套件、程式語言版本、函式庫、配置檔案等）打包到一個標準化的單元中（稱為**容器**），
確保應用在任何環境中都能一致地運行。

### 傳統部署遇到的真實問題

如果你是軟體工程師，你一定聽過（或說過）這句話：

```
開發者: "在我的電腦上明明可以跑啊！"
維運人員: "但在伺服器上就是跑不起來..."
QA測試: "我這邊也出錯了..."
```

#### 為什麼會這樣？讓我們看一個真實情境：

假設你開發了一個 Java Spring Boot 應用：
- 你的電腦上裝的是 **Java 21**
- 你用的是 **PostgreSQL 16**
- 你在 **Windows 11** 上開發
- 你的 application.yml 裡資料庫連線是 `localhost:5432`

但是部署到伺服器時：
- 伺服器上裝的是 **Java 17**（版本不對！）
- 伺服器用的是 **PostgreSQL 14**（版本也不對！）
- 伺服器是 **Ubuntu 22.04**（作業系統不同！）
- 資料庫在另一台機器上，IP 是 `192.168.1.50`（連線設定不同！）

這些差異可能導致各種難以追蹤的 Bug。

#### Docker 如何解決這些問題？

Docker 透過**容器化**技術，把應用和它需要的一切都打包在一起：

| 問題 | 傳統方式 | Docker 方式 |
|------|---------|------------|
| Java 版本不一致 | 手動在每台機器上安裝正確版本 | 容器自帶 Java 21，無需安裝 |
| 資料庫版本不同 | 升級/降級可能影響其他應用 | 每個專案用自己的資料庫容器 |
| OS 不同 | 寫兩套部署腳本 | 容器內環境完全一致 |
| 環境配置差異 | 維護多套配置檔 | 環境變數統一管理 |
| 新人入職環境建置 | 花 1-2 天安裝各種工具 | `docker compose up` 一行搞定 |

## Docker vs 虛擬機（VM）

你可能會想：「這不就是虛擬機嗎？」不完全是。讓我們用一個比喻來說明。

### 虛擬機 = 每個應用住一棟獨立的房子 🏠

```
┌──────────────────────────────┐
│         虛擬機 1              │
│  ┌────────────────────────┐  │
│  │     你的 Java 應用      │  │
│  ├────────────────────────┤  │
│  │   Java 21, Maven 等    │  │
│  ├────────────────────────┤  │
│  │   完整的 Ubuntu OS     │  │  ← 每個 VM 都有完整 OS（1-2GB）
│  │   (核心 + 工具 + 驅動)  │  │
│  └────────────────────────┘  │
│         Hypervisor           │
└──────────────────────────────┘
```

每棟房子都有自己的地基、水電管線、屋頂。即使你只需要一個小房間，也得蓋整棟房子。

### Docker = 同一棟大樓裡的獨立套房 🏢

```
┌──────────────────────────────────────┐
│  容器 1        容器 2        容器 3   │
│ ┌──────────┐ ┌──────────┐ ┌────────┐ │
│ │ Java App │ │ Postgres │ │ Redis  │ │
│ │ Java 21  │ │ PG 16    │ │ Redis 7│ │
│ │ (50MB)   │ │ (200MB)  │ │ (30MB) │ │
│ └──────────┘ └──────────┘ └────────┘ │
│        Docker Engine                  │
│        共享主機 OS 核心               │  ← 共用地基和管線
└──────────────────────────────────────┘
```

每間套房共享大樓的地基和管線，但各自有獨立的門鎖和空間。

### 具體數字對比

| 特性 | Docker 容器 | 虛擬機 (VM) |
|------|-------------|-------------|
| 啟動速度 | **1-3 秒** | 30 秒 - 數分鐘 |
| 映像大小 | **50MB - 500MB** | 1GB - 10GB |
| 記憶體開銷 | **幾 MB** | 至少 512MB |
| 效能 | **接近原生（95%+）** | 約 80-90% |
| 隔離程度 | 程序級隔離 | **完全隔離**（更安全） |
| OS | 共享主機核心 | 獨立完整 OS |
| 同時運行數量 | **數十到數百個** | 通常 5-20 個 |

## Docker 核心概念（重要！）

在繼續之前，你必須理解這四個核心概念。我會用日常生活的比喻來說明：

### 1. Dockerfile = 食譜 📝

Dockerfile 是一個純文字檔案，裡面寫著「如何一步一步建立你的應用環境」。

```dockerfile
# 這是一個最簡單的 Dockerfile 範例（先看看就好，第三章會詳細講）

FROM eclipse-temurin:21-jdk    # 第一步：準備一個有 Java 21 的環境
WORKDIR /app                   # 第二步：建立工作目錄
COPY . .                       # 第三步：把程式碼複製進去
RUN javac Hello.java           # 第四步：編譯程式
CMD ["java", "Hello"]          # 第五步：告訴 Docker 如何執行程式
```

就像食譜寫著：「先準備麵粉、打三顆蛋、加入牛奶攪拌...」

### 2. Image (映像檔) = 蛋糕模具 🎂

映像檔是根據 Dockerfile 建構出來的**唯讀模板**。
你可以把它想像成 Java 的「Class」：

```
Dockerfile (食譜) ──build──> Image (模具)
```

- 映像檔是**唯讀**的，建立後就不會改變
- 一個映像檔可以被分享給任何人使用
- Docker Hub 上有數十萬個現成的映像檔可以直接下載

### 3. Container (容器) = 從模具做出來的蛋糕 🍰

容器是映像檔的**執行實例**。就像 Java 的「Object」：

```
Image (模具) ──run──> Container (蛋糕)
```

- 你可以從同一個映像檔建立**多個**容器
- 每個容器都是獨立的，互不干擾
- 容器有自己的檔案系統、網路、程序空間

### 4. Registry (倉庫) = 食譜書店 📚

Registry 是儲存和分享映像檔的地方。最大的公開 Registry 是 [Docker Hub](https://hub.docker.com)。

```
你的電腦 ──push──> Docker Hub ──pull──> 同事的電腦
                                ──pull──> 伺服器
                                ──pull──> CI/CD
```

### 完整流程圖

```
┌──────────┐   docker build    ┌──────────┐   docker run    ┌──────────┐
│          │ ────────────────→ │          │ ──────────────→ │          │
│Dockerfile│                   │  Image   │                 │Container │
│ (食譜)   │                   │ (模具)   │                 │ (蛋糕)   │
│          │                   │          │                 │          │
└──────────┘                   └──────────┘                 └──────────┘
                                    │                            │
                               docker push                  docker exec
                                    │                            │
                                    ▼                            ▼
                              ┌──────────┐                 ┌──────────┐
                              │ Registry │                 │  進入容器  │
                              │(Docker   │                 │ 執行命令  │
                              │  Hub)    │                 │          │
                              └──────────┘                 └──────────┘
```

### 其他重要概念（後面章節會詳細講）

- **Volume（資料卷）**: 讓容器的資料可以持久保存（容器刪除後資料還在）
- **Network（網路）**: 讓多個容器之間可以互相通訊
- **Docker Compose**: 用一個 YAML 檔案同時管理多個容器

## 安裝 Docker

### Windows 安裝（詳細步驟）

#### 系統需求確認

在安裝之前，請確認你的電腦符合以下條件：

- **作業系統**: Windows 10（版本 2004 或更高）或 Windows 11
- **版本**: Pro, Enterprise, 或 Education 版（Home 版也可以，但需要 WSL 2）
- **硬體**: 64 位元處理器，至少 4GB RAM
- **BIOS**: 虛擬化技術已啟用（通常預設開啟）

#### 步驟 1: 安裝 WSL 2

WSL（Windows Subsystem for Linux）讓你在 Windows 上執行 Linux。Docker 需要它。

打開 **PowerShell（以系統管理員身分執行）**：

```powershell
# 安裝 WSL 2（這會同時安裝 Ubuntu）
wsl --install
```

你會看到類似輸出：
```
正在安裝: Windows 子系統 Linux 版
已安裝 Windows 子系統 Linux 版。
正在安裝: Ubuntu
已安裝 Ubuntu。
已完成所有要求的作業。
```

**重要：安裝完成後必須重新啟動電腦！**

重啟後，確認 WSL 2 已安裝：
```powershell
wsl --version
```

你應該會看到類似輸出：
```
WSL 版本: 2.0.x.x
核心版本: 5.15.x.x
WSLg 版本: 1.0.x.x
```

#### 步驟 2: 下載並安裝 Docker Desktop

1. 開啟瀏覽器，前往 https://www.docker.com/products/docker-desktop/
2. 點擊「Download for Windows」下載安裝檔
3. 執行下載的 `Docker Desktop Installer.exe`
4. 安裝精靈中：
   - ✅ 勾選 "Use WSL 2 instead of Hyper-V"
   - ✅ 勾選 "Add shortcut to desktop"
5. 點擊 "OK" 開始安裝
6. 安裝完成後，點擊 "Close and restart"（需要重啟）

#### 步驟 3: 首次啟動與設定

1. 重啟後，Docker Desktop 應該會自動啟動（系統匣會出現鯨魚圖示 🐳）
2. 如果沒有自動啟動，從開始選單搜尋 "Docker Desktop" 啟動它
3. 等待 Docker 引擎啟動（鯨魚圖示會動，等它靜止代表就緒）
4. 開啟 Docker Desktop，到 Settings：
   - **General** → 確認 "Use the WSL 2 based engine" 已勾選
   - **Resources → WSL Integration** → 啟用你安裝的 Linux 發行版

#### 步驟 4: 驗證安裝

打開 PowerShell 或 CMD：

```powershell
docker --version
```

預期輸出：
```
Docker version 27.x.x, build xxxxxxx
```

```powershell
docker compose version
```

預期輸出：
```
Docker Compose version v2.x.x
```

#### 常見安裝問題與解決

**問題 1: "WSL 2 installation is incomplete"**
```powershell
# 解決方式：更新 WSL 核心
wsl --update
# 然後重啟電腦
```

**問題 2: "Hardware assisted virtualization is not enabled"**
```
解決方式：進入 BIOS 設定
1. 重啟電腦，按 F2/F12/DEL 進入 BIOS
2. 找到 "Intel Virtualization Technology" 或 "AMD-V"
3. 將它設為 Enabled
4. 儲存並重啟
```

**問題 3: Docker Desktop 啟動後一直轉圈**
```powershell
# 嘗試重啟 Docker 服務
net stop com.docker.service
net start com.docker.service
# 或直接右鍵系統匣的鯨魚圖示 → Restart
```

### macOS 安裝

```bash
# 方式 1: 使用 Homebrew（推薦）
brew install --cask docker

# 方式 2: 從官網下載
# 前往: https://www.docker.com/products/docker-desktop/
# 下載 Mac 版本（注意選擇 Intel 或 Apple Silicon）
# 拖曳 Docker.app 到 Applications 資料夾

# 首次啟動：打開 Docker.app，授予系統權限
# 等待鯨魚圖示停止動畫

# 驗證安裝
docker --version    # Docker version 27.x.x
docker compose version  # Docker Compose version v2.x.x
```

### Linux (Ubuntu/Debian) 安裝

```bash
# 步驟 1: 移除舊版本（如果有的話）
sudo apt-get remove docker docker-engine docker.io containerd runc 2>/dev/null

# 步驟 2: 安裝必要工具
sudo apt-get update
sudo apt-get install -y ca-certificates curl gnupg

# 步驟 3: 加入 Docker 官方 GPG key
sudo install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | sudo gpg --dearmor -o /etc/apt/keyrings/docker.gpg
sudo chmod a+r /etc/apt/keyrings/docker.gpg

# 步驟 4: 設定 Docker apt repository
echo \
  "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/ubuntu \
  $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | \
  sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

# 步驟 5: 安裝 Docker Engine
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin

# 步驟 6: 將你的使用者加入 docker 群組（這樣就不用每次都打 sudo）
sudo usermod -aG docker $USER

# 重要：需要登出再登入，或執行以下命令讓群組變更生效
newgrp docker

# 步驟 7: 驗證安裝
docker --version
docker compose version
```

## 你的第一個容器：Hello World 🎉

安裝完成後，讓我們來跑第一個容器！

### 執行 hello-world

打開終端機（PowerShell / Terminal），輸入：

```bash
docker run hello-world
```

**這個命令做了什麼？** 讓我們逐步解析你看到的輸出：

```
Unable to find image 'hello-world:latest' locally
                                    ↑
                    Docker 先在本機找有沒有這個映像檔
                    找不到，所以要去 Docker Hub 下載

latest: Pulling from library/hello-world
e6590344b1a5: Pull complete
                    ↑
            從 Docker Hub 下載映像檔（只有一層，很小）

Digest: sha256:xxxxx...
Status: Downloaded newer image for hello-world:latest
                    ↑
            下載完成！

Hello from Docker!
This message shows that your installation appears to be working correctly.

To generate this message, Docker took the following steps:
 1. The Docker client contacted the Docker daemon.
 2. The Docker daemon pulled the "hello-world" image from the Docker Hub.
 3. The Docker daemon created a new container from that image which runs the
    executable that produces the output you are currently reading.
 4. The Docker daemon streamed that output to the Docker client, which sent it
    to your terminal.
                    ↑
            容器執行成功！它印出了這段歡迎訊息
```

**恭喜！** 你已經成功執行了你的第一個 Docker 容器！

### 動手試試：進入一個 Ubuntu 容器

現在讓我們做一件更酷的事——在你的 Windows 上「打開一台 Ubuntu Linux」：

```bash
docker run -it ubuntu bash
```

**參數說明**：
- `-i`（interactive）: 保持標準輸入打開，讓你可以輸入命令
- `-t`（tty）: 分配一個虛擬終端，讓你看到命令提示字元
- `ubuntu`: 使用 Ubuntu 映像檔
- `bash`: 進入後執行 bash shell

你會看到命令提示字元變成這樣：
```
root@a1b2c3d4e5f6:/#
```

這代表你已經「進入」了一個 Ubuntu 容器！試試看：

```bash
# 你現在在 Ubuntu 裡面了！

# 查看作業系統資訊
cat /etc/os-release
# 你會看到 Ubuntu 的版本資訊

# 查看目前位置
pwd
# /

# 查看目錄結構
ls
# bin  boot  dev  etc  home  lib  ...

# 試試安裝一個套件
apt-get update && apt-get install -y curl
# 你會看到 apt 在下載和安裝 curl

# 離開容器
exit
```

**離開後你就回到 Windows 了！** 那個 Ubuntu 容器已經停止了。

### 查看容器狀態

```bash
# 查看正在執行的容器
docker ps
```

你會看到一個空的表格（因為剛才的容器已經結束了）：
```
CONTAINER ID   IMAGE   COMMAND   CREATED   STATUS   PORTS   NAMES
```

```bash
# 查看所有容器（包含已停止的）
docker ps -a
```

現在你會看到之前的容器紀錄：
```
CONTAINER ID   IMAGE         COMMAND   CREATED          STATUS                     PORTS   NAMES
a1b2c3d4e5f6   ubuntu        "bash"    3 minutes ago    Exited (0) 2 minutes ago           loving_tesla
f6e5d4c3b2a1   hello-world   "/hello"  10 minutes ago   Exited (0) 10 minutes ago          amazing_darwin
```

**欄位說明**：
- `CONTAINER ID`: 容器的唯一識別碼（縮寫）
- `IMAGE`: 使用的映像檔
- `COMMAND`: 容器啟動時執行的命令
- `STATUS`: 容器狀態（`Exited (0)` 表示正常退出）
- `NAMES`: Docker 自動分配的隨機名稱

## Docker Desktop 介面導覽

安裝好 Docker Desktop 後，你可以用圖形介面來管理 Docker。
但作為工程師，**建議同時熟悉命令列操作**，因為伺服器上通常沒有圖形介面。

### 主要功能分頁

1. **Containers（容器）**: 
   - 查看所有容器的狀態
   - 一鍵啟動/停止/刪除容器
   - 查看容器日誌
   - 進入容器的終端

2. **Images（映像檔）**:
   - 查看本機所有映像檔
   - 刪除不需要的映像檔
   - 拉取（下載）新映像檔

3. **Volumes（資料卷）**:
   - 管理持久化資料
   - 檢視資料卷使用量

4. **Settings（設定）**:
   - 調整 Docker Engine 設定
   - 管理資源分配（CPU、記憶體）

## 常用 Docker 指令速查表

### 系統相關

```bash
docker version         # 查看 Docker 版本詳細資訊
docker info            # 查看 Docker 系統資訊（容器數、映像檔數等）
docker system df       # 查看 Docker 佔用的磁碟空間
docker system prune    # 清理未使用的容器、網路、映像檔
docker system prune -a # 清理所有未使用的資源（包含映像檔）⚠️ 謹慎使用
```

### 映像檔相關

```bash
docker images            # 列出本機所有映像檔
docker pull <映像檔>      # 從 Docker Hub 下載映像檔
docker rmi <映像檔>       # 刪除映像檔
docker image prune       # 清理未使用的映像檔
```

### 容器相關

```bash
docker run <映像檔>           # 建立並執行容器
docker ps                     # 列出正在執行的容器
docker ps -a                  # 列出所有容器（含已停止的）
docker stop <容器>            # 停止容器
docker start <容器>           # 啟動已停止的容器
docker restart <容器>         # 重啟容器
docker rm <容器>              # 刪除容器
docker logs <容器>            # 查看容器日誌
docker exec -it <容器> bash   # 進入正在執行的容器
```

### 清理

```bash
docker container prune   # 刪除所有已停止的容器
docker image prune       # 刪除所有未使用的映像檔
docker volume prune      # 刪除所有未使用的資料卷
docker system prune -a   # 一次清理所有未使用的資源
```

## 本章重點回顧

1. **Docker 是容器化平台**：把應用和環境打包在一起
2. **容器 ≠ 虛擬機**：容器更輕量、啟動更快、效能更好
3. **四個核心概念**：Dockerfile（食譜）、Image（模具）、Container（成品）、Registry（倉庫）
4. **Docker Desktop** 是 Windows/macOS 上的 Docker 管理工具
5. **`docker run`** 是最基本的命令：下載映像檔 + 建立容器 + 執行

## 練習題

### 練習 1: 基本操作
1. 確認 `docker --version` 正常顯示版本號
2. 執行 `docker run hello-world`，理解輸出的每一行

### 練習 2: 進入 Ubuntu 容器
1. 執行 `docker run -it ubuntu bash`
2. 在裡面執行 `cat /etc/os-release` 查看 OS 資訊
3. 嘗試安裝一個套件：`apt-get update && apt-get install -y vim`
4. 輸入 `exit` 離開

### 練習 3: 容器管理
1. 執行 `docker ps -a` 查看所有容器
2. 用 `docker rm <CONTAINER_ID>` 刪除你不需要的容器
3. 用 `docker images` 查看本機的映像檔
4. 用 `docker system df` 看看 Docker 用了多少磁碟空間

### 練習 4: 同時執行多個容器
1. 開一個終端，執行 `docker run -it ubuntu bash`
2. **不要關閉它**，開另一個終端
3. 在新終端執行 `docker ps`，你會看到那個 Ubuntu 容器正在執行
4. 再開一個 `docker run -it ubuntu bash`，你現在有兩個獨立的 Ubuntu 了
5. 用 `docker ps` 確認兩個容器都在執行

---

[下一章：映像檔與容器 →](02-docker-image-container.md)
