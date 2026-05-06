# 第三章：Dockerfile 撰寫

## 前言

前兩章我們都是用現成的映像檔（如 `postgres:16`、`eclipse-temurin:21-jdk`）。
但在實際工作中，你需要建立**自己的映像檔**來打包你的應用程式。

Dockerfile 就是告訴 Docker「如何一步步建立映像檔」的說明書。

> 💡 本章會從最簡單的 Dockerfile 開始，逐步進階到 Spring Boot 的多階段建構。

---

## 你的第一個 Dockerfile

### 步驟 1: 建立一個簡單的 Java 程式

先建立一個 Java 檔案（你可以在 `examples/01-basic-dockerfile/` 目錄找到這個範例）：

```java
// Hello.java
public class Hello {
    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("  Hello from Docker with Java 21! 🐳");
        System.out.println("  Java Version: " + System.getProperty("java.version"));
        System.out.println("  OS: " + System.getProperty("os.name"));
        System.out.println("========================================");
    }
}
```

### 步驟 2: 撰寫 Dockerfile

在同一個目錄下建立名為 `Dockerfile` 的檔案（沒有副檔名）：

```dockerfile
# 使用 Java 21 JDK 作為基礎映像檔
FROM eclipse-temurin:21-jdk-alpine

# 設定工作目錄（如果不存在會自動建立）
WORKDIR /app

# 把 Hello.java 從主機複製到容器的 /app 目錄
COPY Hello.java .

# 編譯 Java 程式（這在建構映像檔時執行）
RUN javac Hello.java

# 告訴 Docker 容器啟動時要執行什麼命令
CMD ["java", "Hello"]
```

### 步驟 3: 建構映像檔

```bash
cd examples/01-basic-dockerfile
docker build -t my-java-hello .
```

**逐字解釋**：
- `docker build`: 建構映像檔的命令
- `-t my-java-hello`: 為映像檔命名為 `my-java-hello`（`-t` = tag）
- `.`: 使用當前目錄作為建構上下文（Docker 會把這個目錄的檔案送給 Docker Engine）

你會看到這樣的建構過程：

```
[+] Building 25.3s (9/9) FINISHED
 => [internal] load build definition from Dockerfile                 0.0s
 => [internal] load .dockerignore                                    0.0s
 => [internal] load metadata for docker.io/library/eclipse-temurin   1.2s
 => [1/4] FROM docker.io/library/eclipse-temurin:21-jdk-alpine       15.0s
 => [2/4] WORKDIR /app                                               0.1s
 => [3/4] COPY Hello.java .                                          0.0s
 => [4/4] RUN javac Hello.java                                       2.5s
 => exporting to image                                               0.1s
 => => naming to docker.io/library/my-java-hello                     0.0s
```

**注意看 `[1/4]`、`[2/4]`...每一步對應 Dockerfile 中的一個指令。**

### 步驟 4: 執行容器

```bash
docker run --rm my-java-hello
```

輸出：
```
========================================
  Hello from Docker with Java 21! 🐳
  Java Version: 21.0.2
  OS: Linux
========================================
```

🎉 你剛才做了什麼：
1. 寫了一個 Dockerfile
2. Docker 根據 Dockerfile 建構了一個包含你程式的映像檔
3. 從映像檔啟動了一個容器
4. 容器執行了你的 Java 程式

---

## Dockerfile 指令詳解

現在讓我們深入了解每一個 Dockerfile 指令。

### FROM：指定基礎映像檔

`FROM` 是 Dockerfile 的**第一個指令**（必須是），它指定你要基於哪個映像檔來建構。

```dockerfile
# 使用完整的 JDK（可以編譯 Java）
FROM eclipse-temurin:21-jdk

# 使用 JRE（只能執行 Java，映像檔更小）
FROM eclipse-temurin:21-jre

# 使用 Alpine Linux 版本（最精簡）
FROM eclipse-temurin:21-jdk-alpine

# 使用 Ubuntu 作為基礎（如果需要更多 Linux 工具）
FROM ubuntu:22.04
```

