<div align="center">

# CyreneAdmin

</div>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17+-ED8B00?style=for-the-badge&logo=java&logoColor=white" alt="Java">
  <img src="https://img.shields.io/badge/Spring_Boot-3.5+-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white" alt="Spring Boot">
  <img src="https://img.shields.io/badge/Vue.js-3.5+-4FC08D?style=for-the-badge&logo=vue.js&logoColor=white" alt="Vue.js">
  <img src="https://img.shields.io/badge/Solon-3.10+-FF6600?style=for-the-badge" alt="Solon">
  <img src="https://img.shields.io/badge/SQLToy-6.0+-1488C6?style=for-the-badge" alt="SQLToy">
</p>

<p align="center">
  <a href="readme.md">简体中文</a> •
  <a href="README.en.md">English</a>
</p>

<p align="center">
  <a href="#简介">简介</a> •
  <a href="#特性">特性</a> •
  <a href="#技术架构">技术架构</a> •
  <a href="#c4-架构视图">C4 架构视图</a> •
  <a href="#环境要求">环境要求</a> •
  <a href="#快速开始">快速开始</a> •
  <a href="#项目结构">项目结构</a> •
  <a href="#文档">文档</a> •
  <a href="#许可证">许可证</a>
</p>

## 简介

CyreneAdmin 是一个现代化的后台管理系统，提供双框架支持（Spring Boot 与 Solon），集成权限管理、用户管理、菜单管理、字典管理、操作日志等核心功能。项目采用前后端分离架构：前端基于 Vue 3 + Element Plus，后端可选 Spring Boot 或 Solon。

## 特性

- 双框架支持：同时提供 Spring Boot 与 Solon 启动模块
- RBAC 权限控制：基于角色的菜单与按钮权限
- 系统字典：枚举显示值可配置，前端按缓存字典渲染
- 操作日志：记录用户操作行为
- 安全认证：集成 Sa-Token
- 国际化：前后端界面支持中英文切换

## 默认账户

- 管理员：`admin` / `123456`

## 技术架构

### 后端技术栈

| 技术 | 说明 | 版本 |
| --- | --- | --- |
| Java | 编程语言 | 17+ |
| Spring Boot | 应用框架 | 3.5.16 |
| Solon | 轻量级应用框架 | 3.10.7 |
| SQLToy | ORM 框架 | 6.0.18 |
| Sa-Token | 权限认证 | 1.46.0 |
| RedisX | Redis 客户端 | 1.8.6 |
| MySQL | 关系型数据库 | 8.4+ |
| Maven | 构建工具 | 3.x |

### 前端技术栈

| 技术 | 说明 | 版本 |
| --- | --- | --- |
| Vue | 前端框架 | 3.5+ |
| Element Plus | UI 组件库 | 2.14+ |
| Vue Router | 路由 | 5.x |
| Pinia | 状态管理 | 4.x |
| Axios | HTTP 客户端 | 1.20+ |
| Vite | 构建工具 | 8.x |
| pnpm | 包管理 | 10.30+ |

## C4 架构视图

