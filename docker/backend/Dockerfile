# 后端镜像：Spring Boot / Solon 共用一份构建定义，构建时用 ARG STARTER 选择启动模块
#
#   docker build -f docker/backend/Dockerfile --build-arg STARTER=springboot -t cocotea/cyrene-server:springboot .
#   docker build -f docker/backend/Dockerfile --build-arg STARTER=solon      -t cocotea/cyrene-server:solon      .
#
# 两个模块的打包产物同为 target/launcher.jar，仅 profile 开关方式不同：
#   Spring Boot -> SPRING_PROFILES_ACTIVE=docker（读取 application-docker.yml）
#   Solon       -> 启动参数 --env=docker（读取 app-docker.yml）

# 全局 ARG：FROM 之前声明，供各阶段复用
ARG STARTER=springboot

# Stage 1: 编译 JAR
FROM maven:3.10.2-eclipse-temurin-17 AS backend-builder

# 阶段内需重新声明才能使用
ARG STARTER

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

# 校验取值，避免拼错模块名后 maven 报一堆无关错误；
# 打包后拆出 BOOT-INF/classes（业务代码）与 BOOT-INF/lib（依赖 jar），
# 供运行阶段分成两个独立镜像层。两个 starter 的 launcher.jar 目录结构一致，
# 因此这里不需要依赖 Spring Boot 的 layers.idx，也不依赖 Solon 的 loader。
RUN case "${STARTER}" in \
      springboot|solon) ;; \
      *) echo "ERROR: STARTER 只能为 springboot 或 solon，收到 '${STARTER}'" >&2; exit 1 ;; \
    esac \
 && mvn -B clean package -pl "cyrene-starter-${STARTER}" -am -DskipTests \
 && mkdir -p /app/extracted \
 && cd /app/extracted \
 && jar xf "/app/cyrene-starter-${STARTER}/target/launcher.jar" BOOT-INF/classes BOOT-INF/lib \
 && mv BOOT-INF/classes ./classes \
 && mv BOOT-INF/lib ./lib \
 && rm -rf BOOT-INF

# Stage 2: 运行时（非 root）
# 用 Ubuntu/temurin，避免 Alpine APK 国内镜像不可用
FROM eclipse-temurin:17-jre-jammy

ARG STARTER

LABEL maintainer="CyreneAdmin" \
      description="CyreneAdmin Backend API (springboot/solon)" \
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

# 分层镜像：依赖层在前、应用层在后。
#   1) /app/lib      —— 全部第三方依赖 jar，体积最大；业务代码改动时内容不变，可命中 Docker 缓存
#   2) /app/classes  —— 本项目编译产物与 yml/xml 配置，体积很小，随每次发版变化
# 运行期由 entrypoint.sh 用 `java -cp /app/classes:/app/lib/*` 直接启动主类。
COPY --from=backend-builder --chown=cyrene:cyrene /app/extracted/lib /app/lib
COPY --from=backend-builder --chown=cyrene:cyrene /app/extracted/classes /app/classes
COPY --chown=cyrene:cyrene docker/backend/entrypoint.sh /app/entrypoint.sh

# Windows 检出可能带 CRLF，去掉 ^M 避免 bad interpreter
RUN sed -i 's/\r$//' /app/entrypoint.sh && chmod +x /app/entrypoint.sh

# 记录本镜像实际打包的启动模块，entrypoint 据此决定 profile 传参方式
ENV APP_STARTER=${STARTER}
ENV JAVA_OPTS="-Xms512m -Xmx512m -XX:+UseContainerSupport -Dfile.encoding=UTF-8"

USER cyrene

EXPOSE 9000

# 放行路由 /system/dashboard/index 无需登录，两个启动模块都提供，适合做存活探测
HEALTHCHECK --interval=10s --timeout=5s --start-period=40s --retries=12 \
  CMD curl -fsS http://127.0.0.1:9000/api/system/dashboard/index > /dev/null || exit 1

ENTRYPOINT ["/app/entrypoint.sh"]
