# 第六章：NoSQL 資料庫 - MongoDB & Redis

> 💡 **本章目標**：學會使用 Docker 運行 MongoDB 和 Redis，理解它們與傳統 SQL 資料庫的差異，並掌握資料持久化、備份還原、管理介面等實務技能。

---

## 第一部分：MongoDB

### 1.1 什麼是 MongoDB？為什麼需要 NoSQL？

#### 先從你熟悉的東西開始

在上一章，我們學了 PostgreSQL —— 一個 SQL（關聯式）資料庫。SQL 資料庫像是一個**嚴格的 Excel 試算表**：

- 每張表都有固定的欄位（姓名、年齡、Email）
- 每一列都必須遵守同樣的結構
- 想加一個新欄位？整張表的每一列都會受影響

```
SQL 資料庫（PostgreSQL）像是這樣：
┌────────────────────────────────────────────┐
│  users 表                                   │
├──────┬──────────┬─────┬──────────────────┤
│  id  │   name   │ age │      email       │
├──────┼──────────┼─────┼──────────────────┤
│  1   │  Alice   │  28 │ alice@mail.com   │
│  2   │  Bob     │  35 │ bob@mail.com     │
│  3   │  Carol   │  ?? │ carol@mail.com   │  ← 如果不知道年齡，也得放 NULL
└──────┴──────────┴─────┴──────────────────┘
```

#### MongoDB 不一樣

MongoDB 是一個 **文件型（Document）NoSQL 資料庫**。它像是一個**收納各種文件的檔案櫃**：

- 每份文件可以有不同的結構
- 用 JSON 格式儲存資料
- 不需要事先定義「表格長什麼樣子」

```
MongoDB 像是這樣（每份文件可以不同）：
┌────────────────────────────────────────┐
│  users 集合 (Collection)                │
│                                        │
│  文件 1: {                              │
│    "name": "Alice",                    │
│    "age": 28,                          │
│    "email": "alice@mail.com",          │
│    "hobbies": ["reading", "coding"]    │  ← 可以有陣列！
│  }                                     │
│                                        │
│  文件 2: {                              │
│    "name": "Bob",                      │
│    "age": 35,                          │
│    "email": "bob@mail.com",            │
│    "address": {                        │  ← 可以有巢狀物件！
│      "city": "Taipei",                 │
│      "zip": "100"                      │
│    }                                   │
│  }                                     │
│                                        │
│  文件 3: {                              │
│    "name": "Carol",                    │  ← 沒有 age 也沒關係！
│    "email": "carol@mail.com",          │
│    "phone": "0912-345-678"             │  ← 別人沒有的欄位也 OK！
│  }                                     │
└────────────────────────────────────────┘
```

#### 真實世界的比喻

| 情境 | SQL 資料庫 | MongoDB |
|------|-----------|---------|
| 比喻 | 像圖書館的目錄卡片，每張卡片格式固定 | 像一個大資料夾，裡面放各種格式的文件 |
| 結構 | 嚴格固定（Schema） | 彈性自由（Schema-less） |
| 擅長 | 銀行帳戶、訂單系統（需要強一致性） | 產品目錄、日誌、社群貼文（結構多變） |
| 查詢 | SQL 語法（SELECT * FROM ...） | JSON 風格查詢（db.collection.find(...)） |

#### 術語對照

| SQL（PostgreSQL） | MongoDB | 說明 |
|-------------------|---------|------|
| Database | Database | 資料庫（一樣！） |
| Table（表） | Collection（集合） | 存放資料的地方 |
| Row（列） | Document（文件） | 一筆資料 |
| Column（欄） | Field（欄位） | 資料的屬性 |
| PRIMARY KEY | _id | 唯一識別碼 |

#### 什麼時候該用 MongoDB？

✅ **適合用 MongoDB 的場景**：
- **產品目錄**：每個產品可能有不同的屬性（衣服有尺寸、電子產品有規格）
- **使用者活動日誌**：每次操作的內容都不一樣
- **內容管理系統**（CMS）：文章、頁面的結構可能各異
- **IoT 資料**：不同感測器送出不同格式的資料
- **Session 管理**：存放使用者登入狀態

❌ **不適合的場景**：
- 銀行轉帳（需要嚴格的交易一致性）
- 複雜的多表關聯查詢

---

### 1.2 用 Docker 啟動 MongoDB（手把手教學）

#### 第一步：拉取 MongoDB 映像檔

```bash
docker pull mongo:7
```

**預期輸出**：
```
7: Pulling from library/mongo
6414378b6477: Pull complete
...
Digest: sha256:xxxxxxxxxxxxxxxxxxxx
Status: Downloaded newer image for mongo:7
docker.io/library/mongo:7
```

#### 第二步：啟動一個最簡單的 MongoDB 容器

先從最簡單的開始，不加任何密碼：

```bash
docker run -d --name mongo-test -p 27017:27017 mongo:7
```

**預期輸出**：
```
a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6q7r8s9t0u1v2w3x4y5z6a7b8c9d0e1f2
```

> 💡 **提醒**：這是容器的完整 ID，代表啟動成功。

#### 第三步：確認容器正在運行

```bash
docker ps --filter name=mongo-test
```

**預期輸出**：
```
CONTAINER ID   IMAGE     COMMAND                  CREATED         STATUS         PORTS                      NAMES
a1b2c3d4e5f6   mongo:7   "docker-entrypoint.s…"   5 seconds ago   Up 4 seconds   0.0.0.0:27017->27017/tcp   mongo-test
```

#### 第四步：清除測試容器

```bash
docker rm -f mongo-test
```

#### 第五步：用正式的方式啟動（含帳號密碼）

```bash
docker run -d ^
  --name mongodb-dev ^
  -e MONGO_INITDB_ROOT_USERNAME=admin ^
  -e MONGO_INITDB_ROOT_PASSWORD=secret123 ^
  -e MONGO_INITDB_DATABASE=springboot_db ^
  -p 27017:27017 ^
  -v mongodb-data:/data/db ^
  mongo:7
```

> 📝 **Windows 說明**：在 Windows 的 CMD 中，使用 `^` 來換行。在 PowerShell 中，使用 `` ` ``。在 Linux/macOS 中，使用 `\`。

**預期輸出**：
```
f8e7d6c5b4a3928170615243a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d0e1f2a3b4
```

#### 環境變數說明

| 環境變數 | 說明 | 範例值 |
|----------|------|--------|
| `MONGO_INITDB_ROOT_USERNAME` | 管理員帳號 | `admin` |
| `MONGO_INITDB_ROOT_PASSWORD` | 管理員密碼 | `secret123` |
| `MONGO_INITDB_DATABASE` | 初始化時建立的資料庫名稱 | `springboot_db` |

#### 第六步：查看容器日誌，確認啟動正常

```bash
docker logs mongodb-dev --tail 10
```

**預期輸出**（最後幾行）：
```
{"t":{"$date":"..."},"s":"I","c":"NETWORK","id":23015,"ctx":"listener","msg":"Listening on","attr":{"address":"0.0.0.0"}}
{"t":{"$date":"..."},"s":"I","c":"NETWORK","id":23016,"ctx":"listener","msg":"Waiting for connections","attr":{"port":27017,"ssl":"off"}}
```

> 看到 `Waiting for connections` 就代表 MongoDB 已經準備好接受連線了！

---

### 1.3 資料持久化（Volume）

#### 為什麼需要 Volume？

想像一下：

> 你在 MongoDB 裡存了 10,000 筆客戶資料。隔天你升級了 MongoDB 版本，需要重新建立容器。
> 如果沒有 Volume，**所有資料都會消失**！😱

MongoDB 的資料存放在容器內的 `/data/db` 目錄。用 Volume 把這個目錄「掛載」出來，資料就不會因為容器被刪除而消失。

```
沒有 Volume 的情況：
┌─────────────────────────┐
│  MongoDB 容器             │
│  ┌───────────────────┐  │
│  │  /data/db          │  │   ← 資料在容器裡面
│  │  （所有文件資料）    │  │   ← 容器刪除 = 資料消失 💀
│  └───────────────────┘  │
└─────────────────────────┘

