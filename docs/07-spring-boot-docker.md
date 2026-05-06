# 第七章：Spring Boot 與 Docker

> **🎯 本章目標**：帶你從零開始，將一個 Spring Boot 3.x + Java 21 的專案完全容器化。這個專案同時使用了三種資料庫——PostgreSQL、MongoDB、Redis——模擬真實企業的多資料庫架構。即使你完全不懂 Docker，只要跟著本章一步一步做，你就能理解整個流程。

---

## 7.1 專案概述：我們要建什麼？

### 7.1.1 業務場景

想像你正在開發一個「使用者管理系統」。在真實的企業應用中，不同類型的資料會存放在不同的資料庫中，因為每種資料庫都有它擅長的事情：

| 資料庫 | 擅長的事情 | 在本專案中的用途 |
|--------|-----------|----------------|
| **PostgreSQL** | 結構化資料、關聯查詢、事務一致性 | 儲存使用者帳號資訊（帳號、信箱） |
| **MongoDB** | 彈性結構、大量寫入、文件型資料 | 儲存使用者的登入 Session 記錄 |
| **Redis** | 極速讀取、鍵值快取 | 快取使用者資料，減少資料庫查詢 |

### 7.1.2 系統架構圖

```
                    ┌─────────────────────────────────────────────┐
                    │             Docker Compose 環境              │
                    │                                             │
  使用者請求         │  ┌─────────────────────────────────┐        │
  (curl/瀏覽器)     │  │     Spring Boot 應用 (app)       │        │
 ──────────────────►│  │        Port 8080                 │        │
     HTTP           │  │                                  │        │
                    │  │  ┌────────────┐                  │        │
                    │  │  │ Controller │ ← REST API 入口   │        │
                    │  │  └─────┬──────┘                  │        │
                    │  │        │                          │        │
                    │  │  ┌─────▼──────┐                  │        │
                    │  │  │  Service   │ ← 商業邏輯        │        │
                    │  │  └──┬───┬──┬──┘                  │        │
                    │  │     │   │  │                      │        │
                    │  └─────┼───┼──┼──────────────────────┘        │
                    │        │   │  │                               │
                    │   ┌────▼┐ ┌▼──┴──┐ ┌────────┐                │
                    │   │PSQL│ │Mongo │ │ Redis  │                │
                    │   │5432│ │27017 │ │ 6379   │                │
                    │   └────┘ └──────┘ └────────┘                │
                    │                                             │
                    │         app-network (bridge)                │
                    └─────────────────────────────────────────────┘
```

這張圖告訴你幾件重要的事：

1. **所有東西都在 Docker 裡面**：應用程式和三個資料庫都是 Docker 容器
2. **容器之間透過網路溝通**：它們都連接到同一個叫做 `app-network` 的 Docker 網路
3. **只有應用程式的 8080 埠對外開放**：使用者只能透過 HTTP 請求存取應用程式
4. **資料庫的埠也可以對外開放**：方便開發時使用工具（如 pgAdmin、MongoDB Compass）連線檢視

### 7.1.3 API 端點一覽

我們的應用程式提供以下 REST API：

| HTTP 方法 | 路徑 | 功能 | 使用的資料庫 |
|-----------|------|------|------------|
| `GET` | `/api/users` | 取得所有使用者 | PostgreSQL |
| `GET` | `/api/users/{id}` | 取得單一使用者（有快取） | PostgreSQL + Redis |
| `POST` | `/api/users` | 建立新使用者 | PostgreSQL |
| `PUT` | `/api/users/{id}` | 更新使用者 | PostgreSQL + Redis |
| `DELETE` | `/api/users/{id}` | 刪除使用者 | PostgreSQL + MongoDB + Redis |
| `POST` | `/api/users/{userId}/sessions` | 建立登入 Session | MongoDB |
| `GET` | `/api/users/{userId}/sessions` | 取得使用者的所有 Session | MongoDB |
| `DELETE` | `/api/users/sessions/{sessionId}` | 刪除特定 Session | MongoDB |
| `GET` | `/actuator/health` | 健康檢查（Docker 使用） | 全部 |

### 7.1.4 技術堆疊

| 技術 | 版本 | 說明 |
|------|------|------|
| Java | 21 (LTS) | 長期支援版本，適合企業使用 |
| Spring Boot | 3.3.5 | Java 生態系最主流的框架 |
| Spring Data JPA | 自動管理 | 連接 PostgreSQL 的 ORM 框架 |
| Spring Data MongoDB | 自動管理 | 連接 MongoDB 的框架 |
| Spring Data Redis | 自動管理 | 連接 Redis 的快取框架 |
| Spring Boot Actuator | 自動管理 | 提供健康檢查端點 |
| Maven | 自帶 Wrapper | Java 專案的建構工具 |
| Docker | 最新版 | 容器化工具 |
| Docker Compose | 最新版 | 多容器編排工具 |

---

## 7.2 專案結構：每個檔案是什麼？

打開 `spring-boot-demo/` 資料夾，你會看到以下結構。我會解釋**每一個**檔案和資料夾的用途：

```
spring-boot-demo/
│
├── 📄 Dockerfile                ← Docker 映像檔的「建構說明書」
├── 📄 .dockerignore             ← 告訴 Docker 建構時要忽略哪些檔案
├── 📄 docker-compose.yml        ← 多容器應用的「編排設定檔」
├── 📄 pom.xml                   ← Maven 專案設定，定義所有依賴套件
├── 📄 mvnw                      ← Maven Wrapper（Linux/Mac 用的啟動腳本）
├── 📄 mvnw.cmd                  ← Maven Wrapper（Windows 用的啟動腳本）
├── 📁 .mvn/                     ← Maven Wrapper 的設定檔目錄
│
├── 📁 src/main/                 ← 主要程式碼目錄
│   ├── 📁 java/com/example/demo/           ← Java 原始碼根目錄
│   │   ├── 📄 DemoApplication.java          ← 應用程式啟動入口
│   │   ├── 📁 config/                       ← 設定類別
│   │   │   └── 📄 RedisConfig.java          ← Redis 快取設定
│   │   ├── 📁 controller/                   ← REST API 控制器
│   │   │   └── 📄 UserController.java       ← 使用者 API 端點
│   │   ├── 📁 model/                        ← 資料模型
│   │   │   ├── 📄 User.java                 ← PostgreSQL 資料表對應的實體
│   │   │   └── 📄 Session.java              ← MongoDB 集合對應的文件
│   │   ├── 📁 repository/                   ← 資料存取層
│   │   │   ├── 📄 UserRepository.java       ← PostgreSQL 查詢介面
│   │   │   └── 📄 SessionRepository.java    ← MongoDB 查詢介面
│   │   └── 📁 service/                      ← 商業邏輯層
│   │       └── 📄 UserService.java          ← 使用者相關的商業邏輯
│   │
│   └── 📁 resources/                        ← 資源檔案目錄
│       └── 📄 application.yml               ← Spring Boot 設定檔
│
└── 📁 .devcontainer/            ← VS Code Dev Container 設定（開發環境）
    ├── 📄 devcontainer.json     ← Dev Container 設定
    └── 📄 docker-compose.yml    ← Dev Container 用的 Docker Compose
```

### 為什麼要這樣分層？

這個專案遵循 Spring Boot 的**分層架構**模式：

```
使用者請求 → Controller（接收請求）→ Service（處理邏輯）→ Repository（存取資料）→ 資料庫
```

每一層只負責一件事：
- **Controller**：接收 HTTP 請求，回傳 HTTP 回應。不包含任何商業邏輯。
- **Service**：處理商業邏輯（例如「使用者名稱不能重複」）。不直接處理 HTTP。
- **Repository**：負責與資料庫溝通。不關心商業規則。
- **Model**：定義資料的形狀（有哪些欄位、什麼型別）。

這樣分層的好處是：如果未來要換資料庫，只需要改 Repository 層；如果要改商業規則，只需要改 Service 層。

---

## 7.3 pom.xml 逐行解析：專案的依賴清單

> **💡 什麼是 pom.xml？**  
> `pom.xml` 是 Maven（Java 的建構工具）的設定檔。它定義了這個專案需要哪些第三方套件（依賴），類似於 Node.js 的 `package.json` 或 Python 的 `requirements.txt`。

檔案路徑：`spring-boot-demo/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
```
> ⬆️ XML 檔案的標準宣告，告訴解析器這是 XML 格式、使用 UTF-8 編碼。

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
```
> ⬆️ Maven POM 的標準開頭。`modelVersion` 固定是 `4.0.0`，這是目前 Maven POM 的版本。你不需要改這些，每個 Maven 專案都一樣。

### 父專案（Parent）

```xml
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.5</version>
        <relativePath/>
    </parent>
```

> ⬆️ **這是最重要的部分之一。** 我們的專案繼承自 `spring-boot-starter-parent`。這就像是說「我要使用 Spring Boot 3.3.5 版的預設設定」。繼承之後，Spring Boot 會幫我們：
> - 自動管理所有依賴套件的版本（你不需要自己指定每個套件的版本號）
> - 設定預設的 Java 編譯選項
> - 設定預設的打包方式（打包成可執行的 JAR 檔）
> 
> `<relativePath/>` 設為空代表從 Maven 中央倉庫下載這個父專案，而不是從本地檔案系統找。

### 專案資訊

```xml
    <groupId>com.example</groupId>
    <artifactId>demo</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>Docker Tutorial Demo</name>
    <description>Spring Boot Docker Tutorial with PostgreSQL, MongoDB, and Redis</description>
