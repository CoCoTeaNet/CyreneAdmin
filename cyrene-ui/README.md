# CyreneAdmin-Vue

CyreneAdmin 的**前端模块**（目录 `cyrene-ui`）：Vue 3 + Vite 单页应用，构建产物由 Nginx 托管，并把 `/api/` 反向代理到后端容器。

技术栈：Vue `3.5`、Vite `8.3`、Element Plus `2.14`、Pinia `4`、vue-router `5`、vue-i18n `11`、axios；构建产物部署在 `nginx:1.31-alpine-slim`，监听 `8080`。

## 开始使用
```shell
# 配置 fnm 环境
fnm env --use-on-cd | Out-String | Invoke-Expression
fnm use --install-if-missing 20
# 使用pnpm
corepack enable pnpm
# 安装依赖
pnpm install
# 启动开发环境
pnpm dev
# 打包
pnpm build
```

备注：[解决签名失效问题](https://pnpm.nodejs.cn/installation#using-corepack)

## C4 视图（前端视角）

本节只描述**前端自己的容器边界**。系统上下文、后端容器与 `cyrene-server` 内部组件属于系统级视图，统一维护在仓库总览的 [C4 架构视图](../readme.md#c4-架构视图)，此处不重复，避免两处长期不同步。

### 容器视图

`CyreneUI` 容器内只有两部分：Nginx 负责静态托管与 `/api` 反代，SPA 构建产物在浏览器中执行。后端 `Cyrene Server` 在本模块视角下当作**外部系统**看待——前端只依赖它的 `/api` 契约。

```mermaid
C4Container
    title CyreneUI 容器视图（前端视角）

    Person(admin, "后台用户", "浏览器中的管理员或普通角色")

    Container_Boundary(ui, "CyreneUI") {
        Container(nginx, "Nginx", "nginx:1.31-alpine-slim", "托管静态资源，并把 /api 反向代理到后端")
        Container(spa, "SPA 应用", "Vue 3 + Vite + Element Plus", "hash 路由单页应用，运行在浏览器中")
    }

    System_Ext(server, "Cyrene Server", "REST API，/api 前缀，Sa-Token 鉴权")

    Rel(admin, nginx, "访问页面", "HTTP :8080")
    Rel(nginx, spa, "托管静态产物", "同源加载，回退 index.html")
    Rel(spa, server, "调用 REST 接口", "/api 经 Nginx 反向代理")

    UpdateRelStyle(nginx, spa, $offsetX="0", $offsetY="40")
    UpdateLayoutConfig($c4ShapeInRow="3", $c4BoundaryInRow="1")
```

容器事实：

| 项 | 值 |
| --- | --- |
| 构建 | `docker/frontend/Dockerfile`：`node:26-alpine` + pnpm `10.30.3` 构建 → `nginx:1.31.11-alpine-slim` 运行 |
| 端口 | `8080`（容器内与宿主机一致） |
| 静态根目录 | `/usr/share/nginx/html`，即 Vite `dist` 产物 |
| 后端地址 | `cyrene-server:9000`，仅出现在 Nginx 配置中，前端代码不感知 |
| 数据卷 | 无，产物随镜像，发版即整体替换 |
| 健康检查 | `wget -q -O /dev/null http://127.0.0.1:8080/`，间隔 10s |

### Nginx 运行时规则

`docker/frontend/default.conf` 定义的前端运行时行为（改动此处或 `.env.*` 都需要重新构建镜像）：

| 规则 | 作用 |
| --- | --- |
| `try_files $uri $uri/ /index.html` | SPA history 路由回退，刷新子路由不 404 |
| `location ^~ /api/` | 反代到 `cyrene-server:9000/api/`，`^~` 保证优先于下方静态资源正则 |
| `proxy_read_timeout 300s` | 导出、下载类长耗时接口不断连 |
| `Upgrade` / `Connection` 透传 | `/api/` 下的 WebSocket 升级请求可直通后端 |
| 静态资源 `expires 7d` + `immutable` | 带指纹的 js/css/图片长缓存 |
| `location = /index.html` → `no-cache` | 入口文件不缓存，发版立即生效 |
| `client_max_body_size 20m` | 头像等上传上限（后端 `multipart` 另有 10MB 限制） |
| `server_tokens off` | 响应头不暴露 Nginx 版本 |
| `gzip` | 压缩 js / css / json / xml / svg |

### 前端源码关注点

| 关注点 | 实现位置 | 说明 |
| --- | --- | --- |
| 路由与登录守卫 | `src/router/index.ts` | hash 路由；`beforeEach` 校验 `localStorage.userInfo` 的 token 或 `Authorization` Cookie，未登录跳 `Login` |
| 路由表 | `src/router/modules/routes.ts` | 静态定义，未按菜单动态 `addRoute` |
| 侧边栏菜单 | `src/stores/menu.ts` | 菜单树由 `/system/user/menus` 下发并缓存；另含多标签页（tabs）状态 |
| 登录态与按钮级权限 | `src/stores/user.ts` | token 存 `localStorage.userInfo`；`hasPermission()` 对超管 `["*"]` 直接放行 |
| 请求封装 | `src/utils/axios-util.ts` | baseURL 固定为 `/api/`，自动附加 `Authorization` 头；文件下载走 `responseType: blob` |
| 响应反馈 | `src/api/ApiFeedback.ts` | 按 `ApiResult` 码值统一 `ElMessage` 提示，登录失效时跳转登录页 |
| 静态资源地址 | `.env.*` 的 `VITE_API_CONTEXT_PATH` | 头像等图片/上传地址依赖它，缺失会导致 URL 拼成 `undefined/...`（构建期有 `grep` 断言兜底） |
| 密码加密 | `src/utils/smUtil.js` | 登录前用 SM2 公钥加密密码 |

### 开发与生产的路径差异

两条链路的 `/api` 前缀语义一致，但转发方式不同：

```text
开发：浏览器 → Vite dev server :8080 → 代理 rewrite /api → http://localhost:9000/api
生产：浏览器 → Nginx :8080 → proxy_pass /api/ → http://cyrene-server:9000/api/
```

因此本地调试后端时，只需保证后端监听 `9000` 且 `context-path=/api`，无需改动前端代码。

### 未覆盖的层级

- **组件视图（C4Component）**：前端 `views` / `components` / `stores` 属于 MVVM 分层而非可部署单元，用组件图表达收益有限，故未绘制
- **动态视图（C4Dynamic）**：登录是「验证码 → SM2 加密 → 换 token」的多步交互，见接口文档 [`doc-api/SysLoginController_api.md`](../doc-api/SysLoginController_api.md)

## 相关文档

- 仓库总览与系统级 C4 视图：[../readme.md](../readme.md)
- Spring Boot 启动模块：[../cyrene-starter-springboot/README.md](../cyrene-starter-springboot/README.md)
- Solon 启动模块：[../cyrene-starter-solon/README.md](../cyrene-starter-solon/README.md)
- 接口文档：[../doc-api/](../doc-api/)