有 Volume 的情況：
┌─────────────────────────┐     ┌──────────────────────┐
│  MongoDB 容器             │     │  Volume: mongodb-data │
│  ┌───────────────────┐  │     │                      │
│  │  /data/db ─────────┼──┼────▶  （所有文件資料）     │
│  │                    │  │     │  容器刪除也不怕！ ✅   │
│  └───────────────────┘  │     └──────────────────────┘
└─────────────────────────┘
```

#### 兩種 Volume 方式

**方法一：Named Volume（推薦用於正式環境）**

```bash
docker run -d --name mongodb-dev -v mongodb-data:/data/db mongo:7
```

- 由 Docker 管理，不需要知道實際存在哪
- 效能好，跨平台一致

**方法二：Bind Mount（開發時方便檢查）**

```bash
docker run -d --name mongodb-dev -v ./my-mongo-data:/data/db mongo:7
```

- 資料直接存在你電腦上的 `./my-mongo-data` 資料夾
- 方便查看檔案，但 Windows/macOS 效能較差

#### 驗證 Volume 有效

```bash
# 1. 確認容器正在運行
docker ps --filter name=mongodb-dev

# 2. 進入 mongosh 插入資料
docker exec -it mongodb-dev mongosh -u admin -p secret123 --authenticationDatabase admin --eval "
  db.getSiblingDB('testdb').testcol.insertOne({msg: 'Volume 測試'});
  print('插入成功！');
"

# 3. 刪除容器
docker rm -f mongodb-dev

# 4. 用同樣的 Volume 重新啟動
docker run -d --name mongodb-dev ^
  -e MONGO_INITDB_ROOT_USERNAME=admin ^
  -e MONGO_INITDB_ROOT_PASSWORD=secret123 ^
  -p 27017:27017 ^
  -v mongodb-data:/data/db ^
  mongo:7

# 5. 確認資料還在！
docker exec -it mongodb-dev mongosh -u admin -p secret123 --authenticationDatabase admin --eval "
  var result = db.getSiblingDB('testdb').testcol.findOne({msg: 'Volume 測試'});
  print('找到資料：' + JSON.stringify(result));
"
```

**預期輸出**：
```
找到資料：{"_id":{"$oid":"..."},"msg":"Volume 測試"}
```

> ✅ 資料在容器重建後依然存在，Volume 運作正常！

---

### 1.4 初始化腳本（Init Scripts）

#### 什麼是初始化腳本？

想像你開了一家新餐廳，開張第一天需要：
1. 準備好菜單分類（建立 Collection）
2. 先放幾道招牌菜（插入初始資料）
3. 設定好點菜系統的索引（建立索引）

MongoDB 的初始化腳本就是在**容器第一次啟動時**自動執行的 JavaScript 檔案。

#### 運作原理

```
放在這個資料夾裡的 .js 或 .sh 檔案：
/docker-entrypoint-initdb.d/

Docker 會在容器首次啟動時，按照檔名字母順序自動執行它們。
（只有第一次！之後重啟不會再執行）
```

> ⚠️ **重要**：初始化腳本只在**資料目錄為空時**才會執行。如果你已經有 Volume 裡面有舊資料，腳本不會再次執行。

#### 建立初始化腳本

建立一個 `mongo-init` 資料夾，然後在裡面放腳本：

**檔案 `mongo-init/01-create-collections.js`**：

```javascript
// 切換到我們的應用程式資料庫
// （MONGO_INITDB_DATABASE 只會在 admin 庫執行，所以需要手動切換）
db = db.getSiblingDB('springboot_db');

// ===== 建立 products 集合 =====
db.createCollection('products');
print('✅ products 集合建立完成');

// 建立索引（讓查詢更快）
db.products.createIndex({ "category": 1 });
db.products.createIndex({ "name": "text" });  // 全文搜尋索引
print('✅ products 索引建立完成');

// 插入範例資料
db.products.insertMany([
  {
    name: "MacBook Pro 14",
    category: "electronics",
    price: 59900,
    specs: {
      cpu: "M3 Pro",
      ram: "18GB",
      storage: "512GB SSD"
    },
    tags: ["laptop", "apple", "professional"],
    inStock: true,
    createdAt: new Date()
  },
  {
    name: "Kindle Paperwhite",
    category: "electronics",
    price: 4490,
    specs: {
      screen: "6.8 inch",
      storage: "16GB"
    },
    tags: ["ebook", "reading"],
    inStock: true,
    createdAt: new Date()
  },
  {
    name: "Docker 實戰指南",
    category: "books",
    price: 580,
    author: "王大明",
    isbn: "978-986-123-456-7",
    pages: 420,
    inStock: false,
    createdAt: new Date()
  }
]);
print('✅ 已插入 3 筆範例產品資料');
```

**檔案 `mongo-init/02-create-users-collection.js`**：

```javascript
db = db.getSiblingDB('springboot_db');

// ===== 建立 sessions 集合（帶 TTL 索引） =====
db.createCollection('sessions');

// TTL 索引：文件到期後自動刪除（非常適合 Session！）
db.sessions.createIndex({ "expiresAt": 1 }, { expireAfterSeconds: 0 });
db.sessions.createIndex({ "userId": 1 });

db.sessions.insertMany([
  {
    userId: "user-001",
    token: "abc123def456",
    device: "Chrome/Windows",
    loginAt: new Date(),
    expiresAt: new Date(Date.now() + 86400000)  // 24 小時後過期
  },
  {
    userId: "user-002",
    token: "ghi789jkl012",
    device: "Safari/macOS",
    loginAt: new Date(),
    expiresAt: new Date(Date.now() + 86400000)
  }
]);

print('✅ sessions 集合與 TTL 索引建立完成');
print('✅ MongoDB 初始化全部完成！');
```

#### 如何使用初始化腳本

在 `docker run` 中掛載資料夾：

```bash
docker run -d ^
  --name mongodb-dev ^
  -e MONGO_INITDB_ROOT_USERNAME=admin ^
  -e MONGO_INITDB_ROOT_PASSWORD=secret123 ^
  -e MONGO_INITDB_DATABASE=springboot_db ^
  -p 27017:27017 ^
  -v mongodb-data:/data/db ^
  -v ./mongo-init:/docker-entrypoint-initdb.d ^
  mongo:7