采用 [C4 模型](https://c4model.com/) 从四个层级描述系统：**系统上下文**（系统与外部的关系）、**容器**（可独立部署的单元）、**组件**（容器内部的分层）、**部署**（每个容器实际跑在什么节点上）。四张图均由 Mermaid C4 语法渲染，可直接在 GitHub、GitLab、VS Code 等环境查看。

### 1. 系统上下文

CyreneAdmin 是面向内部人员的后台管理平台，**当前不依赖第三方外部系统**（无短信、邮件、对象存储、支付等集成），因此上下文只包含使用者与系统本身。

```mermaid
C4Context
    title CyreneAdmin 系统上下文

    Person(user, "后台用户", "管理员或普通角色，通过浏览器使用系统")

    System(cyrene, "CyreneAdmin", "后台管理平台：用户、角色、菜单权限、字典与操作日志")

    Rel(user, cyrene, "登录并管理数据", "HTTP / HTTPS")

        UpdateRelStyle(user, cyrene, $offsetX="-60", $offsetY="-25")
        UpdateLayoutConfig($c4ShapeInRow="90", $c4BoundaryInRow="4")
```

### 2. 容器视图

前端与后端是**两个独立容器**，由 `docker-compose.yml` 编排在同一个 bridge 网络 `cyrene-network` 上。前端容器内的 Nginx 既托管 SPA 静态产物，也承担 `/api/` 反向代理，因此浏览器只访问 `8080` 一个端口。

`CyreneUI` 容器内部的构成（Nginx 托管与反代规则、SPA 运行时、前端源码关注点）只在前端模块文档 [cyrene-ui/README.md](cyrene-ui/README.md) 展开，此处保持系统级粒度。

```mermaid
C4Container
    title CyreneAdmin 容器视图

    Person(user, "后台用户", "浏览器中的管理员或普通角色")

    System_Boundary(cyrene, "CyreneAdmin") {
        Container(ui, "CyreneUI", "Vue 3 + Vite + Element Plus / Nginx", "托管 SPA 构建产物，并把 /api 反向代理到后端")
        Container(server, "Cyrene Server", "Spring Boot 3.5 或 Solon 3.10 / JDK 17", "暴露 /api 下的 REST 接口，Sa-Token 负责会话与权限")
        ContainerDb(redis, "Redis", "Redis 7.4", "Sa-Token 会话、验证码、权限缓存、在线用户")
        ContainerDb(mysql, "MySQL", "MySQL 8.4", "业务数据：用户、角色、菜单、字典、操作日志")
    }

    Rel(user, ui, "访问页面", "HTTP :8080")
    Rel(ui, server, "调用 REST 接口", "/api 反向代理 → :9000")
    Rel(server, mysql, "读写业务数据", "SQLToy / JDBC")
    Rel(server, redis, "存会话与缓存", "RedisX / DB 1")

    UpdateRelStyle(ui, server, $offsetX="-20", $offsetY="40")
    UpdateLayoutConfig($c4ShapeInRow="3", $c4BoundaryInRow="1")
```

对应的部署事实：

| 容器 | 镜像 / 构建 | 对外端口 | 数据卷 | 启动依赖 |
| --- | --- | --- | --- | --- |
| `cyrene-ui` | `docker/frontend/Dockerfile`（pnpm 构建 + Nginx） | `8080` | 无（构建产物随镜像） | `cyrene-server` healthy |
| `cyrene-server` | `docker/backend/Dockerfile`（`STARTER` 选择 `springboot` / `solon`） | `9000` | `files_data` → `/data/files` | `mysql` healthy、`redis` started |
| `cyrene-mysql` | `mysql:8.4.13`，`utf8mb4_unicode_ci` | `3306` | `mysql_data` | 无 |
| `cyrene-redis` | `redis:7.4.12-alpine` | `6379` | `redis_data` | 无 |

> 后端容器实际**只运行其中一个启动模块**，由 `CYRENE_STARTER` 决定；两者共享同一套业务代码，见下方组件视图。

### 3. 组件视图

`cyrene-server` 内部按 Maven 模块划分为三层。图中箭头表示**运行期调用方向**，不是编译期依赖方向（编译期依赖见本节末尾）。

```mermaid
C4Component
    title CyreneAdmin 组件视图 — cyrene-server 内部

    Container(ui, "CyreneUI", "Vue 3 + Nginx", "浏览器中的后台界面")
    ContainerDb(mysql, "MySQL", "MySQL 8.4", "业务数据")
    ContainerDb(redis, "Redis", "Redis 7.4", "会话与缓存")

    Container_Boundary(server, "cyrene-server") {
        Component(web, "Web 接入层", "cyrene-starter-springboot / cyrene-starter-solon", "7 个 /system 接口、Sa-Token 鉴权、操作日志、全局异常")
        Component(biz, "系统业务层", "cyrene-service-system", "用户 / 角色 / 菜单 / 字典 / 日志 / 仪表盘，含 SQLToy XML")
        Component(core, "公共契约层", "cyrene-common", "ApiResult、ApiPage、枚举、RedisService、AutoDdl")
    }

    Rel(ui, web, "调用 /api 接口", "JSON over HTTP")
    Rel(web, biz, "调用 Service")
    Rel(web, core, "返回 ApiResult、在线续期")
    Rel(biz, core, "复用外壳与 RedisService")
    Rel(biz, mysql, "增删改查", "SQLToy LightDao")
    Rel(core, redis, "读写键值", "RedisClient")

    UpdateRelStyle(web, core, $offsetX="0", $offsetY="-60")
    UpdateRelStyle(biz, core, $offsetX="0", $offsetY="40")
    UpdateRelStyle(biz, mysql, $offsetX="0", $offsetY="-20")
    UpdateLayoutConfig($c4ShapeInRow="3", $c4BoundaryInRow="1")
```

各层职责：

| 层 | 模块 | 主要内容 |
| --- | --- | --- |
| Web 接入层 | `cyrene-starter-springboot` / `cyrene-starter-solon` | 启动类、7 个 Controller、Sa-Token 鉴权、操作日志拦截、全局异常、序列化配置 |
| 系统业务层 | `cyrene-service-system` | 6 个 Service（用户 / 角色 / 菜单 / 字典 / 日志 / 仪表盘）、PO/DTO/VO、SQLToy XML、建表与种子 SQL |
| 公共契约层 | `cyrene-common` | `ApiResult` / `ApiPage` 外壳、枚举、`BaseService` 契约、`RedisService`、`AutoDdlExecutor`、文件与参数工具 |

编译期模块依赖（与上图箭头方向不同，注意区分）：

```text
cyrene-starter-springboot ─┐
                           ├──→ cyrene-service-system ──→ cyrene-common
cyrene-starter-solon ──────┘
```

两个 starter 之间互不依赖；`cyrene-service-system` 不含 Controller，Web 层由各 starter 各自实现。

### 4. 部署视图

「容器视图」只回答“有哪几个可部署单元”，「部署视图」进一步落到**每个容器实际跑在哪个节点、暴露哪个端口、挂了哪些卷、谁启动依赖谁**。下图对应仓库根目录 `docker-compose.yml` 的默认编排（单机 Docker Compose）。

```mermaid
C4Deployment
    title CyreneAdmin 部署视图 — docker-compose.yml（单机）

    Deployment_Node(host, "宿主机", "Linux / Windows，Docker Engine + Docker Compose") {
        Deployment_Node(net, "cyrene-network", "bridge 网络，容器间按服务名互通") {
            Deployment_Node(uiNode, "cyrene-ui", "nginx:1.31.11-alpine-slim，8080→8080") {
                Container(nginx, "Nginx", "静态资源 + 反向代理", "托管 SPA dist，/api/ 反代到 cyrene-server:9000")
            }
            Deployment_Node(serverNode, "cyrene-server", "eclipse-temurin:17-jre-jammy，9000→9000，非 root 用户 cyrene") {
                Container(server, "classes + lib 分层", "Spring Boot 3.5 或 Solon 3.10", "由 APP_STARTER 选择启动方式与 profile")
            }
            Deployment_Node(mysqlNode, "cyrene-mysql", "mysql:8.4.13，3306→3306") {
                ContainerDb(mysql, "MySQL 8.4", "库 cyrene_admin，utf8mb4_unicode_ci", "首次启动执行 ddl 与种子脚本")
            }
            Deployment_Node(redisNode, "cyrene-redis", "redis:7.4.12-alpine，6379→6379") {
                ContainerDb(redis, "Redis 7.4", "DB 1", "Sa-Token 会话、验证码、权限缓存、在线用户")
            }
        }
    }

    Rel(nginx, server, "proxy_pass /api/", "HTTP :9000")
    Rel(server, mysql, "读写业务数据", "JDBC :3306")
    Rel(server, redis, "RedisX", ":6379")

    UpdateRelStyle(nginx, server, $offsetX="-20", $offsetY="30")
    UpdateRelStyle(server, mysql, $offsetX="0", $offsetY="-20")
    UpdateLayoutConfig($c4ShapeInRow="2", $c4BoundaryInRow="1")
```

与图对应的编排细节：

| 维度 | 说明 |
| --- | --- |
| **启动顺序** | `cyrene-mysql` 健康检查通过 → `cyrene-server` 启动并等待自身健康检查通过 → `cyrene-ui` 启动。`cyrene-redis` 只需 `service_started`，不要求 healthy |
| **健康检查** | 后端：`curl http://127.0.0.1:9000/api/system/dashboard/index`；前端：`wget http://127.0.0.1:8080/`；MySQL：`mysqladmin ping` |
| **持久化卷** | `mysql_data` → `/var/lib/mysql`、`redis_data` → `/data`、`files_data` → `/data/files`（头像等上传文件） |
| **只读挂载** | `./docker/mysql/conf.d` → `/etc/mysql/conf.d:ro`（字符集配置） |
| **初始化脚本** | MySQL 首次建库时挂载执行 `ddl.sql`、`init-data.sql`、`init-menu-zh.sql`；之后每次启动由后端 `AutoDdlExecutor` 幂等重跑（`INSERT IGNORE` / `CREATE TABLE IF NOT EXISTS`） |
| **启动模块切换** | 构建参数 `STARTER` 与镜像 tag 跟随 `CYRENE_STARTER`（默认 `springboot`）。Spring Boot 通过 `SPRING_PROFILES_ACTIVE=docker` 读取 `application-docker.yml`；Solon 由 `entrypoint.sh` 追加 `--env=docker` 读取 `app-docker.yml` |
| **镜像分层** | 后端镜像把 fat jar 拆成两层：`/app/lib`（第三方依赖 jar，改动少、可复用缓存）与 `/app/classes`（业务代码与配置，随发版更新）；`entrypoint.sh` 以 `java -cp /app/classes:/app/lib/*` 直接启动主类 |
| **暴露端口** | 四个端口都直接映射到宿主机（8080 / 9000 / 3306 / 6379），适合本地开发；生产应只暴露 `8080`（或由外层网关 TLS 终止），MySQL 与 Redis 不对公网开放 |

### 未覆盖的层级

- **动态视图（C4Dynamic）**：登录是「验证码 → SM2 加密 → 换 token」的多步交互，建议用时序图单独维护
- 库表结构见 [E-R 图与数据库文档](cyrene-service-system/src/main/resources/db/DATABASE.md)

## 环境要求

- JDK 17+
- Maven 3.6+
- MySQL 8.0+
- Redis 5.0+
- Node.js 20+（前端）
- pnpm 10+（推荐，与 `packageManager` 字段对齐）

## 快速开始

### Docker Compose（推荐）

仓库内 `docker-compose.yml` 会一并启动 **前后端两个容器** + MySQL + Redis。前端容器为 Nginx 托管构建产物并反代 `/api/`；后端容器打哪个启动模块由 `CYRENE_STARTER` 决定。

> 后端镜像同时支持 **Spring Boot** 与 **Solon** 两个启动模块，默认 `springboot`。切换只需设置环境变量，无需改文件。

```shell
docker compose up -d --build

# 或切换到 Solon 启动模块
CYRENE_STARTER=solon docker compose up -d --build
```

Windows PowerShell 写法：

```powershell
$env:CYRENE_STARTER = "solon"
docker compose up -d --build
```

启动后访问：

| 入口 | 地址 |
| --- | --- |
| 前端（Nginx） | http://localhost:8080 |
| 后端 API | http://localhost:9000/api |

常用命令：

```shell
docker compose logs -f cyrene-ui        # 前端
docker compose logs -f cyrene-server    # 后端
docker compose down
# 清空数据卷后重建（会重新执行种子脚本）
docker compose down -v && docker compose up -d --build
```

说明：

- MySQL 已强制 `utf8mb4`（见 `docker/mysql/conf.d/charset.cnf`），避免中文种子双重编码
- 后端 profile 统一为 `docker`：Spring Boot 读 `application-docker.yml`（`SPRING_PROFILES_ACTIVE=docker`），Solon 读 `app-docker.yml`（入口脚本传 `--env=docker`）
- 镜像名：前端 `cocotea/cyrene-ui:latest`；后端 `cocotea/cyrene-server:springboot` / `cocotea/cyrene-server:solon`（tag 跟随启动模块，两个变体互不覆盖）
- 单独构建某个变体：

  ```shell
  docker build -f docker/backend/Dockerfile --build-arg STARTER=solon -t cocotea/cyrene-server:solon .
  ```

- 上传文件持久化在命名卷 `files_data`（容器内 `/data/files`）

### 本地开发

**后端（Spring Boot 示例）**

```shell
# 先准备好本地 MySQL / Redis，并按需修改 application.yml 连接信息
mvn -pl cyrene-starter-springboot -am spring-boot:run
```

**后端（Solon 示例）**

```shell
mvn -pl cyrene-starter-solon -am package -DskipTests
java -jar cyrene-starter-solon/target/launcher.jar
```

**前端**

```shell
cd cyrene-ui
pnpm install
pnpm run dev
```

## 演示图片

<table>
  <tr>
    <td align="center">
      <img src="doc-img/1.png" alt="系统主界面" width="400"/>
      <br/>
    </td>
    <td align="center">
      <img src="doc-img/2.png" alt="权限管理" width="400"/>
      <br/>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="doc-img/3.png" alt="操作日志" width="400"/>
      <br/>
    </td>
    <td align="center">
      <img src="doc-img/4.png" alt="系统架构" width="400"/>
      <br/>
    </td>
  </tr>
</table>

## 项目结构

```
CyreneAdmin/
├── cyrene-common/                 # 公共模块（自述：cyrene-common/README.md）
├── cyrene-service-system/         # 系统服务模块（自述：cyrene-service-system/README.md）
│   └── src/main/resources/
│       ├── db/                    # 建表与初始化数据（auto-ddl / docker init）
│       │   └── DATABASE.md        # 库表 E-R 图与数据库文档
│       └── sqltoy/                # SQLToy SQL 文件
├── cyrene-starter-solon/          # Solon 启动模块（自述：cyrene-starter-solon/README.md）
├── cyrene-starter-springboot/     # Spring Boot 启动模块（自述：cyrene-starter-springboot/README.md）
├── cyrene-ui/                     # 前端 UI
├── docker/
│   ├── backend/Dockerfile         # 后端镜像（Spring Boot，暴露 9000）
│   ├── frontend/Dockerfile        # 前端镜像（Vite 构建 + Nginx，暴露 8080）
│   ├── frontend/default.conf      # Nginx 静态资源与 /api 反代
│   └── mysql/conf.d/              # MySQL utf8mb4 配置
└── docker-compose.yml             # 一键编排（cyrene-ui + cyrene-server）
```

## 文档

- 系统模块自述：[cyrene-service-system/README.md](cyrene-service-system/README.md)
- Solon 启动模块自述：[cyrene-starter-solon/README.md](cyrene-starter-solon/README.md)
- Spring Boot 启动模块自述：[cyrene-starter-springboot/README.md](cyrene-starter-springboot/README.md)
- 库表 E-R 与数据库文档：[cyrene-service-system/src/main/resources/db/DATABASE.md](cyrene-service-system/src/main/resources/db/DATABASE.md)
- 公共模块自述：[cyrene-common/README.md](cyrene-common/README.md)
- 接口文档：[doc-api/](doc-api/)

## 许可证

本项目采用 MIT 许可证，详情请参见 [LICENSE](LICENSE) 文件。

## 致谢

感谢以下开源项目的贡献：

- [Solon](https://solon.noear.org/)
- [Spring Boot](https://spring.io/projects/spring-boot)
- [SQLToy](https://github.com/sagframe/sagacity-sqltoy)
- [Sa-Token](https://sa-token.cc/)
- [Hutool](https://hutool.cn/)
- [Vue.js](https://vuejs.org/)
- [Element Plus](https://element-plus.org/)
- [Vite](https://vitejs.dev/)