```

| 欄位 | 值 | 說明 |
|------|---|------|
| `groupId` | `com.example` | 組織識別碼，通常是公司的反向域名 |
| `artifactId` | `demo` | 專案名稱，也是打包後的 JAR 檔名 |
| `version` | `0.0.1-SNAPSHOT` | 版本號。`SNAPSHOT` 表示開發中的版本 |
| `name` | `Docker Tutorial Demo` | 專案的人類可讀名稱 |
| `description` | `...` | 專案描述 |

### Java 版本

```xml
    <properties>
        <java.version>21</java.version>
    </properties>
```

> ⬆️ 指定使用 Java 21。這會讓 Maven 在編譯時使用 Java 21 的語法和特性。Java 21 是 LTS（長期支援）版本，是目前企業最推薦的版本。

### 依賴套件（Dependencies）

接下來是專案用到的所有第三方套件。每一個都有它的用途：

#### 1. Spring Web — 建立 REST API

```xml
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
```

> ⬆️ **用途**：讓你的應用程式能夠處理 HTTP 請求。包含了：
> - 內建的 Tomcat 伺服器（不需要額外安裝 Web 伺服器）
> - Spring MVC 框架（用來寫 `@GetMapping`、`@PostMapping` 等 API）
> - JSON 序列化/反序列化（自動把 Java 物件轉成 JSON）
> 
> 沒有指定 `<version>`，因為版本由父專案 `spring-boot-starter-parent` 統一管理。

#### 2. Spring Actuator — 健康檢查

```xml
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
```

> ⬆️ **用途**：提供應用程式的健康狀態端點（`/actuator/health`）。**這對 Docker 來說非常重要！**
> - Docker 可以定期呼叫這個端點來確認容器是否正常運行
> - 如果健康檢查失敗，Docker 會自動重啟容器
> - 還可以顯示每個資料庫的連線狀態

#### 3. Spring Data JPA + PostgreSQL — 關聯式資料庫

```xml
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>
```

> ⬆️ 這裡是**兩個**依賴搭配使用：
> - `spring-boot-starter-data-jpa`：JPA（Java Persistence API）框架，讓你用 Java 物件操作資料庫，不需要手寫 SQL
> - `postgresql`：PostgreSQL 的 JDBC 驅動程式，讓 Java 能連接到 PostgreSQL 資料庫
> 
> `<scope>runtime</scope>` 表示這個套件只在「執行時」需要，編譯時不需要。因為你的程式碼不會直接 `import` PostgreSQL 的類別。

#### 4. Spring Data MongoDB — 文件型資料庫

```xml
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-mongodb</artifactId>
        </dependency>
```

> ⬆️ **用途**：讓應用程式能連接 MongoDB 並操作文件資料。包含了：
> - MongoDB 的 Java 驅動程式
> - Spring Data MongoDB 框架（用 `@Document` 標記文件、用 `MongoRepository` 查詢）

#### 5. Spring Data Redis — 快取

```xml
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>
```

> ⬆️ **用途**：讓應用程式能連接 Redis 做快取。包含了：
> - Lettuce 客戶端（Redis 的 Java 連線庫）
> - Spring Cache 抽象層（用 `@Cacheable` 就能自動快取方法的回傳值）

#### 6. DevTools — 開發時熱更新

```xml
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-devtools</artifactId>
            <scope>runtime</scope>
            <optional>true</optional>
        </dependency>
```

> ⬆️ **用途**：開發時修改程式碼後自動重新載入應用程式。
> - `<scope>runtime</scope>`：只在開發執行時使用
> - `<optional>true</optional>`：不會被打包到最終的 JAR 檔中（正式環境不需要）

#### 7. Test — 測試框架

```xml
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
```

> ⬆️ **用途**：測試用的套件。`<scope>test</scope>` 表示只在測試時使用，不會被打包到正式應用中。

### 建構外掛

```xml
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
```

> ⬆️ **用途**：Spring Boot 的 Maven 外掛。它做了一件很重要的事——把你的應用程式打包成一個**可直接執行的 JAR 檔**（Fat JAR）。
> 
> 這個 JAR 檔包含了：
> - 你的應用程式碼
> - 所有依賴套件
> - 內建的 Tomcat 伺服器
> 
> 只要有 Java 環境，用 `java -jar app.jar` 就能啟動整個應用程式，不需要額外安裝任何東西。

---

## 7.4 Java 原始碼逐行解析

### 7.4.1 DemoApplication.java — 應用程式的啟動入口

檔案路徑：`src/main/java/com/example/demo/DemoApplication.java`

```java
package com.example.demo;
```
> ⬆️ **套件宣告**。Java 用套件（package）來組織程式碼，類似檔案系統的資料夾結構。`com.example.demo` 對應到 `com/example/demo/` 目錄。

```java
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
```
> ⬆️ **匯入**。引入需要使用的類別：
> - `SpringApplication`：用來啟動 Spring Boot 應用
> - `@SpringBootApplication`：標記這是 Spring Boot 應用的核心註解
> - `@EnableCaching`：啟用快取功能

```java
@SpringBootApplication
@EnableCaching
public class DemoApplication {
```
> ⬆️ 兩個重要的**註解**（Annotation）：
> - `@SpringBootApplication`：這一個註解其實等於三個註解的組合：
>   - `@Configuration`：這個類別是一個設定來源
>   - `@EnableAutoConfiguration`：啟用自動設定（Spring Boot 的核心功能，會根據你的依賴自動設定好一切）
>   - `@ComponentScan`：自動掃描這個套件及子套件下的所有元件（Controller、Service、Repository 等）
> - `@EnableCaching`：啟用 Spring 的快取機制。有了這個，`@Cacheable` 註解才會生效。

```java
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
```
> ⬆️ Java 程式的進入點。`SpringApplication.run()` 會啟動整個 Spring Boot 應用——啟動內建 Tomcat、連接資料庫、載入所有元件。

---

### 7.4.2 User.java — PostgreSQL 的資料模型

檔案路徑：`src/main/java/com/example/demo/model/User.java`

這個類別定義了「使用者」的資料結構，並告訴 JPA 如何將它對應到 PostgreSQL 的資料表。

```java
package com.example.demo.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
```
> ⬆️ 匯入 JPA 的相關註解。注意是 `jakarta.persistence`（Java EE 更名後的新套件名），不是舊的 `javax.persistence`。`Serializable` 是因為物件需要被 Redis 序列化存入快取。

```java
@Entity
@Table(name = "users")
public class User implements Serializable {
```
> ⬆️ 三個重要的宣告：
> - `@Entity`：告訴 JPA「這個類別代表資料庫中的一張表」
> - `@Table(name = "users")`：指定對應的資料表名稱為 `users`（如果不指定，預設會用類別名稱 `User`）
> - `implements Serializable`：讓這個物件可以被序列化。因為我們要用 Redis 快取 User 物件，Redis 需要把物件轉成位元組串才能儲存

```java
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
```
> ⬆️ 主鍵欄位：
> - `@Id`：標記此欄位為主鍵（Primary Key）
> - `@GeneratedValue(strategy = GenerationType.IDENTITY)`：主鍵由資料庫自動生成（PostgreSQL 的 `SERIAL` 型別），每新增一筆資料就自動加 1

```java
    @Column(nullable = false, unique = true, length = 50)
    private String username;
```
> ⬆️ 使用者名稱欄位的約束條件：
> - `nullable = false`：不允許為 NULL（必填）
> - `unique = true`：不允許重複（每個使用者名稱必須唯一）
> - `length = 50`：最大長度 50 個字元

```java
    @Column(nullable = false, length = 100)
    private String email;
```
> ⬆️ 信箱欄位：必填，最大 100 字元。

```java
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
```
> ⬆️ 時間戳記欄位。`name = "created_at"` 指定資料庫欄位名稱使用蛇形命名法（snake_case），而 Java 變數使用駝峰命名法（camelCase）。

```java
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
```
> ⬆️ **JPA 生命週期回呼**：
> - `@PrePersist`：在資料**首次存入**資料庫前自動執行，設定建立時間和更新時間
> - `@PreUpdate`：在資料**被更新**前自動執行，更新「更新時間」
> 
> 這樣你就不需要在每個存檔的地方手動設定時間了。

```java
    // Constructors
    public User() {}

