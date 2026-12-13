#!/bin/sh
# 后端容器入口：按镜像构建时选择的启动模块决定 profile 传参方式
set -eu

case "${APP_STARTER:-springboot}" in
  springboot)
    # Spring Boot 通过环境变量激活 profile（compose 中已设 SPRING_PROFILES_ACTIVE=docker）
    exec java $JAVA_OPTS -jar /app/app.jar
    ;;
  solon)
    # Solon 通过启动参数指定环境，对应 classpath 下的 app-docker.yml
    exec java $JAVA_OPTS -jar /app/app.jar --env=docker
    ;;
  *)
    echo "ERROR: 未知的 APP_STARTER='${APP_STARTER}'，仅支持 springboot / solon" >&2
    exit 1
    ;;
esac