```

#### 驗證初始化腳本是否執行

```bash
docker logs mongodb-dev 2>&1 | findstr "✅"
```

**預期輸出**：
```
✅ products 集合建立完成
✅ products 索引建立完成
✅ 已插入 3 筆範例產品資料
✅ sessions 集合與 TTL 索引建立完成
✅ MongoDB 初始化全部完成！
```

> 💡 **小技巧**：如果腳本沒有執行，通常是因為 Volume 裡已經有舊資料。解決方法：先刪除 Volume（`docker volume rm mongodb-data`），再重新啟動容器。

---

### 1.5 mongosh 操作 —— CRUD 完整範例

`mongosh` 是 MongoDB 的互動式命令列工具（類似 PostgreSQL 的 `psql`）。

#### 進入 mongosh

```bash
docker exec -it mongodb-dev mongosh -u admin -p secret123 --authenticationDatabase admin
```

**預期輸出**：
```
Current Mongosh Log ID: 65a1b2c3d4e5f6a7b8c9d0e1
Connecting to:          mongodb://<credentials>@127.0.0.1:27017/?directConnection=true&serverSelectionTimeoutMS=2000&authSource=admin
Using MongoDB:          7.0.x
Using Mongosh:          2.x.x

test>
```

#### 切換資料庫

```javascript
use springboot_db
```

**預期輸出**：
```
switched to db springboot_db
springboot_db>
```

#### 查看所有集合

```javascript
show collections
```

**預期輸出**：
```
products
sessions
```

#### CREATE（新增）

**插入一筆文件**：
```javascript
db.products.insertOne({
  name: "AirPods Pro",
  category: "electronics",
  price: 7490,
  specs: { type: "earbuds", anc: true },
  tags: ["apple", "audio"],
  inStock: true,
  createdAt: new Date()
})
```

**預期輸出**：
```
{
  acknowledged: true,
  insertedId: ObjectId('65a1b2c3d4e5f6a7b8c9d0e2')
}
```

**插入多筆文件**：
```javascript
db.products.insertMany([
  {
    name: "Mechanical Keyboard",
    category: "peripherals",
    price: 3200,
    specs: { switches: "Cherry MX Blue", layout: "TKL" },
    tags: ["keyboard", "gaming"],
    inStock: true,
    createdAt: new Date()
  },
  {
    name: "USB-C Hub",
    category: "peripherals",
    price: 1290,
    specs: { ports: 7, hdmi: true },
    tags: ["usb", "adapter"],
    inStock: true,
    createdAt: new Date()
  }
])
```

**預期輸出**：
```
{
  acknowledged: true,
  insertedIds: {
    '0': ObjectId('65a1b2c3d4e5f6a7b8c9d0e3'),
    '1': ObjectId('65a1b2c3d4e5f6a7b8c9d0e4')
  }
}
```

#### READ（查詢）

**查詢所有文件**：
```javascript
db.products.find()
```

**預期輸出**（部分）：
```
[
  {
    _id: ObjectId('65a1b2c3d4e5f6a7b8c9d0e1'),
    name: 'MacBook Pro 14',
    category: 'electronics',
    price: 59900,
    ...
  },
  {
    _id: ObjectId('65a1b2c3d4e5f6a7b8c9d0e2'),
    name: 'Kindle Paperwhite',
    ...
  },
  ...
]
```

**條件查詢**：
```javascript
// 查詢 electronics 類別的產品
db.products.find({ category: "electronics" })

// 查詢價格大於 5000 的產品
db.products.find({ price: { $gt: 5000 } })

// 查詢有貨且價格在 1000-5000 之間的產品
db.products.find({
  inStock: true,
  price: { $gte: 1000, $lte: 5000 }
})
```

**只顯示特定欄位**（投影）：
```javascript
// 只顯示 name 和 price（_id 預設會顯示）
db.products.find({}, { name: 1, price: 1 })
```

**預期輸出**：
```
[
  { _id: ObjectId('...'), name: 'MacBook Pro 14', price: 59900 },
  { _id: ObjectId('...'), name: 'Kindle Paperwhite', price: 4490 },
  { _id: ObjectId('...'), name: 'Docker 實戰指南', price: 580 },
  ...
]
```

**排序與限制數量**：
```javascript
// 按價格降序排列，只取前 3 筆
db.products.find().sort({ price: -1 }).limit(3)
```

**計算數量**：
```javascript
db.products.countDocuments()
```

**預期輸出**：
```
5
```

#### UPDATE（更新）

**更新一筆**：
```javascript
db.products.updateOne(
  { name: "Docker 實戰指南" },        // 查詢條件
  { $set: { inStock: true, price: 520 } }  // 要更新的內容
)
```

**預期輸出**：
```
{
  acknowledged: true,
  insertedId: null,
  matchedCount: 1,
  modifiedCount: 1,
  upsertedCount: 0
}
```

**更新多筆**：
```javascript
// 所有 electronics 類別的產品打 9 折
db.products.updateMany(
  { category: "electronics" },
  { $mul: { price: 0.9 } }
)
```

**預期輸出**：
```
{
  acknowledged: true,
  insertedId: null,
  matchedCount: 3,
  modifiedCount: 3,
  upsertedCount: 0
}
```

#### DELETE（刪除）

**刪除一筆**：
```javascript
db.products.deleteOne({ name: "USB-C Hub" })
```

**預期輸出**：
```
{ acknowledged: true, deletedCount: 1 }
```

**刪除多筆**：
```javascript
// 刪除所有無庫存的產品
db.products.deleteMany({ inStock: false })
```

**預期輸出**：
```
{ acknowledged: true, deletedCount: 0 }
```

#### 離開 mongosh

```javascript
exit
```

---

### 1.6 從 Spring Boot 連接 MongoDB

#### application.yml 設定（本機開發）

```yaml
spring:
  data:
    mongodb:
      # 方法一：URI 連線字串（推薦，一行搞定）
      uri: mongodb://admin:secret123@localhost:27017/springboot_db?authSource=admin
      #
      # 各部分說明：
      #   mongodb://          → 協定
      #   admin:secret123     → 帳號:密碼
      #   @localhost:27017    → 主機:埠號
      #   /springboot_db      → 要使用的資料庫名稱
      #   ?authSource=admin   → 驗證用的資料庫（帳號存在 admin 庫中）
```

```yaml
spring:
  data:
    mongodb:
      # 方法二：分開寫（更清楚，適合有很多參數時）
      host: localhost
      port: 27017
      database: springboot_db
      username: admin
      password: secret123
      authentication-database: admin
```

#### application.yml 設定（Docker Compose 環境）

當你的 Spring Boot 應用也在 Docker 內運行時：

```yaml
spring:
  data:
    mongodb:
      uri: mongodb://admin:secret123@mongodb:27017/springboot_db?authSource=admin
      #                               ^^^^^^^
      #                    這裡改成 Docker Compose 裡的服務名稱！
      #                    不是 localhost，因為在 Docker 網路中，
      #                    各容器用「服務名稱」互相溝通。