    public User(String username, String email) {
        this.username = username;
        this.email = email;
    }
```
> ⬆️ 建構函式：
> - 無參數建構函式：JPA 必須有這個才能從資料庫反映射回 Java 物件
> - 含參數建構函式：方便程式碼中快速建立 User 物件

```java
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
```
> ⬆️ Java Bean 的標準 Getter/Setter 方法。Spring 會用這些方法來讀取和設定欄位值，也用它們把 Java 物件轉成 JSON。

> **📝 對應的 PostgreSQL 資料表結構**（JPA 會自動建立）：
> ```sql
> CREATE TABLE users (
>     id         BIGSERIAL PRIMARY KEY,
>     username   VARCHAR(50) NOT NULL UNIQUE,
>     email      VARCHAR(100) NOT NULL,
>     created_at TIMESTAMP,
>     updated_at TIMESTAMP
> );
> ```

---

### 7.4.3 Session.java — MongoDB 的資料模型

檔案路徑：`src/main/java/com/example/demo/model/Session.java`

這個類別定義了「登入 Session」的資料結構。與 `User.java` 不同的是，它對應的是 **MongoDB 的文件**，不是 PostgreSQL 的資料表。

```java
package com.example.demo.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
```
> ⬆️ 注意匯入的是 `org.springframework.data.mongodb` 的註解，不是 JPA 的。MongoDB 使用不同的一套註解系統。

```java
@Document(collection = "sessions")
public class Session {
```
> ⬆️ `@Document(collection = "sessions")` 告訴 Spring Data MongoDB：這個類別對應 MongoDB 中名為 `sessions` 的集合（Collection）。MongoDB 的「集合」類似 SQL 的「資料表」。

```java
    @Id
    private String id;
```
> ⬆️ MongoDB 文件的唯一識別碼。注意型別是 `String`（不是 `Long`），因為 MongoDB 使用 24 位的十六進位字串作為 `_id`（例如 `"507f1f77bcf86cd799439011"`）。

```java
    @Indexed
    private Long userId;
```
> ⬆️ `@Indexed`：在這個欄位上建立索引。因為我們會頻繁地用 `userId` 查詢某個使用者的所有 Session，加索引可以大幅提升查詢速度。

```java
    private String token;
    private String device;
    private String ipAddress;
    private LocalDateTime loginAt;
```
> ⬆️ Session 的相關資訊：
> - `token`：登入令牌（用 UUID 產生的隨機字串）
> - `device`：登入裝置（例如 "Chrome on Windows"）
> - `ipAddress`：登入時的 IP 位址
> - `loginAt`：登入時間

```java
    @Indexed(expireAfter = "0s")
    private LocalDateTime expiresAt;
```
> ⬆️ **MongoDB 的 TTL（Time To Live）索引**！這是一個很酷的功能：
> - `expireAfter = "0s"` 表示文件會在 `expiresAt` 指定的時間自動被 MongoDB 刪除
> - 在建構函式中，`expiresAt` 被設定為「當前時間 + 24 小時」
> - 也就是說，每個 Session 會在 24 小時後自動過期並被清除，不需要你手動清理

```java
    public Session(Long userId, String token, String device, String ipAddress) {
        this.userId = userId;
        this.token = token;
        this.device = device;
        this.ipAddress = ipAddress;
        this.loginAt = LocalDateTime.now();
        this.expiresAt = LocalDateTime.now().plusHours(24);
    }
```
> ⬆️ 建構函式自動設定 `loginAt` 為現在，`expiresAt` 為 24 小時後。

> **📝 對應的 MongoDB 文件結構**（JSON 格式）：
> ```json
> {
>   "_id": "507f1f77bcf86cd799439011",
>   "userId": 1,
>   "token": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
>   "device": "Chrome on Windows",
>   "ipAddress": "192.168.1.100",
>   "loginAt": "2024-01-15T10:30:00",
>   "expiresAt": "2024-01-16T10:30:00"
> }
> ```

---

### 7.4.4 UserRepository.java — PostgreSQL 查詢介面

檔案路徑：`src/main/java/com/example/demo/repository/UserRepository.java`

```java
package com.example.demo.repository;

import com.example.demo.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
```

```java
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
```
> ⬆️ **這就是 Spring Data 的魔法。**
> - `@Repository`：標記這是一個資料存取元件
> - `extends JpaRepository<User, Long>`：繼承 JpaRepository，泛型參數是 `<實體類別, 主鍵型別>`
> 
> 僅僅這一行，你就自動獲得了以下方法（完全不需要寫任何實作）：
> - `findAll()` — 查詢所有使用者
> - `findById(Long id)` — 根據 ID 查詢
> - `save(User user)` — 新增或更新
> - `deleteById(Long id)` — 根據 ID 刪除
> - `count()` — 計算總數
> - ...還有很多

```java
    Optional<User> findByUsername(String username);
```
> ⬆️ **Spring Data 的方法名查詢**。你只需要按照命名規則寫方法名，Spring Data 就會自動生成對應的 SQL 查詢：
> - `findBy` + `Username` → `SELECT * FROM users WHERE username = ?`
> - 回傳 `Optional<User>` 表示可能找到也可能沒找到

```java
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
```
> ⬆️ 同樣是方法名查詢：
> - `existsBy` + `Username` → `SELECT EXISTS(SELECT 1 FROM users WHERE username = ?)`
> - 回傳 `boolean`：存在則 `true`，不存在則 `false`
> - 用來在建立使用者前檢查是否有重複的使用者名稱或信箱

---

### 7.4.5 SessionRepository.java — MongoDB 查詢介面

檔案路徑：`src/main/java/com/example/demo/repository/SessionRepository.java`

```java
package com.example.demo.repository;

import com.example.demo.model.Session;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
```

```java
@Repository
public interface SessionRepository extends MongoRepository<Session, String> {
```
> ⬆️ 跟 `UserRepository` 很像，但繼承的是 `MongoRepository<Session, String>`：
> - `Session`：操作的文件類別
> - `String`：主鍵型別（MongoDB 的 `_id` 是字串）

```java
    List<Session> findByUserId(Long userId);
```
> ⬆️ 查詢某個使用者的所有 Session。Spring Data MongoDB 同樣支援方法名查詢。
> - `findBy` + `UserId` → MongoDB 查詢：`{ "userId": ? }`

```java
    void deleteByUserId(Long userId);
```
> ⬆️ 刪除某個使用者的所有 Session。當使用者被刪除時，他的所有 Session 也應該被清除。

---

### 7.4.6 UserService.java — 商業邏輯層

檔案路徑：`src/main/java/com/example/demo/service/UserService.java`

這是整個應用程式最核心的部分，它整合了三個資料庫的操作。

```java
package com.example.demo.service;

import com.example.demo.model.Session;
import com.example.demo.model.User;
import com.example.demo.repository.SessionRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
```

```java
@Service
public class UserService {
```
> ⬆️ `@Service` 標記這是一個服務層元件。Spring 會自動建立這個類別的實例，並注入到需要它的地方。

```java
    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;

    public UserService(UserRepository userRepository, SessionRepository sessionRepository) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
    }
```
> ⬆️ **建構函式注入**（Constructor Injection）。Spring 會自動找到 `UserRepository` 和 `SessionRepository` 的實例，注入到這個建構函式中。這是 Spring 推薦的依賴注入方式。

#### User 操作（使用 PostgreSQL + Redis）

```java
    @Cacheable(value = "users", key = "#id")
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }
```
> ⬆️ **Redis 快取的魔法！**
> - `@Cacheable(value = "users", key = "#id")`：
>   - 第一次呼叫時，從 PostgreSQL 查詢，然後把結果存入 Redis（快取名稱 `users`，鍵是使用者 ID）
>   - 之後的呼叫，直接從 Redis 返回，完全不查 PostgreSQL
>   - 快取有效期 10 分鐘（在 `RedisConfig.java` 中設定）
> 
> 想像一下：如果有 1000 個請求都在查同一個使用者，只有第 1 次會查資料庫，剩下 999 次都從 Redis 快取返回。這就是快取的威力。

```java
    public List<User> findAll() {
        return userRepository.findAll();
    }
```
> ⬆️ 查詢所有使用者。沒有加快取，因為使用者列表經常變動，快取的效益不大。

```java
    @Transactional
    @CacheEvict(value = "users", allEntries = true)
    public User createUser(String username, String email) {
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Username already exists: " + username);
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already exists: " + email);
        }
        return userRepository.save(new User(username, email));
    }
```
> ⬆️ 建立新使用者，包含以下邏輯：
> - `@Transactional`：整個方法在一個資料庫交易中執行。如果中途出錯，所有變更都會回滾
> - `@CacheEvict(value = "users", allEntries = true)`：建立新使用者後，清除所有使用者快取（因為列表變了）
> - 檢查使用者名稱和信箱是否已存在，存在就丟出例外
> - 檢查通過後，儲存到 PostgreSQL

```java
    @Transactional
    @CacheEvict(value = "users", key = "#id")
    public Optional<User> updateUser(Long id, String username, String email) {
        return userRepository.findById(id).map(user -> {
            if (username != null) user.setUsername(username);
            if (email != null) user.setEmail(email);
            return userRepository.save(user);
        });
    }
```
> ⬆️ 更新使用者。`@CacheEvict(key = "#id")` 只清除**這個使用者**的快取（因為只有這個使用者的資料變了）。`Optional.map()` 的意思是：如果找到使用者就更新並回傳，沒找到就回傳空。

```java
    @Transactional
    @CacheEvict(value = "users", key = "#id")
    public void deleteUser(Long id) {
        sessionRepository.deleteByUserId(id);  // 先刪 MongoDB 中的 Session
        userRepository.deleteById(id);          // 再刪 PostgreSQL 中的 User
    }
```
> ⬆️ 刪除使用者時，需要同時清理兩個資料庫：
> 1. 先從 MongoDB 刪除該使用者的所有 Session
> 2. 再從 PostgreSQL 刪除使用者本身
> 3. 同時清除 Redis 中的快取
> 
> 這展示了多資料庫架構中，需要注意**資料一致性**的問題。

#### Session 操作（使用 MongoDB）

```java
    public Session createSession(Long userId, String device, String ipAddress) {
        String token = UUID.randomUUID().toString();
        Session session = new Session(userId, token, device, ipAddress);
        return sessionRepository.save(session);
    }
```
> ⬆️ 建立新的登入 Session：
> - `UUID.randomUUID().toString()`：產生一個全球唯一的隨機令牌（例如 `"a1b2c3d4-e5f6-7890-abcd-ef1234567890"`）
> - 儲存到 MongoDB

```java
    public List<Session> getUserSessions(Long userId) {
        return sessionRepository.findByUserId(userId);
    }

