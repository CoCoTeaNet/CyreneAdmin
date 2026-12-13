# 后端镜像：Spring Boot API（仅后端，不含前端静态资源）
# 构建：docker build -f docker/backend/Dockerfile -t cocotea/cyrene-server:latest .

# Stage 1: 编译 JAR
FROM maven:3.10.2-eclipse-temurin-17 AS backend-builder

WORKDIR /app

# 先拷 POM，尽量复用依赖层缓存
COPY pom.xml .
COPY cyrene-common/pom.xml ./cyrene-common/pom.xml
COPY cyrene-service-system/pom.xml ./cyrene-service-system/pom.xml
COPY cyrene-starter-solon/pom.xml ./cyrene-starter-solon/pom.xml
COPY cyrene-starter-springboot/pom.xml ./cyrene-starter-springboot/pom.xml

# 再拷源码
COPY cyrene-common/ ./cyrene-common/
COPY cyrene-service-system/ ./cyrene-service-system/
COPY cyrene-starter-solon/ ./cyrene-starter-solon/
COPY cyrene-starter-springboot/ ./cyrene-starter-springboot/

RUN mvn -B clean package -pl cyrene-starter-springboot -am -DskipTests

# Stage 2: 运行时（非 root）
# 用 Ubuntu/temurin，避免 Alpine APK 国内镜像不可用
FROM eclipse-temurin:17-jre-jammy

LABEL maintainer="CyreneAdmin" \
      description="CyreneAdmin Backend API (Spring Boot)" \
      version="1.0.0"

# curl 供健康检查；fontconfig + DejaVu 供登录验证码字体渲染
RUN set -eux; \
    apt-get update; \
    apt-get install -y --no-install-recommends \
      curl \
      fontconfig \
      fonts-dejavu-core \
      procps; \
    rm -rf /var/lib/apt/lists/*; \
    groupadd -g 1000 cyrene; \
    useradd -u 1000 -g cyrene -d /app -M -s /usr/sbin/nologin cyrene; \
    mkdir -p \
      /app \
      /data/files/default \
      /data/files/avatar; \
    chown -R cyrene:cyrene /app /data

WORKDIR /app

COPY --from=backend-builder --chown=cyrene:cyrene \
     /app/cyrene-starter-springboot/target/launcher.jar /app/app.jar

USER cyrene

ENV JAVA_OPTS="-Xms512m -Xmx512m -XX:+UseContainerSupport -Dfile.encoding=UTF-8"

EXPOSE 9000

# 放行路由 /system/dashboard/index 无需登录，适合做存活探测
HEALTHCHECK --interval=10s --timeout=5s --start-period=40s --retries=12 \
  CMD curl -fsS http://127.0.0.1:9000/api/system/dashboard/index > /dev/null || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