```

> 💡 **為什麼不是 localhost？** 當你的 Spring Boot 也在容器裡面執行時，`localhost` 指的是**它自己那個容器**，不是 MongoDB 容器。Docker Compose 會自動建立內部網路，讓容器之間可以用服務名稱（如 `mongodb`）互相找到對方。

---

### 1.7 Mongo Express —— Web 管理介面

Mongo Express 是一個基於 Web 的 MongoDB 管理工具，讓你用瀏覽器就能檢視和操作資料。

```
就像 pgAdmin 之於 PostgreSQL，Mongo Express 就是 MongoDB 的圖形化管理介面。
```

#### Docker Compose 配置

```yaml
services:
  mongodb:
    image: mongo:7
    container_name: mongodb-dev
    environment:
      MONGO_INITDB_ROOT_USERNAME: admin
      MONGO_INITDB_ROOT_PASSWORD: secret123
      MONGO_INITDB_DATABASE: springboot_db
    ports:
      - "27017:27017"
    volumes:
      - mongodb-data:/data/db
      - ./mongo-init:/docker-entrypoint-initdb.d
    healthcheck:
      test: ["CMD", "mongosh", "--eval", "db.adminCommand('ping')"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
    restart: unless-stopped

  mongo-express:
    image: mongo-express:latest
    container_name: mongo-express
    environment:
      ME_CONFIG_MONGODB_ADMINUSERNAME: admin
      ME_CONFIG_MONGODB_ADMINPASSWORD: secret123
      ME_CONFIG_MONGODB_URL: mongodb://admin:secret123@mongodb:27017/
      ME_CONFIG_BASICAUTH: "false"      # 關閉 Mongo Express 自身的登入驗證
    ports:
      - "8081:8081"
    depends_on:
      mongodb:
        condition: service_healthy     # 等 MongoDB 健康檢查通過才啟動
    restart: unless-stopped

volumes:
  mongodb-data:
```

#### 環境變數說明

| 環境變數 | 說明 |
|----------|------|
| `ME_CONFIG_MONGODB_ADMINUSERNAME` | MongoDB 管理員帳號 |
| `ME_CONFIG_MONGODB_ADMINPASSWORD` | MongoDB 管理員密碼 |
| `ME_CONFIG_MONGODB_URL` | MongoDB 連線字串 |
| `ME_CONFIG_BASICAUTH` | 是否啟用 Mongo Express 的 HTTP 基本認證 |

#### 啟動與使用

```bash
docker compose up -d
```

**預期輸出**：
```
[+] Running 3/3
 ✔ Network default          Created
 ✔ Container mongodb-dev    Started
 ✔ Container mongo-express  Started
```

等待約 10 秒讓服務完全啟動，然後打開瀏覽器：

```
http://localhost:8081
```

你會看到 Mongo Express 的介面，可以：
- 瀏覽所有資料庫
- 檢視集合中的文件
- 新增 / 編輯 / 刪除文件
- 執行查詢

> ⚠️ **疑難排解**：如果 Mongo Express 無法連線到 MongoDB，檢查 `docker logs mongo-express`。常見問題是 MongoDB 還沒完全啟動，Mongo Express 就嘗試連線。使用 `depends_on` 搭配 `condition: service_healthy` 可以解決這個問題。

---

### 1.8 備份與還原

#### 為什麼要備份？

Volume 雖然能保留資料，但如果你**誤刪了 Volume**，或者需要**把資料搬到另一台機器**，就需要備份。

#### 備份（mongodump）

```bash
# 在容器內執行 mongodump，把備份輸出到容器內的 /backup 目錄
docker exec mongodb-dev mongodump ^
  --uri="mongodb://admin:secret123@localhost:27017" ^
  --out=/backup

# 把備份從容器複製到本機
docker cp mongodb-dev:/backup ./mongo-backup
```

**預期輸出（mongodump）**：
```
2024-01-15T10:30:00.000+0000    writing admin.system.version to /backup/admin/system.version.bson
2024-01-15T10:30:00.100+0000    done dumping admin.system.version (1 document)
2024-01-15T10:30:00.200+0000    writing springboot_db.products to /backup/springboot_db/products.bson
2024-01-15T10:30:00.300+0000    done dumping springboot_db.products (3 documents)
2024-01-15T10:30:00.400+0000    writing springboot_db.sessions to /backup/springboot_db/sessions.bson
2024-01-15T10:30:00.500+0000    done dumping springboot_db.sessions (2 documents)
```

#### 檢查備份檔案

```bash
dir mongo-backup /s
```

**預期輸出**：
```
 目錄: mongo-backup\springboot_db

    products.bson
    products.metadata.json
    sessions.bson
    sessions.metadata.json
```

#### 還原（mongorestore）

```bash
# 把備份複製到容器內
docker cp ./mongo-backup mongodb-dev:/backup

# 執行還原
docker exec mongodb-dev mongorestore ^
  --uri="mongodb://admin:secret123@localhost:27017" ^
  --drop ^
  /backup
```

> 💡 `--drop` 參數表示在還原前先刪除既有的集合，避免資料重複。

**預期輸出（mongorestore）**：
```
2024-01-15T11:00:00.000+0000    preparing collections to restore from
2024-01-15T11:00:00.100+0000    reading metadata for springboot_db.products from /backup/springboot_db/products.metadata.json
2024-01-15T11:00:00.200+0000    restoring springboot_db.products from /backup/springboot_db/products.bson
2024-01-15T11:00:00.300+0000    finished restoring springboot_db.products (3 documents, 0 failures)
2024-01-15T11:00:00.400+0000    restoring springboot_db.sessions from /backup/springboot_db/sessions.bson
2024-01-15T11:00:00.500+0000    finished restoring springboot_db.sessions (2 documents, 0 failures)
2024-01-15T11:00:00.600+0000    5 document(s) restored successfully. 0 document(s) failed to restore.
```

#### 備份單一資料庫

```bash
# 只備份 springboot_db
docker exec mongodb-dev mongodump ^
  --uri="mongodb://admin:secret123@localhost:27017" ^
  --db=springboot_db ^
  --out=/backup
```

#### 🔧 疑難排解

| 問題 | 原因 | 解決方法 |
|------|------|----------|
| `mongodump: command not found` | 較新版 Mongo 映像檔可能不含此工具 | 改用 `mongo-tools` 映像檔執行備份 |
| `authentication failed` | 帳號密碼或 authSource 錯誤 | 確認 `--uri` 中的帳密和 `authSource=admin` |
| 還原後資料重複 | 沒加 `--drop` | 加上 `--drop` 參數 |

---

## 第二部分：Redis

### 2.1 什麼是 Redis？為什麼需要快取？

#### 先從一個場景開始

假設你經營一個電商網站，首頁要顯示「熱門商品 Top 10」。每次有人訪問首頁，你的程式都要：

```
使用者請求首頁
    ↓
Spring Boot 收到請求
    ↓
向 PostgreSQL 資料庫查詢
    ↓
SELECT p.*, COUNT(o.id) as order_count
FROM products p
JOIN orders o ON p.id = o.product_id
WHERE o.created_at > NOW() - INTERVAL '7 days'
GROUP BY p.id
ORDER BY order_count DESC
LIMIT 10;
    ↓
等待 200ms（要掃描幾百萬筆訂單）
    ↓
回傳結果給使用者
```

如果每秒有 1000 個人訪問首頁，就要對資料庫執行 1000 次相同的複雜查詢！資料庫很快就會崩潰 💥

#### Redis 就是解決方案

Redis 是一個**記憶體資料庫**（In-Memory Database）。它把資料存在**記憶體（RAM）**裡，而不是硬碟上，所以速度極快。

```
有了 Redis 之後：

使用者請求首頁
    ↓
Spring Boot 收到請求
    ↓
先問 Redis：「你有 hot_products 這個快取嗎？」
    ↓
┌─────────────────────────┐
│ 有！（Cache Hit ✅）      │ → 直接回傳，只要 1ms！
│                         │
│ 沒有（Cache Miss ❌）    │ → 查 PostgreSQL（200ms）
│                         │    → 把結果存到 Redis（設 5 分鐘過期）
│                         │    → 回傳結果
└─────────────────────────┘
```

#### Redis 的真實世界比喻

> 想像你在圖書館工作。每天都有很多人來問同一個問題：「請問《哈利波特》在哪裡？」
>
> **沒有 Redis**：每次都要去書架上找（走到書架 → 找分類 → 找書 → 記下位置 → 走回來告訴客人）。
>
> **有了 Redis**：你在櫃台放了一張小紙條寫著「《哈利波特》在 A3 書架第 2 層」。有人問就直接看紙條回答。只有當書被移走時，才需要重新去找。

#### Redis 的特點

| 特性 | 說明 |
|------|------|
| **超快** | 讀寫速度可達 10 萬+ 次/秒（資料在記憶體中） |
| **鍵值儲存** | 用 Key-Value 的方式存取（像字典/雜湊表） |
| **豐富的資料結構** | 不只有字串，還支援 List、Set、Hash、Sorted Set 等 |
| **可設定過期時間** | 資料可以自動過期，非常適合快取 |
| **可持久化** | 雖然是記憶體資料庫，但可以把資料存到硬碟 |

#### Redis 常見用途

```
1. 快取（Cache）          → 減少資料庫查詢，加速回應
2. Session 管理            → 存放使用者的登入狀態
3. 排行榜（Leaderboard）   → 用 Sorted Set 實作即時排行
4. 速率限制（Rate Limit）   → 限制 API 每分鐘呼叫次數
5. 訊息佇列（Message Queue）→ 用 List 實作簡單的任務佇列
6. 分散式鎖（Distributed Lock）→ 多台伺服器之間的協調
```

---

### 2.2 用 Docker 啟動 Redis（手把手教學）

#### 第一步：拉取 Redis 映像檔

```bash
docker pull redis:7-alpine
```

> 💡 **為什麼用 `alpine` 版本？** Alpine Linux 是一個超輕量的 Linux 發行版，只有約 5MB。用 `redis:7-alpine` 而不是 `redis:7`，映像檔大小從約 130MB 縮小到約 40MB，啟動更快。

**預期輸出**：
```
7-alpine: Pulling from library/redis
4abcf2066143: Pull complete
...
Digest: sha256:xxxxxxxxxxxxxxxxxxxx
Status: Downloaded newer image for redis:7-alpine
docker.io/library/redis:7-alpine
```

#### 第二步：啟動一個簡單的 Redis 容器

```bash
docker run -d --name redis-test -p 6379:6379 redis:7-alpine
```

**預期輸出**：
```
b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1b2c3
```

#### 第三步：測試 Redis 是否正常運作

```bash
docker exec -it redis-test redis-cli ping
```

**預期輸出**：
```
PONG
```

> 看到 `PONG` 就代表 Redis 運作正常！這就像你喊「ping」，Redis 回答「PONG」—— 最簡單的健康檢查。

#### 第四步：清除測試容器

```bash
docker rm -f redis-test
```

#### 第五步：用正式的方式啟動（含密碼和持久化）

```bash
docker run -d ^
  --name redis-dev ^
  -p 6379:6379 ^
  -v redis-data:/data ^
  redis:7-alpine ^
  redis-server --requirepass secret123 --appendonly yes
```

**參數逐一解說**：

| 參數 | 說明 |
|------|------|
| `--name redis-dev` | 容器名稱 |
| `-p 6379:6379` | 對映 Redis 預設埠號 |
| `-v redis-data:/data` | 資料持久化（詳見下一節） |
| `redis-server` | 啟動 Redis 伺服器（覆寫預設的啟動指令） |
| `--requirepass secret123` | 設定連線密碼 |
| `--appendonly yes` | 啟用 AOF 持久化（詳見下一節） |

#### 第六步：確認容器運行中

```bash
docker ps --filter name=redis-dev
```

**預期輸出**：
```
CONTAINER ID   IMAGE            COMMAND                  CREATED          STATUS          PORTS                    NAMES
b2c3d4e5f6a7   redis:7-alpine   "docker-entrypoint.s…"   10 seconds ago   Up 9 seconds    0.0.0.0:6379->6379/tcp   redis-dev
```

#### 第七步：用密碼連線測試

```bash
docker exec -it redis-dev redis-cli -a secret123 ping
```

**預期輸出**：
```
Warning: Using a password with '-a' or '-u' option on the command line interface may not be safe.
PONG
```

> 那個 Warning 是正常的，只是提醒你密碼出現在命令列中。在開發環境可以忽略。

---

### 2.3 Redis 持久化 —— RDB vs AOF

Redis 是記憶體資料庫，如果伺服器斷電或容器重啟，記憶體中的資料就會消失。為了解決這個問題，Redis 提供兩種持久化方式。

#### RDB（快照模式）

```
RDB 就像「定時拍照」：

時間線：─────────────────────────────────────────────────────▶
         │                    │                    │
        拍照                 拍照                 拍照
     (dump.rdb)          (dump.rdb)          (dump.rdb)
         │                    │                    │
         ├── 這段期間的資料 ──┤                    │
         │  如果在這裡斷電     │                    │
         │  → 遺失這段資料 ❌  │                    │
```

**特點**：
- 定期把記憶體中的全部資料寫入 `dump.rdb` 檔案
- 檔案小、恢復速度快
- 但可能遺失最近一次快照到斷電之間的資料

**設定方式**：
```bash
redis-server --save 60 1000
# 意思：每 60 秒檢查一次，如果有超過 1000 次寫入，就拍一次快照
```

#### AOF（追加日誌模式）⭐ 推薦

```
AOF 就像「每筆交易都記帳」：

每一次寫入操作都被記錄到 appendonly.aof 檔案：
┌──────────────────────────────────┐
│  SET user:1 "Alice"               │
│  SET user:2 "Bob"                 │
│  INCR page_views                  │
│  SET user:3 "Carol"               │
│  DEL user:2                       │
│  ...                              │
└──────────────────────────────────┘

如果斷電，Redis 重啟後會「重播」所有記錄，
把資料恢復到斷電前的狀態。
```

**特點**：
- 每次寫入都記錄到檔案
- 資料更完整，最多只遺失 1 秒的資料
- 但檔案較大，恢復速度較慢

**設定方式**：
```bash
redis-server --appendonly yes --appendfsync everysec
# appendfsync 選項：
#   always    → 每次寫入都同步到硬碟（最安全，但最慢）
#   everysec  → 每秒同步一次（推薦，平衡安全與效能）
#   no        → 讓作業系統決定何時同步（最快，但風險最高）
```

#### RDB vs AOF 比較

| 比較項目 | RDB（快照） | AOF（追加日誌） |
|----------|------------|----------------|
| **比喻** | 定時拍照 | 每筆交易記帳 |
| **資料安全** | 可能遺失幾分鐘資料 | 最多遺失 1 秒資料 |
| **檔案大小** | 小（壓縮過的二進位） | 大（純文字記錄） |
| **恢復速度** | 快 | 較慢（要重播所有記錄） |
| **適合場景** | 可以容忍少量資料遺失 | 不能遺失資料 |
| **CPU 負擔** | 快照時負擔較高 | 持續但輕微 |

#### 同時使用 RDB + AOF（最佳實踐）

```bash
redis-server --appendonly yes --appendfsync everysec --save 900 1 --save 300 10
```

> 💡 **建議**：開發環境用 `--appendonly yes` 就好。正式環境再考慮 RDB + AOF 的組合。

#### Volume 對映

不論哪種持久化方式，檔案都存在 Redis 容器的 `/data` 目錄：

```yaml
volumes:
  - redis-data:/data    # dump.rdb 和 appendonly.aof 都在這裡
```

---

### 2.4 Redis CLI 操作 —— 完整範例

#### 進入 Redis CLI

```bash
docker exec -it redis-dev redis-cli -a secret123
```

**預期輸出**：
```
Warning: Using a password with '-a' or '-u' option on the command line interface may not be safe.
127.0.0.1:6379>
```

#### String（字串）—— 最基本的類型

```bash
# 設定一個 key-value
SET greeting "Hello Docker!"
```
**輸出**：`OK`

```bash
# 取得值
GET greeting
```
**輸出**：`"Hello Docker!"`

```bash
# 設定帶有過期時間的 key（60 秒後自動消失）
SET session:user001 "token_abc123" EX 60
```
**輸出**：`OK`

```bash
# 查看剩餘存活時間（秒）
TTL session:user001
```
**輸出**：`(integer) 57`（會隨著時間遞減）

```bash
# 數字遞增（非常適合計數器）
SET page_views 0
INCR page_views
INCR page_views
INCR page_views
GET page_views
```
**輸出**：`"3"`

#### Hash（雜湊）—— 適合存物件

```bash
# 存放一個使用者物件
HSET user:1001 name "Alice" age "28" email "alice@mail.com" city "Taipei"
```
**輸出**：`(integer) 4`

```bash
# 取得單一欄位
HGET user:1001 name
```
**輸出**：`"Alice"`

```bash
# 取得所有欄位和值
HGETALL user:1001
```
**輸出**：
```
1) "name"
2) "Alice"
3) "age"
4) "28"
5) "email"
6) "alice@mail.com"
7) "city"
8) "Taipei"
```

#### List（列表）—— 適合佇列

```bash
# 從右邊推入（像排隊）
RPUSH task_queue "send_email"
RPUSH task_queue "generate_report"
RPUSH task_queue "process_payment"
```
**輸出**：每次分別是 `(integer) 1`、`(integer) 2`、`(integer) 3`

```bash
# 查看整個列表
LRANGE task_queue 0 -1
```
**輸出**：
```
1) "send_email"
2) "generate_report"
3) "process_payment"
```

```bash
# 從左邊取出（先進先出，像排隊叫號）
LPOP task_queue
```
**輸出**：`"send_email"`

#### Set（集合）—— 適合去重

```bash
# 記錄今天登入的使用者（自動去重）
SADD daily_login:2024-01-15 "user001"
SADD daily_login:2024-01-15 "user002"
SADD daily_login:2024-01-15 "user001"   # 重複的不會加入
```
**輸出**：前兩個 `(integer) 1`，最後一個 `(integer) 0`（因為已存在）

```bash
# 查看所有成員
SMEMBERS daily_login:2024-01-15
```
**輸出**：
```
1) "user001"
2) "user002"
```

```bash
# 查看數量
SCARD daily_login:2024-01-15
```
**輸出**：`(integer) 2`

#### Sorted Set（有序集合）—— 適合排行榜

```bash
# 建立遊戲分數排行榜
ZADD leaderboard 1500 "player_alice"
ZADD leaderboard 2300 "player_bob"
ZADD leaderboard 1800 "player_carol"
ZADD leaderboard 3100 "player_dave"
```
**輸出**：每次都是 `(integer) 1`

```bash
# 查看排行榜（從高到低）
ZREVRANGE leaderboard 0 -1 WITHSCORES
```
**輸出**：
```
1) "player_dave"
2) "3100"
3) "player_bob"
4) "2300"
5) "player_carol"
6) "1800"
7) "player_alice"
8) "1500"
```

```bash
# 查看某玩家的排名（從 0 開始，所以 0 = 第一名）
ZREVRANK leaderboard "player_bob"
```
**輸出**：`(integer) 1`（第二名）

#### 常用管理指令

```bash
# 查看所有 key
KEYS *
```
**輸出**：
```
1) "greeting"
2) "page_views"
3) "user:1001"
4) "task_queue"
5) "daily_login:2024-01-15"
6) "leaderboard"
```

```bash
# 查看某個 key 的類型
TYPE user:1001
```
**輸出**：`hash`

```bash
# 刪除一個 key
DEL greeting
```
**輸出**：`(integer) 1`

```bash
# 查看 Redis 伺服器資訊
INFO memory
```
**輸出**（部分）：
```
# Memory
used_memory:1234567
used_memory_human:1.18M
used_memory_peak:2345678
used_memory_peak_human:2.24M
...
```

```bash
# 查看目前有多少個 key
DBSIZE
```
**輸出**：`(integer) 5`

```bash
# 離開 Redis CLI
QUIT
```
**輸出**：`OK`

---

### 2.5 從 Spring Boot 連接 Redis

#### application.yml 設定（本機開發）

```yaml
spring:
  data:
    redis:
      host: localhost        # Redis 主機位址
      port: 6379             # Redis 預設埠號
      password: secret123    # 連線密碼
      timeout: 2000ms        # 連線逾時時間
      lettuce:               # Spring Boot 預設使用 Lettuce 作為 Redis 客戶端
        pool:
          max-active: 8      # 連線池最大連線數
          max-idle: 8        # 最大閒置連線數
          min-idle: 2        # 最小閒置連線數（保持一些連線隨時待命）