    public void deleteSession(String sessionId) {
        sessionRepository.deleteById(sessionId);
    }
```
> ⬆️ 查詢和刪除 Session，都是直接操作 MongoDB。

---

### 7.4.7 UserController.java — REST API 控制器

檔案路徑：`src/main/java/com/example/demo/controller/UserController.java`

這是使用者直接互動的入口——接收 HTTP 請求，呼叫 Service 處理，然後回傳 HTTP 回應。

```java
package com.example.demo.controller;

import com.example.demo.model.Session;
import com.example.demo.model.User;
import com.example.demo.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
```

```java
@RestController
@RequestMapping("/api/users")
public class UserController {
```
> ⬆️ 兩個重要的註解：
> - `@RestController`：標記這是一個 REST 控制器，所有方法的回傳值都會自動轉成 JSON
> - `@RequestMapping("/api/users")`：這個控制器的所有路徑都以 `/api/users` 開頭

```java
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }
```
> ⬆️ 建構函式注入 `UserService`。Controller 只負責接收請求和回傳回應，所有邏輯都委託給 Service。

#### User CRUD 端點

```java
    @GetMapping
    public List<User> getAllUsers() {
        return userService.findAll();
    }
```
> ⬆️ `GET /api/users` → 回傳所有使用者的 JSON 陣列。

```java
    @GetMapping("/{id}")
    public ResponseEntity<User> getUser(@PathVariable Long id) {
        return userService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
```
> ⬆️ `GET /api/users/1` → 根據 ID 查詢使用者。
> - `@PathVariable Long id`：從 URL 路徑中取得 ID 值
> - 如果找到：回傳 200 OK + 使用者 JSON
> - 如果沒找到：回傳 404 Not Found

```java
    @PostMapping
    public ResponseEntity<?> createUser(@RequestBody Map<String, String> body) {
        try {
            String username = body.get("username");
            String email = body.get("email");

            if (username == null || email == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "username and email are required"));
            }

            User user = userService.createUser(username, email);
            return ResponseEntity.status(HttpStatus.CREATED).body(user);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }
```
> ⬆️ `POST /api/users` → 建立新使用者。
> - `@RequestBody Map<String, String> body`：從 HTTP 請求的 body 中讀取 JSON，轉成 Map
> - 驗證 `username` 和 `email` 不能為空
> - 成功：回傳 201 Created + 新使用者 JSON
> - 失敗（例如使用者名稱重複）：回傳 400 Bad Request + 錯誤訊息

```java
    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return userService.updateUser(id, body.get("username"), body.get("email"))
                .map(user -> ResponseEntity.ok((Object) user))
                .orElse(ResponseEntity.notFound().build());
    }
```
> ⬆️ `PUT /api/users/1` → 更新使用者。找到就更新並回傳 200，沒找到回傳 404。

```java
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
```
> ⬆️ `DELETE /api/users/1` → 刪除使用者。回傳 204 No Content（表示成功，但沒有回傳內容）。

#### Session 管理端點

```java
    @PostMapping("/{userId}/sessions")
    public ResponseEntity<Session> createSession(
            @PathVariable Long userId,
            @RequestBody Map<String, String> body) {
        String device = body.getOrDefault("device", "Unknown");
        String ipAddress = body.getOrDefault("ipAddress", "0.0.0.0");
        Session session = userService.createSession(userId, device, ipAddress);
        return ResponseEntity.status(HttpStatus.CREATED).body(session);
    }
```
> ⬆️ `POST /api/users/1/sessions` → 為使用者建立登入 Session。
> - `getOrDefault()`：如果沒有提供 device 或 ipAddress，使用預設值

```java
    @GetMapping("/{userId}/sessions")
    public List<Session> getUserSessions(@PathVariable Long userId) {
        return userService.getUserSessions(userId);
    }
```
> ⬆️ `GET /api/users/1/sessions` → 取得使用者的所有 Session。

```java
    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<Void> deleteSession(@PathVariable String sessionId) {
        userService.deleteSession(sessionId);
        return ResponseEntity.noContent().build();
    }
```
> ⬆️ `DELETE /api/users/sessions/507f1f77bcf86cd799439011` → 刪除特定 Session。

---

### 7.4.8 RedisConfig.java — Redis 快取設定

檔案路徑：`src/main/java/com/example/demo/config/RedisConfig.java`

這個類別設定 Redis 如何序列化和反序列化快取資料。

```java
package com.example.demo.config;

import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
```

```java
@Configuration
public class RedisConfig {
```
> ⬆️ `@Configuration` 標記這是一個設定類別。Spring 會在啟動時讀取這個類別中的 `@Bean` 方法。

#### RedisTemplate — 直接操作 Redis 的模板

```java
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.afterPropertiesSet();
        return template;
    }
```
> ⬆️ 設定 Redis 的資料序列化方式：
> - `@Bean`：告訴 Spring「這個方法的回傳值是一個元件，請管理它的生命週期」
> - `StringRedisSerializer`：Redis 的 Key 用純文字格式（方便在 Redis CLI 中閱讀）
> - `GenericJackson2JsonRedisSerializer`：Redis 的 Value 用 JSON 格式（方便除錯和可讀性）
> 
> 如果不做這個設定，Spring 預設會用 Java 的原生序列化（二進位格式），在 Redis CLI 中看到的會是亂碼。

#### CacheManager — 管理快取行為

```java
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeKeysWith(
                    RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(
                    RedisSerializationContext.SerializationPair
                        .fromSerializer(new GenericJackson2JsonRedisSerializer()))
                .disableCachingNullValues();

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(config)
                .build();
    }
```
> ⬆️ 設定 `@Cacheable` 註解的快取行為：
> - `entryTtl(Duration.ofMinutes(10))`：快取存活時間 10 分鐘。超過 10 分鐘後，Redis 會自動清除這筆快取，下次查詢時會重新從 PostgreSQL 讀取
> - `serializeKeysWith(...)`：快取的 Key 用字串格式
> - `serializeValuesWith(...)`：快取的 Value 用 JSON 格式
> - `disableCachingNullValues()`：不快取 null 值（如果查不到使用者，不要存一個空值到 Redis）

---

## 7.5 application.yml 逐行解析：應用程式設定

檔案路徑：`src/main/resources/application.yml`

> **💡 什麼是 application.yml？**  
> 這是 Spring Boot 的設定檔。Spring Boot 支援 `.properties` 和 `.yml` 兩種格式，`.yml` 用縮排表示層級，比較容易閱讀。

```yaml
server:
  port: 8080
```
> ⬆️ 應用程式監聽的 HTTP 埠。8080 是 Java Web 應用的慣例埠號。

```yaml
spring:
  application:
    name: docker-tutorial-demo
```
> ⬆️ 應用程式名稱，會出現在日誌和 Actuator 的資訊中。

### PostgreSQL 連線設定

```yaml
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:springboot_db}
    username: ${DB_USER:admin}
    password: ${DB_PASSWORD:secret123}
    driver-class-name: org.postgresql.Driver
```
> ⬆️ PostgreSQL 資料庫連線設定。**重點注意 `${DB_HOST:localhost}` 這個語法！**
> 
> 這是 Spring Boot 的**環境變數替換**語法：
> - `${DB_HOST:localhost}` 的意思是：「讀取環境變數 `DB_HOST` 的值，如果沒有設定就用 `localhost`」
> - 在本地開發時，環境變數通常沒有設定，所以用 `localhost`（連接本地資料庫）
> - 在 Docker 環境中，透過 `docker-compose.yml` 設定環境變數來覆蓋預設值
> 
> 這個設計讓**同一份設定檔**同時適用於本地開發和 Docker 環境。

```yaml
    hikari:
      connection-timeout: 30000
      maximum-pool-size: 10
      minimum-idle: 5
