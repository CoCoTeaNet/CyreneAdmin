# Multi-stage build for CyreneAdmin backend and frontend
# Stage 1: Build backend JAR
FROM maven:3.10.2-eclipse-temurin-17 AS backend-builder

WORKDIR /app

# Copy pom.xml and download dependencies first (for better caching)
COPY pom.xml .
COPY cyrene-common/pom.xml ./cyrene-common/pom.xml
COPY cyrene-service-system/pom.xml ./cyrene-service-system/pom.xml
COPY cyrene-starter-solon/pom.xml ./cyrene-starter-solon/pom.xml
COPY cyrene-starter-springboot/pom.xml ./cyrene-starter-springboot/pom.xml

# Copy source code
COPY cyrene-common/ ./cyrene-common/
COPY cyrene-service-system/ ./cyrene-service-system/
COPY cyrene-starter-solon/ ./cyrene-starter-solon/
COPY cyrene-starter-springboot/ ./cyrene-starter-springboot/

# Build the project (Spring Boot starter)
RUN mvn clean package -pl cyrene-starter-springboot -am -DskipTests

# Stage 2: Build frontend (non-root node user)
# node alpine 镜像可能不含 corepack，改用 npm 安装与 packageManager 对齐的 pnpm
FROM node:26.15.0-alpine AS frontend-builder

RUN npm install -g pnpm@10.30.3

# WORKDIR 由 root 创建时属主为 root，需先 chown，否则 USER node 下 pnpm 无法写临时文件
RUN mkdir -p /home/node/app && chown -R node:node /home/node/app
WORKDIR /home/node/app

COPY --chown=node:node cyrene-ui/package.json cyrene-ui/pnpm-lock.yaml ./
COPY --chown=node:node cyrene-ui/vite.config.ts cyrene-ui/babel.config.js ./
COPY --chown=node:node cyrene-ui/tsconfig.json cyrene-ui/tsconfig.app.json cyrene-ui/tsconfig.node.json ./

USER node

RUN pnpm install --frozen-lockfile

COPY --chown=node:node cyrene-ui/src ./src/
COPY --chown=node:node cyrene-ui/index.html ./

RUN pnpm run build

# Stage 3: Runtime (non-root)
# 使用 Ubuntu/temurin，避免 Alpine APK 国内镜像全面 temporary error
FROM eclipse-temurin:17-jre-jammy

LABEL maintainer="CyreneAdmin" \
      description="CyreneAdmin Backend and Frontend Application" \
      version="1.0.0"

RUN set -eux; \
    apt-get update; \
    apt-get install -y --no-install-recommends \
      nginx \
      curl \
      fontconfig \
      fonts-dejavu-core \
      procps; \
    rm -rf /var/lib/apt/lists/*; \
    groupadd -g 1000 cyrene; \
    useradd -u 1000 -g cyrene -d /app -M -s /usr/sbin/nologin cyrene; \
    mkdir -p \
      /app \
      /var/www/html \
      /var/cache/nginx \
      /var/lib/nginx/body \
      /var/log/nginx \
      /run/nginx \
      /data/files/default \
      /data/files/avatar; \
    sed -i 's/^user /#user /' /etc/nginx/nginx.conf; \
    sed -i 's|pid /run/nginx.pid;|pid /tmp/nginx.pid;|' /etc/nginx/nginx.conf; \
    printf '\ndaemon off;\n' >> /etc/nginx/nginx.conf; \
    rm -f /etc/nginx/sites-enabled/default; \
    chown -R cyrene:cyrene \
      /app \
      /var/www/html \
      /var/cache/nginx \
      /var/lib/nginx \
      /var/log/nginx \
      /run/nginx \
      /data

WORKDIR /app

COPY --from=backend-builder --chown=cyrene:cyrene /app/cyrene-starter-springboot/target/launcher.jar /app/app.jar
COPY --from=frontend-builder --chown=cyrene:cyrene /home/node/app/dist/ /var/www/html/
COPY --chown=cyrene:cyrene nginx.conf /etc/nginx/conf.d/default.conf
COPY --chown=cyrene:cyrene start.sh /app/start.sh
# Windows checkout 可能带 CRLF，去掉 ^M 避免 bad interpreter
RUN sed -i 's/\r$//' /app/start.sh /etc/nginx/conf.d/default.conf \
 && chmod +x /app/start.sh

USER cyrene

EXPOSE 8080 9000

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:8080/ || exit 1

CMD ["/app/start.sh"]