#### 如何選擇基礎映像檔？

| 映像檔 | 大小 | 適用情境 |
|--------|------|---------|
| `eclipse-temurin:21-jdk` | ~450MB | 需要編譯 Java 的建構階段 |
| `eclipse-temurin:21-jre` | ~270MB | 只需要執行 Java 的生產環境 |
| `eclipse-temurin:21-jdk-alpine` | ~200MB | 追求最小映像檔 |
| `ubuntu:22.04` | ~78MB | 需要完整的 Linux 環境 |

### WORKDIR：設定工作目錄

```dockerfile
# 設定工作目錄（之後的所有指令都在這個目錄下執行）
WORKDIR /app

# 如果目錄不存在，會自動建立
# 等同於 RUN mkdir -p /app && cd /app
```

你可以在 Dockerfile 中多次使用 `WORKDIR` 來切換目錄：
```dockerfile
WORKDIR /app
COPY pom.xml .      # 複製到 /app/pom.xml

WORKDIR /app/src
COPY . .            # 複製到 /app/src/
```

### COPY vs ADD：複製檔案到映像檔

```dockerfile
# COPY：把主機的檔案複製到映像檔中
COPY Hello.java /app/Hello.java
COPY Hello.java .           # 複製到 WORKDIR
COPY src/ ./src/             # 複製整個目錄
COPY *.java ./               # 使用萬用字元

# ADD：功能和 COPY 類似，但多了兩個功能
ADD app.tar.gz /app/         # 會自動解壓縮 tar.gz
ADD https://example.com/file.jar /app/  # 可以下載 URL（不推薦）
```

> ⚠️ **最佳實踐**：除非你需要自動解壓縮，否則一律使用 `COPY`。`COPY` 的行為更明確，不會有意外的解壓縮行為。

### RUN：在建構時執行命令

`RUN` 在**建構映像檔時**執行命令，結果會被保存到映像檔的新層中。

```dockerfile
# 編譯 Java 程式
RUN javac Hello.java

# 安裝系統套件
RUN apt-get update && apt-get install -y curl

# 下載依賴
RUN ./mvnw dependency:go-offline -B
```

#### 重要：合併 RUN 指令減少層數

每個 `RUN` 都會建立一個新的層。太多層會增加映像檔大小：

```dockerfile
# ❌ 不好：3 個 RUN = 3 個層（即使中間產物被刪除，也還佔空間）
RUN apt-get update
RUN apt-get install -y curl wget vim
RUN apt-get clean && rm -rf /var/lib/apt/lists/*

# ✅ 好：1 個 RUN = 1 個層（中間產物在同一層被清除，不佔空間）
RUN apt-get update && \
    apt-get install -y curl wget vim && \
    apt-get clean && \
    rm -rf /var/lib/apt/lists/*
```

> 📌 `\` 是換行符號，讓長命令可以分多行寫，增加可讀性。

### CMD vs ENTRYPOINT：容器啟動命令

這是最容易混淆的兩個指令。讓我用範例來解釋。

#### CMD：預設命令（可以被覆蓋）

```dockerfile
FROM eclipse-temurin:21-jdk
CMD ["java", "-version"]
```

```bash
# 使用 CMD 中的預設命令
docker run my-image
# 輸出: openjdk version "21.0.2"...

# 可以覆蓋 CMD
docker run my-image java -help
# 輸出: java 的幫助資訊（CMD 被覆蓋了）
```

#### ENTRYPOINT：固定入口點（docker run 的參數會附加在後面）

```dockerfile
FROM eclipse-temurin:21-jdk
ENTRYPOINT ["java"]
```

```bash
# docker run 後面的參數會傳給 ENTRYPOINT
docker run my-image -version
# 實際執行: java -version

docker run my-image -help
# 實際執行: java -help
```

#### 組合使用（最常見的模式）

```dockerfile
# ENTRYPOINT 定義主命令
# CMD 提供預設參數（可被覆蓋）
ENTRYPOINT ["java", "-jar"]
CMD ["app.jar"]
```

```bash
# 使用預設參數
docker run my-image
# 實際執行: java -jar app.jar