```

#### application.yml 設定（Docker Compose 環境）

```yaml
spring:
  data:
    redis:
      host: redis            # Docker Compose 服務名稱（不是 localhost！）
      port: 6379
      password: secret123
```

> 💡 和 MongoDB 一樣，在 Docker Compose 網路中，用**服務名稱**取代 `localhost`。

---

### 2.6 RedisInsight —— 官方 GUI 工具

RedisInsight 是 Redis 官方提供的圖形化管理工具，功能強大且免費。

#### Docker Compose 配置

```yaml
services:
  redis:
    image: redis:7-alpine
    container_name: redis-dev
    command: redis-server --requirepass secret123 --appendonly yes --maxmemory 256mb --maxmemory-policy allkeys-lru
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    healthcheck:
      test: ["CMD", "redis-cli", "-a", "secret123", "ping"]
      interval: 10s
      timeout: 5s
      retries: 5
    restart: unless-stopped

  redis-insight:
    image: redis/redisinsight:latest
    container_name: redis-insight
    ports:
      - "5540:5540"
    depends_on:
      - redis
    restart: unless-stopped

volumes:
  redis-data:
```

#### 啟動與使用

```bash
docker compose up -d
```

**預期輸出**：
```
[+] Running 3/3
 ✔ Network default           Created
 ✔ Container redis-dev       Started
 ✔ Container redis-insight   Started