```
> ⬆️ **HikariCP 連線池設定**（Spring Boot 預設的資料庫連線池）：
> - `connection-timeout: 30000`：連線超時 30 秒。如果 30 秒內無法取得連線就報錯
> - `maximum-pool-size: 10`：最多同時保持 10 個資料庫連線
> - `minimum-idle: 5`：最少保持 5 個閒置連線，避免突然大量請求時需要等待建立新連線

### JPA 設定

```yaml
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        format_sql: true
```
> ⬆️ JPA/Hibernate 的設定：
> - `ddl-auto: update`：**啟動時自動更新資料表結構**。如果你新增了一個欄位，Hibernate 會自動在資料表中新增對應的欄位。適合開發階段使用（正式環境建議用 `none` 或 `validate`）
> - `show-sql: false`：不在日誌中顯示 SQL 語句（改成 `true` 可以看到每次執行的 SQL，方便除錯）
> - `dialect: PostgreSQLDialect`：告訴 Hibernate 使用 PostgreSQL 特有的 SQL 語法
> - `format_sql: true`：如果開啟 `show-sql`，SQL 語句會換行縮排，比較好看

### MongoDB 連線設定

```yaml
  data:
    mongodb:
      uri: mongodb://${MONGO_USER:admin}:${MONGO_PASSWORD:secret123}@${MONGO_HOST:localhost}:${MONGO_PORT:27017}/${MONGO_DB:springboot_db}?authSource=admin
```
> ⬆️ MongoDB 連線字串。同樣使用環境變數替換：
> - `mongodb://帳號:密碼@主機:埠號/資料庫名稱?authSource=admin`
> - `authSource=admin` 表示用 `admin` 資料庫來驗證使用者身分

### Redis 連線設定

```yaml
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:secret123}
      timeout: 2000ms
      lettuce:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 2
```
> ⬆️ Redis 連線設定：
> - `host`、`port`、`password`：Redis 伺服器的連線資訊
> - `timeout: 2000ms`：連線超時 2 秒
> - `lettuce.pool`：Lettuce 連線池設定
>   - `max-active: 8`：最多 8 個活躍連線
>   - `max-idle: 8`：最多 8 個閒置連線
>   - `min-idle: 2`：最少保持 2 個閒置連線

### 快取設定

```yaml
  cache:
    type: redis
    redis:
      time-to-live: 600000
      cache-null-values: false
```
> ⬆️ Spring Cache 的全域設定：
> - `type: redis`：使用 Redis 作為快取後端
> - `time-to-live: 600000`：快取存活時間 600000 毫秒 = 10 分鐘
> - `cache-null-values: false`：不快取 null 值

### Actuator 設定

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: always
```
> ⬆️ Spring Boot Actuator 的設定：
> - `include: health,info,metrics`：只開放健康檢查、應用資訊、指標這三個端點（基於安全考量，不要開放所有端點）
> - `show-details: always`：健康檢查結果會顯示每個元件的詳細狀態（例如 PostgreSQL 是否連線正常、Redis 是否可用）

### 日誌設定

```yaml
logging:
  level:
    com.example.demo: INFO
    org.springframework.data: WARN