# 覆蓋 CMD 的預設參數
docker run my-image other-app.jar
# 實際執行: java -jar other-app.jar
```

#### 在 Spring Boot 中的典型用法

```dockerfile
# 方式 1: 使用 ENTRYPOINT（推薦）
ENTRYPOINT ["java", "-jar", "app.jar"]
# 固定命令，不容易被意外覆蓋

# 方式 2: 使用 shell 形式（可以使用環境變數）
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
# 這樣可以透過環境變數調整 JVM 參數
```

### ENV：設定環境變數

```dockerfile
# 設定環境變數（在建構時和執行時都可用）
ENV JAVA_OPTS="-Xms256m -Xmx512m"
ENV APP_PORT=8080
ENV SPRING_PROFILES_ACTIVE=production

# 使用環境變數
RUN echo "App will run on port $APP_PORT"
CMD ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

在執行容器時可以覆蓋環境變數：
```bash
docker run -e JAVA_OPTS="-Xmx1g" my-app
# 覆蓋了 Dockerfile 中設定的 JAVA_OPTS
```

### ARG：建構時變數

```dockerfile
# ARG 只在建構時可用（不會出現在最終映像檔中）
ARG JAR_FILE=target/*.jar
ARG APP_VERSION=1.0.0

# 使用 ARG
COPY ${JAR_FILE} app.jar
LABEL version=${APP_VERSION}
```

```bash
# 在建構時傳入 ARG 值
docker build --build-arg APP_VERSION=2.0.0 -t my-app .
```

#### ARG vs ENV 的差別

| | ARG | ENV |
|---|---|---|
| 可用時機 | 只在建構時 | 建構時 + 執行時 |
| 出現在映像檔中 | ❌ 不會 | ✅ 會 |
| docker run 可覆蓋 | ❌ 不行 | ✅ 可以 (-e) |
| docker build 可覆蓋 | ✅ 可以 (--build-arg) | ❌ 不行 |

### EXPOSE：宣告端口

```dockerfile
# 宣告容器要使用 8080 端口
EXPOSE 8080

# 可以宣告多個
EXPOSE 8080 8443 9090
```

> ⚠️ `EXPOSE` 只是**文件性質**的宣告，告訴使用者這個容器用了哪些端口。它**不會**自動打開端口映射！你還是需要在 `docker run` 時用 `-p` 參數。

### HEALTHCHECK：健康檢查

```dockerfile
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1
```

**參數說明**：
- `--interval=30s`: 每 30 秒檢查一次
- `--timeout=3s`: 每次檢查超過 3 秒算失敗
- `--start-period=30s`: 容器啟動後等 30 秒再開始檢查（給應用啟動時間）
- `--retries=3`: 連續 3 次失敗才標記為 unhealthy

在 `docker ps` 中會看到健康狀態：
```
CONTAINER ID   IMAGE     STATUS                    NAMES
abc123         my-app    Up 5 minutes (healthy)    spring-app
```

### LABEL：中繼資料

```dockerfile
LABEL maintainer="your-name@example.com"
LABEL version="1.0"
LABEL description="Spring Boot Docker Tutorial"
```

### USER：設定執行使用者

```dockerfile
# 建立非 root 使用者
RUN addgroup --system appgroup && \
    adduser --system --ingroup appgroup appuser

# 切換使用者（之後的指令都以 appuser 身份執行）
USER appuser

# 應用以非 root 身份執行（更安全）
CMD ["java", "-jar", "app.jar"]
```

> ⚠️ **安全最佳實踐**：永遠不要以 root 執行生產應用！

---

## .dockerignore：排除不需要的檔案

就像 `.gitignore` 排除不需要的 Git 檔案，`.dockerignore` 排除不需要複製到映像檔的檔案。

建立 `.dockerignore` 檔案：

