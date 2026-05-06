# 基本 Dockerfile 範例

# 這個範例展示如何用 Docker 編譯和執行一個簡單的 Java 程式

## 步驟

1. 建立 Hello.java
2. 建構 Docker 映像檔
3. 執行容器

## 操作指令

```bash
cd examples/01-basic-dockerfile
docker build -t java-hello .
docker run --rm java-hello
```
