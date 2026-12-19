# ---------- 第一階段：用 Maven 編譯打包 ----------
# 學生電腦不需要安裝 JDK／Maven，編譯全部在容器裡完成
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# 先只複製 pom.xml 並下載相依套件：pom 沒變時這一層會使用快取，重建更快
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# 測試已在 GitHub 雲端的 test job 跑過，這裡只打包
RUN mvn -B -q package -DskipTests

# ---------- 第二階段：只放 JRE 與 jar 的執行映像 ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# 以非 root 使用者執行
RUN groupadd --system app && useradd --system --gid app app

# CI 會以 --build-arg APP_VERSION=<commit SHA> 傳入，/api/info 會顯示它
ARG APP_VERSION=dev
ENV APP_VERSION=${APP_VERSION}

COPY --from=build /app/target/order-service.jar app.jar
USER app

EXPOSE 8080
# MaxRAMPercentage：讓 JVM 依容器的記憶體上限調整 heap
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