```
# 建構輸出（已經在容器中重新建構）
target/
build/

# 版本控制
.git/
.gitignore

# IDE 設定
.idea/
.vscode/
*.iml

# Docker 相關（不需要嵌套進映像檔）
Dockerfile
docker-compose*.yml
.dockerignore

# 文件
*.md

# 環境檔案（可能包含敏感資訊）
.env
*.env.local
```

**為什麼這很重要？**

1. **安全**：避免 `.git`（可能含敏感歷史）或 `.env`（含密碼）被打包進映像檔
2. **效率**：`.git` 目錄可能有幾百 MB，`target/` 也很大。排除它們可以加速建構
3. **體積**：最終映像檔更小

---

## Spring Boot 的 Dockerfile（從基本到最佳化）

### 版本 1: 最簡單但不推薦

```dockerfile
# ❌ 不推薦：映像檔很大，建構很慢

FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY . .
RUN ./mvnw package -DskipTests
CMD ["java", "-jar", "target/demo-0.0.1-SNAPSHOT.jar"]
```

**問題**：
- 任何程式碼修改都要重新下載所有依賴（沒利用快取）
- 最終映像檔包含 JDK + Maven + 原始碼 + 編譯輸出（超大！）

### 版本 2: 利用 Docker 快取

```dockerfile
# ✅ 改進：利用快取加速建構

FROM eclipse-temurin:21-jdk
WORKDIR /app

# 先複製依賴定義（這個檔案不常改）
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw

# 下載依賴（pom.xml 不變就不會重新執行，使用快取！）
RUN ./mvnw dependency:go-offline -B

# 再複製程式碼（這個經常改）
COPY src ./src

# 打包
RUN ./mvnw package -DskipTests -B

EXPOSE 8080
CMD ["java", "-jar", "target/demo-0.0.1-SNAPSHOT.jar"]
```

**改進了什麼？**

Docker 建構快取的原理：**如果某一層和上次完全一樣，Docker 就跳過不重建**。

```
第一次建構：
[1/6] FROM eclipse-temurin:21-jdk          ← 下載基礎映像檔
[2/6] WORKDIR /app                         ← 建立目錄
[3/6] COPY mvnw pom.xml .                  ← 複製 Maven 配置
[4/6] RUN ./mvnw dependency:go-offline     ← 下載依賴（很慢，5-10分鐘）
[5/6] COPY src ./src                       ← 複製程式碼
[6/6] RUN ./mvnw package                   ← 打包

修改程式碼後重新建構：
[1/6] FROM eclipse-temurin:21-jdk          ← CACHED ✅ 跳過
[2/6] WORKDIR /app                         ← CACHED ✅ 跳過
[3/6] COPY mvnw pom.xml .                  ← CACHED ✅ 跳過（pom.xml 沒改）
[4/6] RUN ./mvnw dependency:go-offline     ← CACHED ✅ 跳過！省了 5-10 分鐘
[5/6] COPY src ./src                       ← 重建（程式碼改了）
[6/6] RUN ./mvnw package                   ← 重建

從 10 分鐘 → 30 秒！
```

### 版本 3: 多階段建構（Multi-stage Build）⭐ 推薦

這是 Docker 的殺手級功能。多階段建構讓你：
- 用一個映像檔來**建構**（需要 JDK、Maven）
- 用另一個更小的映像檔來**執行**（只需要 JRE）