```
> ⬆️ 日誌等級設定：
> - `com.example.demo: INFO`：我們自己的程式碼顯示 INFO 以上的日誌
> - `org.springframework.data: WARN`：Spring Data 框架只顯示 WARN 以上的日誌（減少不必要的日誌輸出）

---

## 7.6 Dockerfile 逐行解析：多階段建構

檔案路徑：`spring-boot-demo/Dockerfile`

> **💡 什麼是多階段建構（Multi-stage Build）？**  
> 想像你要寄一本書給朋友。你需要：
> 1. **第一階段**：在印刷工廠裡印書（需要印刷機、油墨、切紙機……很多大型設備）
> 2. **第二階段**：把印好的書放進信封寄出（只需要書和信封）
> 
> 多階段建構就是同樣的概念：
> 1. **建構階段**：安裝 JDK、Maven、下載依賴、編譯程式碼（映像檔很大，但只是暫時的）
> 2. **執行階段**：只保留編譯好的 JAR 檔和 JRE（映像檔很小，用來實際部署）

### 第一階段：建構階段（Builder）

```dockerfile
# ===== 建構階段 =====
FROM eclipse-temurin:21-jdk AS builder
```
> ⬆️ **選擇基礎映像檔**：
> - `eclipse-temurin:21-jdk`：Eclipse 基金會維護的 OpenJDK 發行版，包含完整的 JDK 21（Java Development Kit）
> - `AS builder`：給這個建構階段取名為 `builder`，後面的階段可以引用它
> 
> 為什麼選 Temurin？因為它是目前最主流的免費 OpenJDK 發行版，企業可以放心使用。

```dockerfile
WORKDIR /app
```
> ⬆️ 設定工作目錄為 `/app`。之後的所有 `COPY`、`RUN` 指令都會在 `/app` 目錄下執行。如果目錄不存在，Docker 會自動建立。

```dockerfile
# 複製 Maven Wrapper 和 pom.xml
COPY mvnw pom.xml ./
COPY .mvn .mvn
```
> ⬆️ **先只複製 Maven 設定檔**。為什麼不直接複製整個專案？這是一個重要的 Docker 快取優化技巧！
> 
> Docker 會對每一層做快取。如果 `pom.xml` 沒有改變，下一行的 `RUN ./mvnw dependency:go-offline` 就可以使用快取，不需要重新下載所有依賴（這通常需要好幾分鐘）。

```dockerfile
# 確保 mvnw 有執行權限
RUN chmod +x mvnw
```
> ⬆️ Maven Wrapper 是一個 shell 腳本，需要有執行權限。在 Windows 上開發的專案，檔案可能沒有 Linux 的執行權限，所以要手動加上。

```dockerfile
# 下載依賴（利用 Docker 快取層）
RUN ./mvnw dependency:go-offline -B
```
> ⬆️ **下載所有依賴套件到本地**：
> - `dependency:go-offline`：把所有依賴下載到本地，之後就不需要網路了
> - `-B`：Batch 模式（非互動模式），不會顯示進度條等不必要的輸出
> 
> 🔑 **快取層的威力**：只要 `pom.xml` 沒有改變（沒有新增或修改依賴），這一層就會被完全跳過。你修改 Java 程式碼時，Docker 重新建構只需要幾秒鐘，而不是等依賴下載的幾分鐘。

```dockerfile
# 複製原始碼
COPY src ./src
```
> ⬆️ 現在才複製程式碼。因為程式碼是最常改變的部分，放在後面可以最大化快取的利用。

```dockerfile
# 打包（跳過測試，加速建構）
RUN ./mvnw package -DskipTests -B
```
> ⬆️ 編譯並打包成 JAR 檔：
> - `package`：Maven 的打包指令，會把程式碼編譯、打包成 JAR 檔
> - `-DskipTests`：跳過測試（在 Docker 建構中跑測試太慢，通常在 CI/CD pipeline 的另一個步驟執行）
> - 打包後的 JAR 檔會在 `target/` 目錄中

### 第二階段：執行階段

```dockerfile
# ===== 執行階段 =====
FROM eclipse-temurin:21-jre
```
> ⬆️ **注意這裡用的是 `21-jre`，不是 `21-jdk`！**
> - JDK（Java Development Kit）：包含開發工具（編譯器等），約 400MB
> - JRE（Java Runtime Environment）：只包含執行環境，約 200MB
> 
> 因為我們只需要**執行** JAR 檔，不需要再編譯，所以用更小的 JRE 映像檔。

```dockerfile
WORKDIR /app
```
> ⬆️ 在新階段中設定工作目錄。

```dockerfile
# 從建構階段複製 JAR 檔
COPY --from=builder /app/target/*.jar app.jar
```
> ⬆️ **從 builder 階段複製建構產物！** 這就是多階段建構的核心：
> - `--from=builder`：從之前名為 `builder` 的階段中複製檔案
> - `/app/target/*.jar`：建構出來的 JAR 檔
> - `app.jar`：在執行階段中改名為 `app.jar`
> 
> builder 階段中的所有其他東西（JDK、Maven、原始碼、下載的依賴）都不會出現在最終映像檔中。

```dockerfile
# 建立非 root 使用者
RUN addgroup --system spring && adduser --system --ingroup spring spring
USER spring
```
> ⬆️ **安全最佳實踐：不要用 root 執行應用程式！**
> - `addgroup --system spring`：建立一個系統群組 `spring`
> - `adduser --system --ingroup spring spring`：建立一個系統使用者 `spring`，加入 `spring` 群組
> - `USER spring`：之後的所有指令都以 `spring` 使用者身分執行
> 
> 如果有人透過應用程式的漏洞入侵容器，他只有 `spring` 使用者的權限，而不是 root，這大大降低了安全風險。

```dockerfile
# 暴露端口
EXPOSE 8080
```
> ⬆️ 宣告容器使用 8080 埠。**這只是一個文件說明，不會實際開放埠。** 實際的埠映射在 `docker-compose.yml` 或 `docker run -p` 中設定。

```dockerfile
# JVM 調優參數
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC"
```
> ⬆️ 設定 JVM（Java 虛擬機）的記憶體參數：
> - `-Xms256m`：初始記憶體 256MB
> - `-Xmx512m`：最大記憶體 512MB
> - `-XX:+UseG1GC`：使用 G1 垃圾收集器（適合容器環境的記憶體管理策略）
> 
> 用 `ENV` 設定環境變數的好處是：可以在 `docker-compose.yml` 或 `docker run -e` 中覆蓋這些預設值。

```dockerfile
# 健康檢查
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1
```
> ⬆️ **Docker 健康檢查**。這告訴 Docker 如何判斷容器是否「健康」：
> - `--interval=30s`：每 30 秒檢查一次
> - `--timeout=3s`：每次檢查最多等 3 秒
> - `--start-period=40s`：容器啟動後等 40 秒才開始檢查（因為 Spring Boot 啟動需要時間）
> - `--retries=3`：連續 3 次失敗才標記為不健康
> - `CMD curl -f http://localhost:8080/actuator/health || exit 1`：用 curl 呼叫 Actuator 的健康檢查端點

```dockerfile
# 啟動應用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```
> ⬆️ 容器啟動時執行的指令：
> - 為什麼用 `sh -c` 而不是直接 `java ...`？因為我們需要展開 `$JAVA_OPTS` 環境變數。`ENTRYPOINT ["java", "$JAVA_OPTS", ...]` 不會展開環境變數，而 `sh -c "..."` 會。

### 映像檔大小比較

| 方式 | 映像檔大小 | 說明 |
|------|-----------|------|
| 不用多階段（包含 JDK + Maven） | ~800MB | 包含所有建構工具 |
| 多階段建構（只保留 JRE） | ~300MB | 只有執行環境 + JAR 檔 |

**多階段建構讓最終映像檔縮小了將近 60%！**

---

## 7.7 .dockerignore 逐行解析

檔案路徑：`spring-boot-demo/.dockerignore`

> **💡 什麼是 .dockerignore？**  
> 跟 `.gitignore` 的概念一樣。當你執行 `docker build` 時，Docker 會把當前目錄的所有檔案送給 Docker Engine（稱為「建構上下文」）。`.dockerignore` 告訴 Docker「這些檔案不需要送過去」。

```
target/
```
> ⬆️ Maven 的建構輸出目錄。裡面有編譯過的 .class 檔、打包好的 JAR 檔等。在 Docker 中我們會重新編譯，所以不需要這些。

```
.git/
```
> ⬆️ Git 的版本控制目錄，通常很大（包含所有歷史紀錄），但在 Docker 映像檔中完全用不到。

```
.gitignore
```
> ⬆️ Git 的忽略檔案設定，Docker 建構不需要。

```
.idea/
*.iml
```
> ⬆️ IntelliJ IDEA（Java IDE）的專案設定檔。只在你的開發電腦上有用。

```
*.md
```
> ⬆️ Markdown 文件檔案（如 README.md）。文件不是執行應用程式所需的。

```
docker-compose*.yml
```
> ⬆️ Docker Compose 設定檔。Compose 檔案是在容器**外部**使用的，容器內部不需要。

```
.env
```
> ⬆️ 環境變數檔案。通常包含敏感資訊（密碼、API 金鑰），**絕對不能**打包進映像檔中。

```
.devcontainer/
```
> ⬆️ VS Code Dev Container 的設定目錄，只在開發環境使用。

```
*.log
```
> ⬆️ 日誌檔案，不需要包含在映像檔中。

> **🔑 為什麼 .dockerignore 很重要？**
> 1. **加速建構**：減少傳送給 Docker Engine 的檔案量
> 2. **縮小映像檔**：不會把不必要的檔案包含進去
> 3. **安全性**：避免把 `.env`（包含密碼）或 `.git/`（包含歷史紀錄）打包進映像檔

---

## 7.8 docker-compose.yml 逐行解析：多容器編排

檔案路徑：`spring-boot-demo/docker-compose.yml`

> **💡 什麼是 Docker Compose？**  
> 我們的系統有 4 個容器（Spring Boot + PostgreSQL + MongoDB + Redis）。你可以一個一個用 `docker run` 啟動，但那非常麻煩。Docker Compose 讓你用**一個設定檔**定義所有容器，然後用**一個指令** `docker compose up` 一次全部啟動。

### Spring Boot 應用服務

```yaml
services:
```
> ⬆️ 所有要啟動的服務（容器）都定義在 `services` 底下。

```yaml
  app:
    build:
      context: .
      dockerfile: Dockerfile
```
> ⬆️ 定義一個叫做 `app` 的服務：
> - `build.context: .`：使用當前目錄作為建構上下文（Docker 會把這個目錄的檔案送給建構引擎）
> - `build.dockerfile: Dockerfile`：使用根目錄的 `Dockerfile` 來建構映像檔

```yaml
    container_name: spring-app
```
> ⬆️ 指定容器名稱。沒有這行的話，Docker Compose 會自動生成名稱（如 `spring-boot-demo-app-1`）。指定名稱方便你在 `docker logs spring-app` 等指令中使用。

```yaml
    ports:
      - "8080:8080"
```
> ⬆️ **埠映射**：`"主機埠:容器埠"`。把主機的 8080 埠轉發到容器的 8080 埠，這樣你在瀏覽器輸入 `http://localhost:8080` 就能存取容器中的應用。

```yaml
    environment:
      SPRING_PROFILES_ACTIVE: docker
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/springboot_db
      SPRING_DATASOURCE_USERNAME: admin
      SPRING_DATASOURCE_PASSWORD: secret123
      SPRING_DATA_MONGODB_URI: mongodb://admin:secret123@mongodb:27017/springboot_db?authSource=admin
      SPRING_DATA_REDIS_HOST: redis
      SPRING_DATA_REDIS_PORT: 6379
      SPRING_DATA_REDIS_PASSWORD: secret123
      JAVA_OPTS: "-Xms256m -Xmx512m"
```
> ⬆️ **環境變數** — 這是 Docker 設定的精髓！
> 
> Spring Boot 有一個強大的特性：**環境變數可以覆蓋 application.yml 中的設定**。規則是把 YAML 的 key 轉成大寫，並把 `.` 換成 `_`。例如：
> - `spring.datasource.url` → `SPRING_DATASOURCE_URL`
> - `spring.data.redis.host` → `SPRING_DATA_REDIS_HOST`
> 
> 重點注意資料庫的 host 名稱：
> - 本地開發用 `localhost`
> - Docker 環境用**服務名稱**（`postgres`、`mongodb`、`redis`）
> 
> 在 Docker Compose 的網路中，每個服務可以用**服務名稱**作為主機名互相連線，Docker 內建的 DNS 會自動解析。

```yaml
    depends_on:
      postgres:
        condition: service_healthy
      mongodb:
        condition: service_healthy
      redis:
        condition: service_healthy
```
> ⬆️ **啟動順序控制**。這告訴 Docker Compose：
> - `app` 服務依賴 `postgres`、`mongodb`、`redis`
> - 而且不只是等它們啟動，還要等到它們的**健康檢查通過**（`service_healthy`）
> 
> 這很重要！如果 PostgreSQL 還沒準備好接受連線，Spring Boot 啟動時就會連線失敗。

```yaml
    networks:
      - app-network
```
> ⬆️ 加入名為 `app-network` 的網路。所有需要互相溝通的容器都要在同一個網路中。

```yaml
    restart: unless-stopped
```
> ⬆️ **重啟策略**：容器意外停止時自動重啟，除非你手動執行 `docker compose stop`。可選的值：
> - `no`：不自動重啟
> - `always`：總是重啟（包括手動停止後系統重啟時）
> - `unless-stopped`：自動重啟，但如果你手動停止就不會重啟
> - `on-failure`：只在異常退出時重啟

### PostgreSQL 服務

```yaml
  postgres:
    image: postgres:16
    container_name: postgres-dev
```
> ⬆️ 使用 PostgreSQL 16 的官方映像檔。

```yaml
    environment:
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: secret123
      POSTGRES_DB: springboot_db
      TZ: Asia/Taipei
```
> ⬆️ PostgreSQL 的初始化設定：
> - `POSTGRES_USER`：建立的管理員帳號
> - `POSTGRES_PASSWORD`：管理員密碼
> - `POSTGRES_DB`：自動建立的資料庫名稱
> - `TZ: Asia/Taipei`：時區設為台灣時間
> 
> 這些環境變數是 PostgreSQL 官方映像檔定義的，第一次啟動時會自動建立使用者和資料庫。

```yaml
    ports:
      - "5432:5432"
```
> ⬆️ 把 PostgreSQL 的 5432 埠映射到主機。這樣你可以用 pgAdmin 或其他工具從主機直接連接資料庫來檢視資料。

```yaml
    volumes:
      - postgres-data:/var/lib/postgresql/data
```
> ⬆️ **持久化儲存**！把容器內的 `/var/lib/postgresql/data`（PostgreSQL 存放資料的目錄）掛載到一個 Docker Volume 中。
> 
> 沒有這行的話，容器刪除後所有資料都會消失。有了 Volume，即使你用 `docker compose down` 停止並刪除容器，下次啟動時資料還在。

```yaml
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d springboot_db"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
```
> ⬆️ **健康檢查**。使用 PostgreSQL 內建的 `pg_isready` 工具來檢查資料庫是否準備好接受連線：
> - 每 10 秒檢查一次
> - 每次最多等 5 秒
> - 連續 5 次失敗才標記為不健康
> - 容器啟動後等 30 秒才開始檢查

### MongoDB 服務

```yaml
  mongodb:
    image: mongo:7
    container_name: mongodb-dev
    environment:
      MONGO_INITDB_ROOT_USERNAME: admin
      MONGO_INITDB_ROOT_PASSWORD: secret123
      MONGO_INITDB_DATABASE: springboot_db
      TZ: Asia/Taipei
```
> ⬆️ MongoDB 7 的官方映像檔。環境變數會在第一次啟動時建立 root 使用者和初始資料庫。

```yaml
    volumes:
      - mongodb-data:/data/db
```
> ⬆️ MongoDB 的資料目錄是 `/data/db`，同樣掛載到 Volume 做持久化。

```yaml
    healthcheck:
      test: ["CMD", "mongosh", "--eval", "db.adminCommand('ping')"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
```
> ⬆️ 使用 `mongosh`（MongoDB Shell）執行 `ping` 指令來檢查 MongoDB 是否正常運行。

### Redis 服務

```yaml
  redis:
    image: redis:7-alpine
    container_name: redis-dev
```
> ⬆️ 使用 `redis:7-alpine`。Alpine 是一個超輕量的 Linux 發行版（約 5MB），讓 Redis 的映像檔非常小。

```yaml
    command: redis-server --requirepass secret123 --appendonly yes --maxmemory 256mb --maxmemory-policy allkeys-lru
```
> ⬆️ 自訂 Redis 啟動指令：
> - `--requirepass secret123`：設定密碼
> - `--appendonly yes`：啟用 AOF（Append Only File）持久化，把每個寫入操作都記錄到檔案
> - `--maxmemory 256mb`：最大記憶體使用量 256MB
> - `--maxmemory-policy allkeys-lru`：記憶體用滿時，刪除最近最少使用的 Key（LRU 演算法）

```yaml
    volumes:
      - redis-data:/data
```
> ⬆️ 持久化 Redis 的資料（AOF 檔案存在 `/data` 目錄）。

```yaml
    healthcheck:
      test: ["CMD", "redis-cli", "-a", "secret123", "ping"]
      interval: 10s
      timeout: 5s
      retries: 5
```
> ⬆️ 用 `redis-cli` 的 `PING` 指令檢查 Redis 是否正常。如果正常會回傳 `PONG`。

### Volumes 和 Networks

```yaml
volumes:
  postgres-data:
    driver: local
  mongodb-data:
    driver: local
  redis-data:
    driver: local
```
> ⬆️ 宣告三個 Docker Volume，使用本地驅動。Docker Volume 由 Docker 管理，存放在 Docker 的內部目錄中（在 Windows 上是 WSL2 的虛擬磁碟中）。

```yaml
networks:
  app-network:
    driver: bridge
```
> ⬆️ 宣告一個 bridge 類型的網路。Bridge 網路讓同一個網路中的容器可以互相用服務名稱連線，同時與主機網路隔離。

---

## 7.9 建構與執行：完整步驟

### 步驟 1：進入專案目錄

```bash
cd spring-boot-demo
```

### 步驟 2：建構並啟動所有服務

```bash
docker compose up -d --build
```
> - `up`：啟動所有服務
> - `-d`：在背景執行（detached mode）
> - `--build`：強制重新建構映像檔

預期輸出：
```
[+] Building 87.3s (14/14) FINISHED
 => [builder  1/7] FROM docker.io/library/eclipse-temurin:21-jdk          12.5s
 => [builder  2/7] WORKDIR /app                                            0.1s
 => [builder  3/7] COPY mvnw pom.xml ./                                    0.1s
 => [builder  4/7] COPY .mvn .mvn                                          0.0s
 => [builder  5/7] RUN chmod +x mvnw                                       0.3s
 => [builder  6/7] RUN ./mvnw dependency:go-offline -B                    45.2s
 => [builder  7/7] COPY src ./src                                          0.1s
 => [builder  8/7] RUN ./mvnw package -DskipTests -B                      18.7s
 => [stage-1  1/3] FROM docker.io/library/eclipse-temurin:21-jre           8.3s
 => [stage-1  2/3] COPY --from=builder /app/target/*.jar app.jar           0.1s
 => [stage-1  3/3] RUN addgroup --system spring && adduser ...             0.5s
 => exporting to image                                                     1.2s
[+] Running 5/5
 ✔ Network spring-boot-demo_app-network  Created                           0.1s
 ✔ Container redis-dev                   Started                           0.3s
 ✔ Container mongodb-dev                 Started                           0.3s
 ✔ Container postgres-dev                Started                           0.3s
 ✔ Container spring-app                  Started                           0.5s
```

> 💡 第一次建構會比較久（需要下載基礎映像檔和所有 Maven 依賴）。之後的建構如果只修改了 Java 程式碼，Docker 會使用快取，通常只需要 10~20 秒。

### 步驟 3：確認所有容器正在運行

```bash
docker compose ps
```

預期輸出：
```
NAME           IMAGE                         COMMAND                  SERVICE    STATUS                   PORTS
mongodb-dev    mongo:7                       "docker-entrypoint.s…"   mongodb    Up 42 seconds (healthy)  0.0.0.0:27017->27017/tcp
postgres-dev   postgres:16                   "docker-entrypoint.s…"   postgres   Up 42 seconds (healthy)  0.0.0.0:5432->5432/tcp
redis-dev      redis:7-alpine                "docker-entrypoint.s…"   redis      Up 42 seconds (healthy)  0.0.0.0:6379->6379/tcp
spring-app     spring-boot-demo-app          "sh -c 'java $JAVA_O…"  app        Up 30 seconds (healthy)  0.0.0.0:8080->8080/tcp
```

> ✅ 重點確認：所有容器的 STATUS 都應該是 `Up ... (healthy)`。如果看到 `(health: starting)`，等一下再檢查。

### 步驟 4：查看應用日誌

```bash
docker compose logs app
```

預期輸出（成功啟動的關鍵日誌）：
```
spring-app  |
spring-app  |   .   ____          _            __ _ _
spring-app  |  /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
spring-app  | ( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
spring-app  |  \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
spring-app  |   '  |____| .__|_| |_|_| |_\__, | / / / /
spring-app  |  =========|_|==============|___/=/_/_/_/
spring-app  |
spring-app  |  :: Spring Boot ::                (v3.3.5)
spring-app  |
spring-app  | 2024-01-15T10:30:00.123Z  INFO --- [main] com.example.demo.DemoApplication : Starting DemoApplication v0.0.1-SNAPSHOT using Java 21
spring-app  | 2024-01-15T10:30:05.456Z  INFO --- [main] o.s.b.w.embedded.tomcat.TomcatWebServer : Tomcat started on port 8080 (http)
spring-app  | 2024-01-15T10:30:05.789Z  INFO --- [main] com.example.demo.DemoApplication : Started DemoApplication in 5.234 seconds
```

> 看到 `Started DemoApplication in X.XXX seconds` 就表示啟動成功了！

### 步驟 5：檢查健康狀態

```bash
curl http://localhost:8080/actuator/health
```

預期輸出：
```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP",
      "details": {
        "database": "PostgreSQL",
        "validationQuery": "isValid()"
      }
    },
    "mongo": {
      "status": "UP",
      "details": {
        "version": "7.0.x"
      }
    },
    "redis": {
      "status": "UP",
      "details": {
        "version": "7.x.x"
      }
    },
    "diskSpace": {
      "status": "UP"
    },
    "ping": {
      "status": "UP"
    }
  }
}
```

> ✅ 每個元件（PostgreSQL、MongoDB、Redis）的狀態都應該是 `UP`。如果有任何一個是 `DOWN`，就需要檢查對應容器的日誌。

---

## 7.10 測試 API：完整的 curl 範例

### 測試 1：取得所有使用者（空的列表）

```bash
curl http://localhost:8080/api/users
```

預期輸出：
```json
[]
```

> 因為還沒有建立任何使用者，所以是空陣列。

### 測試 2：建立第一個使用者

```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d "{\"username\": \"docker_user\", \"email\": \"user@docker.com\"}"
```

預期輸出：
```json
{
  "id": 1,
  "username": "docker_user",
  "email": "user@docker.com",
  "createdAt": "2024-01-15T10:35:00.123",
  "updatedAt": "2024-01-15T10:35:00.123"
}
```

> 注意：`id` 是自動生成的，`createdAt` 和 `updatedAt` 會自動設定為當前時間。

### 測試 3：建立第二個使用者

```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d "{\"username\": \"java_dev\", \"email\": \"dev@java.com\"}"
```

預期輸出：
```json
{
  "id": 2,
  "username": "java_dev",
  "email": "dev@java.com",
  "createdAt": "2024-01-15T10:35:30.456",
  "updatedAt": "2024-01-15T10:35:30.456"
}
```

### 測試 4：取得所有使用者（現在有 2 個）

```bash
curl http://localhost:8080/api/users
```

預期輸出：
```json
[
  {
    "id": 1,
    "username": "docker_user",
    "email": "user@docker.com",
    "createdAt": "2024-01-15T10:35:00.123",
    "updatedAt": "2024-01-15T10:35:00.123"
  },
  {
    "id": 2,
    "username": "java_dev",
    "email": "dev@java.com",
    "createdAt": "2024-01-15T10:35:30.456",
    "updatedAt": "2024-01-15T10:35:30.456"
  }
]
```

### 測試 5：取得單一使用者（觸發 Redis 快取）

```bash
# 第一次查詢 — 從 PostgreSQL 讀取，並存入 Redis 快取
curl http://localhost:8080/api/users/1

# 第二次查詢 — 直接從 Redis 快取返回（速度更快）
curl http://localhost:8080/api/users/1
```

預期輸出（兩次一樣）：
```json
{
  "id": 1,
  "username": "docker_user",
  "email": "user@docker.com",
  "createdAt": "2024-01-15T10:35:00.123",
  "updatedAt": "2024-01-15T10:35:00.123"
}
```

> 💡 雖然回傳結果一樣，但第二次的速度會快很多，因為它跳過了 PostgreSQL 直接從 Redis 讀取。

### 測試 6：查詢不存在的使用者

```bash
curl -i http://localhost:8080/api/users/999
```

預期輸出：
```
HTTP/1.1 404
Content-Length: 0
```

> `-i` 參數會顯示 HTTP 標頭。404 表示找不到該使用者。

### 測試 7：嘗試建立重複的使用者名稱

```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d "{\"username\": \"docker_user\", \"email\": \"another@email.com\"}"
```

預期輸出：
```json
{
  "error": "Username already exists: docker_user"
}
```

> HTTP 狀態碼是 400 Bad Request。

### 測試 8：更新使用者

```bash
curl -X PUT http://localhost:8080/api/users/1 \
  -H "Content-Type: application/json" \
  -d "{\"email\": \"updated@docker.com\"}"
```

預期輸出：
```json
{
  "id": 1,
  "username": "docker_user",
  "email": "updated@docker.com",
  "createdAt": "2024-01-15T10:35:00.123",
  "updatedAt": "2024-01-15T10:40:15.789"
}
```

> 注意 `email` 已更新，`updatedAt` 也自動更新了。

### 測試 9：建立登入 Session（MongoDB）

```bash
curl -X POST http://localhost:8080/api/users/1/sessions \
  -H "Content-Type: application/json" \
  -d "{\"device\": \"Chrome on Windows\", \"ipAddress\": \"192.168.1.100\"}"
```

預期輸出：
```json
{
  "id": "65a5b3c4d2e1f0a8b9c7d6e5",
  "userId": 1,
  "token": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "device": "Chrome on Windows",
  "ipAddress": "192.168.1.100",
  "loginAt": "2024-01-15T10:45:00.123",
  "expiresAt": "2024-01-16T10:45:00.123"
}
```

> 注意 `id` 是 MongoDB 自動生成的 ObjectId（24 位十六進位字串），`token` 是 UUID，`expiresAt` 是 24 小時後。

### 測試 10：查看使用者的所有 Session

```bash
curl http://localhost:8080/api/users/1/sessions
```

預期輸出：
```json
[
  {
    "id": "65a5b3c4d2e1f0a8b9c7d6e5",
    "userId": 1,
    "token": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
    "device": "Chrome on Windows",
    "ipAddress": "192.168.1.100",
    "loginAt": "2024-01-15T10:45:00.123",
    "expiresAt": "2024-01-16T10:45:00.123"
  }
]
```

### 測試 11：刪除使用者（同時清理 MongoDB 和 Redis）

```bash
curl -X DELETE http://localhost:8080/api/users/1
```

預期輸出：
```
HTTP/1.1 204
```

> 204 No Content 表示刪除成功。此時：
> - PostgreSQL 中的 User 記錄已刪除
> - MongoDB 中該使用者的所有 Session 已刪除
> - Redis 中的快取已清除

驗證刪除效果：

```bash
# 確認使用者已被刪除
curl http://localhost:8080/api/users/1
# 預期回傳：404 Not Found

# 確認 Session 也被刪除了
curl http://localhost:8080/api/users/1/sessions
# 預期回傳：[]
```

---

## 7.11 開發工作流程：在 IDE 中開發

在日常開發中，你不需要每次都用 Docker 建構整個應用。更高效的方式是：

- **資料庫**用 Docker 跑（方便、不需要在本機安裝）
- **Spring Boot 應用**在 IDE 中跑（方便除錯、熱更新）

### 步驟 1：只啟動資料庫

```bash
cd spring-boot-demo

# 只啟動三個資料庫服務
docker compose up -d postgres mongodb redis
```

預期輸出：
```
[+] Running 4/4
 ✔ Network spring-boot-demo_app-network  Created    0.1s
 ✔ Container redis-dev                   Started    0.3s
 ✔ Container mongodb-dev                 Started    0.3s
 ✔ Container postgres-dev                Started    0.3s
```

### 步驟 2：確認資料庫已就緒

```bash
docker compose ps
```

預期輸出：
```
NAME           IMAGE            COMMAND                  SERVICE    STATUS                   PORTS
mongodb-dev    mongo:7          "docker-entrypoint.s…"   mongodb    Up 15 seconds (healthy)  0.0.0.0:27017->27017/tcp
postgres-dev   postgres:16      "docker-entrypoint.s…"   postgres   Up 15 seconds (healthy)  0.0.0.0:5432->5432/tcp
redis-dev      redis:7-alpine   "docker-entrypoint.s…"   redis      Up 15 seconds (healthy)  0.0.0.0:6379->6379/tcp
```

> 等到 STATUS 都顯示 `(healthy)` 才能進行下一步。

### 步驟 3：在 IDE 中啟動 Spring Boot

因為 `application.yml` 的預設值已經設定為連接 `localhost`，所以直接啟動就會連上 Docker 中的資料庫：

```bash
# 用 Maven Wrapper 啟動（如果不用 IDE 的話）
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

 :: Spring Boot ::                (v3.3.5)

2024-01-15T10:30:05.789Z  INFO --- [main] com.example.demo.DemoApplication : Started DemoApplication in 3.456 seconds
```

> 這種方式的好處：
> - **修改程式碼後立即生效**（DevTools 會自動重新載入）
> - **可以設定中斷點除錯**
> - **IDE 的程式碼提示和自動完成**都能正常使用

### 步驟 4：開發完成後的流程

```bash
# 1. 在 IDE 中停止 Spring Boot（Ctrl+C 或按停止按鈕）

# 2. 用 Docker 建構並測試完整環境
docker compose up -d --build

# 3. 測試所有 API
curl http://localhost:8080/api/users

# 4. 確認一切正常後，停止服務
docker compose down
```

### 開發 vs Docker 環境的差異

| 項目 | 本地開發 | Docker 環境 |
|------|---------|------------|
| Spring Boot | 在 IDE 中執行 | 在容器中執行 |
| PostgreSQL 地址 | `localhost:5432` | `postgres:5432` |
| MongoDB 地址 | `localhost:27017` | `mongodb:27017` |
| Redis 地址 | `localhost:6379` | `redis:6379` |
| 設定覆蓋方式 | 使用 `application.yml` 預設值 | 用 `docker-compose.yml` 的環境變數覆蓋 |
| 適合的階段 | 日常開發、除錯 | 整合測試、部署 |

---

## 7.12 實作練習

### 練習 1：建構與啟動（基礎）

1. 進入 `spring-boot-demo/` 目錄
2. 執行 `docker compose up -d --build` 啟動完整環境
3. 用 `docker compose ps` 確認所有容器狀態為 healthy
4. 用 `curl http://localhost:8080/actuator/health` 確認所有資料庫連線正常

### 練習 2：完整 API 測試（基礎）

使用 curl 完成以下操作，並觀察每一步的回傳結果：

1. 建立 3 個不同的使用者
2. 查詢所有使用者，確認有 3 筆
3. 根據 ID 查詢特定使用者
4. 更新某個使用者的信箱
5. 為某個使用者建立 2 個 Session
6. 查詢該使用者的所有 Session，確認有 2 筆
7. 刪除其中一個 Session
8. 刪除該使用者，確認 Session 也被清除了

### 練習 3：觀察 Docker 快取（進階）

1. 修改 `UserController.java` 中的某個回應訊息
2. 重新建構：`docker compose up -d --build`
3. 觀察建構輸出，注意哪些步驟顯示 `CACHED`，哪些重新執行了
4. 比較一下建構時間和第一次建構的差異

### 練習 4：觀察資料持久化（進階）

1. 建立一些使用者資料
2. 停止所有容器：`docker compose down`（注意**不要**加 `-v`）
3. 重新啟動：`docker compose up -d`
4. 查詢使用者，確認資料還在
5. 停止並刪除 Volume：`docker compose down -v`
6. 重新啟動：`docker compose up -d`
7. 查詢使用者，確認資料已清除（因為 Volume 被刪除了）

### 練習 5：開發工作流（進階）

1. 只啟動資料庫：`docker compose up -d postgres mongodb redis`
2. 用 `./mvnw spring-boot:run` 或 IDE 啟動 Spring Boot
3. 測試 API 正常運作
4. 修改 Java 程式碼（例如在 `getAllUsers` 加入日誌），觀察 DevTools 自動重載
5. 停止 Spring Boot，完整建構一次 Docker 映像檔

---

[← 上一章：NoSQL 資料庫](06-nosql-database.md) | [下一章：多容器應用整合 →](08-multi-container.md)
