// MongoDB 初始化腳本
// 此檔案在容器首次啟動時自動執行

db = db.getSiblingDB('example_db');

// 建立集合和索引
db.createCollection('sessions');
db.sessions.createIndex({ "userId": 1 });
db.sessions.createIndex({ "expiresAt": 1 }, { expireAfterSeconds: 0 });

db.createCollection('logs');
db.logs.createIndex({ "timestamp": -1 });
db.logs.createIndex({ "level": 1, "timestamp": -1 });

// 插入測試資料
db.sessions.insertMany([
  {
    userId: "user-001",
    token: "token-abc-123",
    device: "Chrome/Windows",
    ipAddress: "192.168.1.100",
    loginAt: new Date(),
    expiresAt: new Date(Date.now() + 86400000)
  },
  {
    userId: "user-002",
    token: "token-def-456",
    device: "Safari/macOS",
    ipAddress: "192.168.1.101",
    loginAt: new Date(),
    expiresAt: new Date(Date.now() + 86400000)
  }
]);

db.logs.insertMany([
  {
    level: "INFO",
    message: "Application started",
    timestamp: new Date(),
    service: "user-service"
  },
  {
    level: "WARN",
    message: "High memory usage detected",
    timestamp: new Date(),
    service: "api-gateway"
  }
]);

print('MongoDB initialization completed!');
