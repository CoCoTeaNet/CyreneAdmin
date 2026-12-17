#!/bin/sh
# 后端容器入口：按镜像构建时选择的启动模块决定主类与 profile 传参方式
set -eu

# 运行期以 classpath 方式启动：
#   /app/classes  业务 class 与配置（独立镜像层，随发版更新）
#   /app/lib/*    第三方依赖 jar（独立镜像层，业务代码变更时可复用缓存）
# 这里保留双引号，避免 shell 把 * 展开成当前目录下的文件名；* 由 JVM 自己展开为 lib 下所有 jar。
APP_CLASSPATH="/app/classes:/app/lib/*"

case "${APP_STARTER:-springboot}" in
  springboot)
    # Spring Boot 通过环境变量激活 profile（compose 中已设 SPRING_PROFILES_ACTIVE=docker）
    exec java $JAVA_OPTS -cp "$APP_CLASSPATH" net.cocotea.cyreneadmin.SpringStarter
    ;;
  solon)
    # Solon 通过启动参数指定环境，对应 classpath 下的 app-docker.yml
    exec java $JAVA_OPTS -cp "$APP_CLASSPATH" net.cocotea.cyreneadmin.SolonStarter --env=docker
    ;;
  *)
    echo "ERROR: 未知的 APP_STARTER='${APP_STARTER}'，仅支持 springboot / solon" >&2
    exit 1
    ;;
esac
