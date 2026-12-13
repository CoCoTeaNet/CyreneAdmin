# 前端镜像：静态资源 + Nginx 反向代理到后端
# 构建：docker build -f docker/frontend/Dockerfile -t cocotea/cyrene-ui:latest .

# Stage 1: 构建前端产物
# node alpine 镜像不含 corepack，改用 npm 安装与 packageManager 对齐的 pnpm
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

# 余下源码与构建输入整体拷入（node_modules / dist 已由 .dockerignore 排除）。
# 不手写白名单：曾漏掉 .env.production 导致 VITE_API_CONTEXT_PATH 变 undefined，
# 以及 public/ 导致 favicon.ico 404。
COPY --chown=node:node cyrene-ui/ ./

# 兜底校验：缺 .env.production 时产物 URL 会变成 "undefined/system/..."，此处直接构建失败
RUN grep -q '^VITE_API_CONTEXT_PATH' .env.production

RUN pnpm run build

# Stage 2: Nginx 运行时
FROM nginx:1.30.9-alpine

LABEL maintainer="CyreneAdmin" \
      description="CyreneAdmin Frontend (Nginx + Vite dist)" \
      version="1.0.0"

RUN rm -f /etc/nginx/conf.d/default.conf

COPY --from=frontend-builder /home/node/app/dist/ /usr/share/nginx/html/
COPY docker/frontend/default.conf /etc/nginx/conf.d/default.conf

EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=5s --start-period=10s --retries=6 \
  CMD wget -q -O /dev/null http://127.0.0.1:8080/ || exit 1