```

打開瀏覽器前往：

```
http://localhost:5540
```

#### 設定連線

在 RedisInsight 中新增資料庫連線：

| 欄位 | 值 | 說明 |
|------|-----|------|
| Host | `redis` | Docker Compose 中的服務名稱 |
| Port | `6379` | Redis 預設埠號 |
| Password | `secret123` | 你設定的 Redis 密碼 |

> 💡 如果是在 Docker 外直接用瀏覽器連線，RedisInsight 自己也在 Docker 容器裡。所以 Host 填 Docker 內部的服務名稱 `redis`，而不是 `localhost`。

#### RedisInsight 的功能

- **Browser**：瀏覽所有 Key，檢視值的內容和類型
- **Workbench**：執行 Redis 指令（類似 CLI，但有語法高亮）
- **Analysis Tools**：分析記憶體使用情況
- **Slow Log**：查看慢查詢記錄

---

### 2.7 常見使用場景（詳細範例）

#### 場景一：API 快取

```
問題：API 每次都要查資料庫，很慢
解法：第一次查完存 Redis，之後直接從 Redis 拿

程式邏輯：
1. 收到請求 GET /api/products/123
2. 先查 Redis：GET product:123
3. 有資料 → 直接回傳（<1ms）
4. 沒資料 → 查 PostgreSQL → 存到 Redis（SET product:123 "..." EX 300）→ 回傳
```

```bash
# 模擬快取操作（在 redis-cli 中）
# 存入快取，5 分鐘（300 秒）後過期
SET product:123 '{"id":123,"name":"MacBook","price":59900}' EX 300

