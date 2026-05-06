# ===== 建構階段 =====
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /app

# 複製 Maven Wrapper 和 pom.xml
COPY mvnw pom.xml ./
COPY .mvn .mvn

# 確保 mvnw 有執行權限
RUN chmod +x mvnw

# 下載依賴（利用 Docker 快取層）
RUN ./mvnw dependency:go-offline -B

# 複製原始碼
COPY src ./src

# 打包（跳過測試，加速建構）
RUN ./mvnw package -DskipTests -B

# ===== 執行階段 =====
FROM eclipse-temurin:21-jre

WORKDIR /app

# 從建構階段複製 JAR 檔
COPY --from=builder /app/target/*.jar app.jar

# 建立非 root 使用者
RUN addgroup --system spring && adduser --system --ingroup spring spring
USER spring

# 暴露端口
EXPOSE 8080

# JVM 調優參數
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC"

# 健康檢查
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

# 啟動應用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
