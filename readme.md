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