```dockerfile
# ===== 第一階段：建構 =====
# 這個階段用完就丟，不會出現在最終映像檔中
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /app

# 複製 Maven Wrapper 和 pom.xml
COPY mvnw pom.xml ./
COPY .mvn .mvn

# 確保 mvnw 有執行權限
RUN chmod +x mvnw

# 下載依賴（利用 Docker 快取）
RUN ./mvnw dependency:go-offline -B

# 複製原始碼
COPY src ./src

# 打包（跳過測試，在 CI/CD 中另外跑測試）
RUN ./mvnw package -DskipTests -B


# ===== 第二階段：執行 =====
# 這個階段才是最終的映像檔
FROM eclipse-temurin:21-jre

WORKDIR /app

# 關鍵：從第一階段複製 JAR 檔（只要 JAR，不要原始碼和建構工具）
COPY --from=builder /app/target/*.jar app.jar

# 安全：建立非 root 使用者
RUN addgroup --system spring && adduser --system --ingroup spring spring
USER spring

# 文件：宣告使用的端口
EXPOSE 8080

# 效能：JVM 參數
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC"

# 健康檢查
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

# 啟動命令（使用 shell 形式以支援環境變數展開）
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

#### 多階段建構的映像檔大小對比

| 方式 | 包含內容 | 映像檔大小 |
|------|---------|-----------|
| 版本 1（單階段 JDK） | JDK + Maven + 原始碼 + JAR | ~800MB |
| 版本 2（單階段最佳化） | JDK + Maven + 原始碼 + JAR | ~700MB |
| **版本 3（多階段 JRE）** | **只有 JRE + JAR** | **~300MB** |
| 版本 3（多階段 JRE Alpine） | JRE Alpine + JAR | ~200MB |

大小減少了 **60-75%**！這意味著：
- 更快的部署速度
- 更少的磁碟和網路使用
- 更小的攻擊面（更安全）

---

## 建構映像檔的各種方式

```bash
# 基本建構
docker build -t myapp .

# 指定版本標籤
docker build -t myapp:v1.0 .

# 同時打多個標籤
docker build -t myapp:v1.0 -t myapp:latest .

# 使用不同的 Dockerfile
docker build -f Dockerfile.prod -t myapp:prod .

# 傳入建構參數
docker build --build-arg JAR_FILE=app.jar -t myapp .

# 不使用快取（完全重新建構）
docker build --no-cache -t myapp .

# 顯示詳細的建構過程（除錯用）
docker build --progress=plain -t myapp .

# 多平台建構（同時建構 amd64 和 arm64）
docker buildx build --platform linux/amd64,linux/arm64 -t myapp .
```

---

## Dockerfile 最佳實踐總結

### ✅ 應該做的

1. **使用特定版本標籤**（不用 `latest`）
2. **利用建構快取**（不常變的放前面）
3. **使用多階段建構**（減小映像檔大小）
4. **使用 .dockerignore**（排除不需要的檔案）
5. **使用非 root 使用者**（提高安全性）
6. **設定 HEALTHCHECK**（容器健康監控）
7. **合併 RUN 指令**（減少層數）

### ❌ 不應該做的

1. **不要在映像檔中存放密碼或金鑰**（用環境變數或 secrets）
2. **不要使用 `latest` 標籤**（不可預期的版本變化）
3. **不要以 root 執行應用**（安全風險）
4. **不要安裝不需要的套件**（增加攻擊面）
5. **不要忘記清理暫存檔**（增加映像檔大小）

---

## 實作練習

### 練習 1: 建構基本映像檔

```bash
# 進入範例目錄
cd examples/01-basic-dockerfile

# 建構
docker build -t my-java-hello .

# 執行
docker run --rm my-java-hello

# 查看映像檔大小
docker images my-java-hello
```

### 練習 2: 觀察快取行為

```bash
# 修改 Hello.java 的輸出文字
# 重新建構
docker build -t my-java-hello .
# 觀察哪些步驟顯示 CACHED

# 修改 Dockerfile 的 FROM 行
# 重新建構
docker build -t my-java-hello .
# 觀察所有步驟都重新執行了
```

### 練習 3: Spring Boot 多階段建構
1. 進入 `spring-boot-demo/` 目錄
2. 查看 `Dockerfile`（已經是多階段建構）
3. 執行 `docker build -t spring-demo .`
4. 用 `docker images spring-demo` 查看映像檔大小
5. 執行 `docker run --rm spring-demo java -version` 看看容器裡有什麼

---

[← 上一章：映像檔與容器](02-docker-image-container.md) | [下一章：Docker Compose →](04-docker-compose.md)
