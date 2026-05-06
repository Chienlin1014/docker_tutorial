# 第三章：Dockerfile 撰寫

## 什麼是 Dockerfile？

Dockerfile 是一個文字檔案，包含了建構 Docker 映像檔的所有指令。
就像一份「食譜」，告訴 Docker 如何一步步建立你的映像檔。

## Dockerfile 基本語法

### 常用指令

| 指令 | 說明 | 範例 |
|------|------|------|
| `FROM` | 基礎映像檔 | `FROM eclipse-temurin:21-jdk` |
| `WORKDIR` | 設定工作目錄 | `WORKDIR /app` |
| `COPY` | 複製檔案到映像檔 | `COPY . /app` |
| `ADD` | 複製檔案（支援 URL 和解壓縮） | `ADD app.tar.gz /app` |
| `RUN` | 執行命令（建構時） | `RUN apt-get update` |
| `CMD` | 容器啟動時的預設命令 | `CMD ["java", "-jar", "app.jar"]` |
| `ENTRYPOINT` | 容器啟動時的進入點 | `ENTRYPOINT ["java"]` |
| `ENV` | 設定環境變數 | `ENV JAVA_OPTS="-Xmx512m"` |
| `EXPOSE` | 宣告容器埠號 | `EXPOSE 8080` |
| `VOLUME` | 宣告掛載點 | `VOLUME /data` |
| `ARG` | 建構時變數 | `ARG JAR_FILE=app.jar` |
| `LABEL` | 中繼資料標籤 | `LABEL version="1.0"` |
| `HEALTHCHECK` | 健康檢查 | `HEALTHCHECK CMD curl -f http://localhost:8080/health` |

### CMD vs ENTRYPOINT

```dockerfile
# CMD - 容器啟動預設命令（可被 docker run 參數覆蓋）
CMD ["java", "-jar", "app.jar"]

# ENTRYPOINT - 固定的啟動命令（docker run 參數會當作額外參數傳入）
ENTRYPOINT ["java", "-jar", "app.jar"]

# 組合使用 - ENTRYPOINT 為主命令，CMD 提供預設參數
ENTRYPOINT ["java"]
CMD ["-jar", "app.jar"]
# docker run myapp -version  →  java -version
```

## 第一個 Dockerfile

### 範例：簡單的 Java 應用

```dockerfile
# 使用 Java 21 JDK 作為基礎映像檔
FROM eclipse-temurin:21-jdk

# 設定工作目錄
WORKDIR /app

# 複製原始碼
COPY Hello.java .

# 編譯
RUN javac Hello.java

# 執行
CMD ["java", "Hello"]
```

建構並執行：
```bash
docker build -t my-java-app .
docker run --rm my-java-app
```

## Spring Boot 專案的 Dockerfile

### 基本版本

```dockerfile
FROM eclipse-temurin:21-jdk

WORKDIR /app

# 複製 Maven wrapper 和 pom.xml（利用 Docker 快取）
COPY mvnw pom.xml ./
COPY .mvn .mvn

# 下載依賴（這一層會被快取，除非 pom.xml 變動）
RUN ./mvnw dependency:go-offline -B

# 複製原始碼
COPY src ./src

# 打包
RUN ./mvnw package -DskipTests -B

# 執行
EXPOSE 8080
CMD ["java", "-jar", "target/demo-0.0.1-SNAPSHOT.jar"]
```

### 多階段建構（Multi-stage Build）⭐ 推薦

多階段建構可以大幅減小最終映像檔的大小：

```dockerfile
# ===== 建構階段 =====
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /app

# 複製 Maven 相關檔案
COPY mvnw pom.xml ./
COPY .mvn .mvn

# 下載依賴
RUN ./mvnw dependency:go-offline -B

# 複製原始碼並打包
COPY src ./src
RUN ./mvnw package -DskipTests -B

# ===== 執行階段 =====
FROM eclipse-temurin:21-jre

WORKDIR /app

# 從建構階段複製 JAR 檔
COPY --from=builder /app/target/*.jar app.jar

# 建立非 root 使用者
RUN addgroup --system appgroup && adduser --system --ingroup appgroup appuser
USER appuser

# 健康檢查
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

**多階段建構的優勢**：
- 建構階段使用 JDK（含編譯工具）
- 執行階段只使用 JRE（更小、更安全）
- 最終映像檔不含原始碼和建構工具

### 大小對比

| 方式 | 映像檔大小 |
|------|-----------|
| 單階段 (JDK) | ~600MB |
| 多階段 (JRE) | ~300MB |
| 多階段 (JRE Alpine) | ~200MB |

## Dockerfile 最佳實踐

### 1. 利用建構快取

Docker 會快取每一層，只有當該層或其上層有變動時才會重建。
將**不常變動的操作放在前面**：

```dockerfile
FROM eclipse-temurin:21-jdk AS builder
WORKDIR /app

# ✅ 先複製依賴定義（不常變動）
COPY pom.xml mvnw ./
COPY .mvn .mvn
RUN ./mvnw dependency:go-offline -B

# ✅ 再複製原始碼（經常變動）
COPY src ./src
RUN ./mvnw package -DskipTests -B
```

### 2. 使用 .dockerignore

建立 `.dockerignore` 避免不必要的檔案進入映像檔：

```
# .dockerignore
target/
.git/
.gitignore
.idea/
*.iml
*.md
docker-compose.yml
.env
```

### 3. 減少層數

```dockerfile
# ❌ 多個 RUN 指令 = 多個層
RUN apt-get update
RUN apt-get install -y curl
RUN apt-get clean

# ✅ 合併為一個 RUN 指令 = 一個層
RUN apt-get update && \
    apt-get install -y curl && \
    apt-get clean && \
    rm -rf /var/lib/apt/lists/*
```

### 4. 使用特定版本標籤

```dockerfile
# ❌ 避免使用 latest（可能導致不可預期的變化）
FROM eclipse-temurin:latest

# ✅ 使用特定版本
FROM eclipse-temurin:21-jre-alpine
```

### 5. 不要以 root 執行

```dockerfile
# 建立非 root 使用者
RUN addgroup --system appgroup && \
    adduser --system --ingroup appgroup appuser

# 切換使用者
USER appuser
```

### 6. 使用 HEALTHCHECK

```dockerfile
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1
```

## 建構映像檔

```bash
# 基本建構
docker build -t myapp .

# 指定 Dockerfile 路徑
docker build -f Dockerfile.prod -t myapp:prod .

# 指定 build arg
docker build --build-arg JAR_FILE=app.jar -t myapp .

# 不使用快取
docker build --no-cache -t myapp .

# 查看建構過程
docker build --progress=plain -t myapp .

# 多平台建構
docker buildx build --platform linux/amd64,linux/arm64 -t myapp .
```

## 範例檔案

請參考 `examples/01-basic-dockerfile/` 目錄中的範例。

## 實作練習

### 練習 1: 建構基本 Java 映像檔

1. 建立一個 `Hello.java` 檔案
2. 撰寫 Dockerfile 編譯並執行它
3. 建構映像檔並執行容器

### 練習 2: 多階段建構

1. 使用範例中的 Spring Boot 專案
2. 撰寫多階段 Dockerfile
3. 比較單階段和多階段的映像檔大小

### 練習 3: 最佳化建構快取

1. 修改 Java 原始碼，重新建構
2. 觀察哪些層使用了快取
3. 比較修改 `pom.xml` vs 修改原始碼的建構時間差異

---

[← 上一章：映像檔與容器](02-docker-image-container.md) | [下一章：Docker Compose →](04-docker-compose.md)