# 讀取快取
GET product:123
```
**輸出**：`"{\"id\":123,\"name\":\"MacBook\",\"price\":59900}"`

#### 場景二：Session 管理

```
問題：使用者登入後，如何記住他已登入？
解法：把 Session 資料存在 Redis 中

好處：
- 如果有多台 Web 伺服器，它們共享同一個 Redis，
  所以使用者不管被導到哪台伺服器，都能保持登入狀態
- Session 可以設定過期時間，自動清理
```

```bash
# 存入 Session（30 分鐘後自動過期）
HSET session:abc123 userId "user001" role "admin" loginAt "2024-01-15T10:00:00"
EXPIRE session:abc123 1800

# 檢查 Session 是否存在
EXISTS session:abc123
```
**輸出**：`(integer) 1`（存在）

```bash
# 取得 Session 資料
HGETALL session:abc123
```
**輸出**：
```
1) "userId"
2) "user001"
3) "role"
4) "admin"
5) "loginAt"
6) "2024-01-15T10:00:00"
```

#### 場景三：速率限制（Rate Limiting）

```
問題：防止 API 被濫用（例如：每分鐘最多 100 次請求）
解法：用 Redis 計數器，每次 API 呼叫就 +1

原理：
1. 用 IP + 當前分鐘 作為 Key
2. 每次請求 INCR（加 1）
3. 如果超過 100 → 拒絕請求（429 Too Many Requests）
4. Key 設定 60 秒過期 → 每分鐘自動重置
```

```bash
# 模擬某 IP 的 API 呼叫計數
SET ratelimit:192.168.1.100:2024-01-15T10:05 0 EX 60
INCR ratelimit:192.168.1.100:2024-01-15T10:05

# 檢查目前次數
GET ratelimit:192.168.1.100:2024-01-15T10:05
```
**輸出**：`"1"`

---

## 第三部分：三大資料庫聯合作戰

### 3.1 為什麼要同時使用三種資料庫？

在真實的專案中，不同類型的資料適合不同的資料庫：

```
┌─────────────────────────────────────────────────────────────┐
│                     Spring Boot 應用程式                      │
│                                                             │
│  ┌─────────────┐  ┌─────────────┐  ┌──────────────────┐   │
│  │ 使用者資料    │  │ 產品目錄     │  │ 快取 / Session   │   │
│  │ 訂單記錄     │  │ 活動日誌     │  │ 排行榜           │   │
│  │ 帳務資料     │  │ 設定檔       │  │ 速率限制         │   │
│  └──────┬──────┘  └──────┬──────┘  └────────┬─────────┘   │
│         │                │                   │              │
└─────────┼────────────────┼───────────────────┼──────────────┘
          │                │                   │
          ▼                ▼                   ▼
   ┌──────────────┐ ┌──────────────┐ ┌──────────────┐
   │  PostgreSQL   │ │   MongoDB    │ │    Redis     │
   │  (結構化資料)  │ │ (彈性文件)    │ │  (快速存取)   │
   │  強一致性      │ │  水平擴展     │ │  記憶體級速度  │
   └──────────────┘ └──────────────┘ └──────────────┘
```

### 3.2 完整的 Docker Compose 配置

以下是一個包含三種資料庫和所有管理介面的完整配置：

```yaml
# docker-compose.yml
# 三大資料庫 + 管理介面 完整配置

services:

  # ==================== PostgreSQL ====================
  postgres:
    image: postgres:16
    container_name: postgres-dev
    environment:
      POSTGRES_USER: admin
      POSTGRES_PASSWORD: secret123
      POSTGRES_DB: springboot_db
      TZ: Asia/Taipei
    ports:
      - "5432:5432"
    volumes:
      - postgres-data:/var/lib/postgresql/data
      - ./init-scripts/postgres:/docker-entrypoint-initdb.d   # SQL 初始化腳本
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U admin -d springboot_db"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
    restart: unless-stopped

  # PostgreSQL 管理介面
  pgadmin:
    image: dpage/pgadmin4:latest
    container_name: pgadmin
    environment:
      PGADMIN_DEFAULT_EMAIL: admin@example.com
      PGADMIN_DEFAULT_PASSWORD: admin123
      PGADMIN_CONFIG_SERVER_MODE: "False"
    ports:
      - "5050:80"
    depends_on:
      postgres:
        condition: service_healthy
    restart: unless-stopped

  # ==================== MongoDB ====================
  mongodb:
    image: mongo:7
    container_name: mongodb-dev
    environment:
      MONGO_INITDB_ROOT_USERNAME: admin
      MONGO_INITDB_ROOT_PASSWORD: secret123
      MONGO_INITDB_DATABASE: springboot_db
      TZ: Asia/Taipei
    ports:
      - "27017:27017"
    volumes:
      - mongodb-data:/data/db
      - ./init-scripts/mongo:/docker-entrypoint-initdb.d      # JS 初始化腳本
    healthcheck:
      test: ["CMD", "mongosh", "--eval", "db.adminCommand('ping')"]
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 30s
    restart: unless-stopped

  # MongoDB 管理介面
  mongo-express:
    image: mongo-express:latest
    container_name: mongo-express
    environment:
      ME_CONFIG_MONGODB_ADMINUSERNAME: admin
      ME_CONFIG_MONGODB_ADMINPASSWORD: secret123
      ME_CONFIG_MONGODB_URL: mongodb://admin:secret123@mongodb:27017/
      ME_CONFIG_BASICAUTH: "false"
    ports:
      - "8081:8081"
    depends_on:
      mongodb:
        condition: service_healthy
    restart: unless-stopped

  # ==================== Redis ====================
  redis:
    image: redis:7-alpine
    container_name: redis-dev
    command: >
      redis-server
      --requirepass secret123
      --appendonly yes
      --appendfsync everysec
      --maxmemory 256mb
      --maxmemory-policy allkeys-lru
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    healthcheck:
      test: ["CMD", "redis-cli", "-a", "secret123", "ping"]
      interval: 10s
      timeout: 5s
      retries: 5
    restart: unless-stopped

  # Redis 管理介面
  redis-insight:
    image: redis/redisinsight:latest
    container_name: redis-insight
    ports:
      - "5540:5540"
    depends_on:
      - redis
    restart: unless-stopped

# ==================== Volumes ====================
volumes:
  postgres-data:
    driver: local
  mongodb-data:
    driver: local
  redis-data:
    driver: local
```

#### 啟動所有服務

```bash
docker compose up -d
```

**預期輸出**：
```
[+] Running 8/8
 ✔ Network default           Created
 ✔ Volume "postgres-data"    Created
 ✔ Volume "mongodb-data"     Created
 ✔ Volume "redis-data"       Created
 ✔ Container postgres-dev    Started
 ✔ Container mongodb-dev     Started
 ✔ Container redis-dev       Started
 ✔ Container pgadmin         Started
 ✔ Container mongo-express   Started
 ✔ Container redis-insight   Started
```

#### 確認所有服務狀態

```bash
docker compose ps
```

**預期輸出**：
```
NAME              IMAGE                      STATUS                    PORTS
mongodb-dev       mongo:7                    Up (healthy)              0.0.0.0:27017->27017/tcp
mongo-express     mongo-express:latest       Up                        0.0.0.0:8081->8081/tcp
pgadmin           dpage/pgadmin4:latest      Up                        0.0.0.0:5050->80/tcp
postgres-dev      postgres:16                Up (healthy)              0.0.0.0:5432->5432/tcp
redis-dev         redis:7-alpine             Up (healthy)              0.0.0.0:6379->6379/tcp
redis-insight     redis/redisinsight:latest  Up                        0.0.0.0:5540->5540/tcp
```

#### 服務存取總覽

| 服務 | 用途 | 連線方式 |
|------|------|----------|
| PostgreSQL | SQL 資料庫 | `localhost:5432`（帳號 `admin`，密碼 `secret123`） |
| pgAdmin | PostgreSQL 管理介面 | http://localhost:5050 |
| MongoDB | NoSQL 文件資料庫 | `localhost:27017`（帳號 `admin`，密碼 `secret123`） |
| Mongo Express | MongoDB 管理介面 | http://localhost:8081 |
| Redis | 快取 / 鍵值資料庫 | `localhost:6379`（密碼 `secret123`） |
| RedisInsight | Redis 管理介面 | http://localhost:5540 |

#### Spring Boot application.yml（完整配置）

```yaml
spring:
  # PostgreSQL
  datasource:
    url: jdbc:postgresql://localhost:5432/springboot_db
    username: admin
    password: secret123
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true

  # MongoDB
  data:
    mongodb:
      uri: mongodb://admin:secret123@localhost:27017/springboot_db?authSource=admin

    # Redis
    redis:
      host: localhost
      port: 6379
      password: secret123
      timeout: 2000ms
      lettuce:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 2
```

#### 停止所有服務

```bash
# 停止並移除容器（保留資料 Volume）
docker compose down

# 停止並移除容器和資料（⚠️ 資料會消失！）
docker compose down -v
```

---

### 3.3 🔧 疑難排解指南

#### 常見問題與解決方法

| 問題 | 可能原因 | 解決方法 |
|------|----------|----------|
| 容器啟動後立刻停止 | 埠號被佔用 | 用 `docker logs <容器名>` 查看錯誤，換一個埠號 |
| MongoDB 初始化腳本沒執行 | Volume 中已有舊資料 | `docker volume rm mongodb-data` 後重試 |
| Mongo Express 無法連線 | MongoDB 還沒啟動完 | 使用 `depends_on` + `condition: service_healthy` |
| Redis 連線被拒絕 | 沒有提供密碼 | 連線時加上 `-a secret123` 或在 URI 中加密碼 |
| 資料在重啟後消失 | 沒有掛載 Volume | 確認有 `-v` 參數掛載 Volume |

#### 診斷指令速查

```bash
# 查看容器日誌（最近 50 行）
docker logs --tail 50 mongodb-dev
docker logs --tail 50 redis-dev

# 查看容器資源使用情況
docker stats --no-stream

# 進入容器內部除錯
docker exec -it mongodb-dev bash
docker exec -it redis-dev sh    # Alpine 用 sh，不是 bash

# 檢查網路連通性（在容器內）
docker exec -it mongodb-dev mongosh --eval "db.adminCommand('ping')"
docker exec -it redis-dev redis-cli -a secret123 ping

# 檢查 Volume 是否存在
docker volume ls

# 查看 Volume 詳細資訊
docker volume inspect mongodb-data
```

---

## 實作練習

### 練習 1：MongoDB 資料持久化驗證

**目標**：證明 Volume 確實能保留資料

1. 啟動 MongoDB 容器（記得掛載 Volume）
2. 用 `mongosh` 建立一個 `movies` 集合
3. 插入 3 部電影（含名稱、年份、評分、類型）
4. 用 `docker rm -f` 刪除容器
5. 用同樣的 Volume 重新啟動容器
6. 查詢 `movies` 集合，確認資料還在

> 💡 **驗證重點**：步驟 6 的查詢結果應該和步驟 3 插入的資料完全一致。

### 練習 2：Redis 快取模擬

**目標**：模擬一個 API 快取的流程

1. 啟動 Redis 容器（啟用 AOF 持久化）
2. 模擬「查詢商品」：用 `SET product:1 '{"name":"iPhone","price":35900}' EX 120` 存入快取
3. 用 `GET product:1` 確認能拿到資料
4. 用 `TTL product:1` 查看剩餘存活時間
5. 停止容器（`docker stop redis-dev`），再重新啟動（`docker start redis-dev`）
6. 確認資料是否還在（AOF 持久化應該能保留）

> 💡 **思考題**：如果你設定了 60 秒的 TTL，停止容器 2 分鐘後再啟動，資料還會在嗎？（答案：不會，因為 Redis 在恢復後會檢查 TTL 並清除已過期的 Key）

### 練習 3：三大資料庫組合使用

**目標**：建立一個完整的開發環境

1. 使用本章提供的完整 Docker Compose 配置
2. 啟動所有 6 個容器
3. 在 PostgreSQL 中建立一張 `users` 表，插入 2 筆資料
4. 在 MongoDB 中建立一個 `logs` 集合，插入 3 筆操作日誌
5. 在 Redis 中設定一些快取資料
6. 分別打開三個管理介面確認資料
7. 用 `docker compose down`（不加 `-v`）停止所有服務
8. 用 `docker compose up -d` 重新啟動
9. 確認三個資料庫的資料都還在

> 💡 **進階挑戰**：試著寫一份 `application.yml`，同時連接這三個資料庫。

---

[← 上一章：SQL 資料庫](05-sql-database.md) | [下一章：Spring Boot 與 Docker →](07-spring-boot-docker.md)
