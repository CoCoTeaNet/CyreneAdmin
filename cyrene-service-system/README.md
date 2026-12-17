# cyrene-service-system

CyreneAdmin 的**系统业务模块**：用户 / 角色 / 菜单权限 / 字典 / 操作日志 / 仪表盘等后台核心能力。  依赖 `cyrene-common`，被 `cyrene-starter-springboot` 与 `cyrene-starter-solon` 共同引用。  本模块**不包含** Web 层（Controller、拦截器、框架配置），只提供 PO / DTO / VO、Service 实现、SQLToy 脚本与库表种子。

## 职责边界

| 放入本模块 | 不放入本模块 |
| --- | --- |
| 系统域实体与出入参（PO / DTO / VO） | 统一 API 外壳、公共枚举（见 `cyrene-common`） |
| 业务 Service 接口与实现 | Controller、过滤器、Sa-Token 路由拦截 |
| SQLToy XML、DDL / 初始化 SQL | 启动类、`@Configuration` / Solon `@Bean` |
| 系统配置模型 `AppSystemProp` | 前端页面、构建脚本 |

双 starter 共用同一套 Service，保证 Spring Boot / Solon 行为一致。

## 目录结构

```
cyrene-service-system/
├── pom.xml
├── README.md
└── src/main/
    ├── java/net/cocotea/cyreneadmin/
    │   ├── model/
    │   │   ├── po/              # 持久化实体（表映射）
    │   │   ├── dto/             # 入参：新增 / 更新 / 分页 / 登录等
    │   │   └── vo/              # 出参：列表、树、登录用户、仪表盘等
    │   ├── properties/
    │   │   └── AppSystemProp    # myapp.system.* 配置模型
    │   ├── service/             # 业务接口
    │   │   └── impl/            # SQLToy + Sa-Token 实现
    │   └── util/
    │       ├── LoginUtils       # 当前登录用户 ID
    │       └── SecurityUtils    # SM3+盐密码摘要
    └── resources/
        ├── db/                  # 建表与种子（供 AutoDdl / Docker init）
        │   └── DATABASE.md      # 库表 E-R 图与数据库文档
        └── sqltoy/system/       # 复杂查询 SQL XML
```

## 业务域一览

| 服务 | 主要能力 |
| --- | --- |
| `SysUserService` | 登录 / 登出上下文、CRUD、个人资料与改密、头像读写 |
| `SysRoleService` | 角色 CRUD、按菜单/权限分区授权、是否超管判定 |
| `SysMenuService` | 菜单树、用户菜单、角色已授权菜单、权限 Redis 缓存 |
| `SysDictionaryService` | 字典树 CRUD、启用项按分类缓存（前端展示值） |
| `SysLogService` | 操作/登录日志分页；按 `LogTypeEnum` 落库、错误日志 |
| `SysDashboardService` | 概览计数、主机/运行时系统信息 |

CRUD 类服务均实现 `cyrene-common` 的 `BaseService` / `DetailService` 契约。

## 核心设计说明

### 1. 模型分层

| 后缀 | 用途 |
| --- | --- |
| `*PO`（`model.po`） | 表实体，SQLToy 增删改查 |
| `*DTO` | 接口入参（含 `*PageDTO` 继承 `ApiPageDTO`） |
| `*VO` | 接口出参；树节点多用 Hutool `Tree` |

关联表：`SysUserRole`、`SysRoleMenu`。

### 2. 双框架事务注解

实现类在需要事务的方法上**同时**标注：

- `@Tran`（Solon，`solon-data` provided）
- `@Transactional`（Spring，`spring-tx` provided）

运行时由对应 starter 织入；本模块不打包事务实现，避免与双启动器冲突。

### 3. 认证与安全

- 会话与权限基于 **Sa-Token**（本模块仅依赖 `sa-token-core`）
- `LoginUtils`：从 `StpUtil` 取当前用户 ID（可空 / 抛异常两种）
- `SecurityUtils`：按 `AppSystemProp.passwordSalt` 做 **SM3 加盐** 摘要

### 4. 权限模型

- 菜单类型：`MenuTypeEnum`（目录 / 菜单 / 按钮）
- 角色授权：`SysRoleGrantDTO` 按「菜单 / 权限」分区替换，空集合清空该分区
- 超管：不受 `sys_role_menu` 约束，拥有全部菜单与权限
- 可选权限缓存：`AppSystemProp.permissionCache`；菜单变更时 `clearAllPermissionCache()`

### 5. 配置模型 `AppSystemProp`

由 starter 绑定 `myapp.system`（或等价前缀），字段包括：

| 字段 | 含义 |
| --- | --- |
| `password` / `passwordSalt` | 默认密码与加密盐 |
| `permissionCache` | 是否缓存用户权限 |
| `saveLog` | 是否持久化系统日志 |
| `excludes` | 鉴权放行路径 |
| `avatarPath` / `supportFiletype` | 头像目录与允许后缀 |

### 6. 数据库与 SQL

`resources/db/`（脚本需幂等，供 AutoDdl 使用）：

| 文件 | 说明 |
| --- | --- |
| [`DATABASE.md`](src/main/resources/db/DATABASE.md) | **库表 E-R 图与字段文档**（逻辑关联说明） |
| `ddl.sql` | 建库建表（utf8mb4）及存量列幂等迁移 |
| `init-data.sql` | 基础种子（用户、角色等） |
| `init-data-test.sql` | 测试环境额外数据 |
| `init-menu-zh.sql` / `init-menu-en.sql` | 中英文菜单种子 |

`resources/sqltoy/system/`：`sys_user` 以外的复杂查询（如 `sys_menu` / `sys_role` / `sys_log`）。

主要表：`sys_user`、`sys_role`、`sys_menu`、`sys_user_role`、`sys_role_menu`、`sys_dictionary`、`sys_log`。详见表结构与关系见 [`DATABASE.md`](src/main/resources/db/DATABASE.md)。

## 主要依赖

版本由父工程 `dependencyManagement` 统一管理：

- `cyrene-common`（必选）
- `sa-token-core`
- `solon-data` / `spring-tx`（**provided**，仅编译期注解）
- Lombok（provided）

## 使用方式

由 starter 引入即可：

```xml
<dependency>
    <groupId>net.cocotea</groupId>
    <artifactId>cyrene-service-system</artifactId>
</dependency>
```

单独编译：

```shell
mvn -pl cyrene-service-system -am compile
```

HTTP 接口由各 starter 的 Controller 暴露；契约说明见仓库 `doc-api/`（如 `SysUserController_api.md`）。

## 扩展建议

1. **新系统能力**：模型 + Service +（如需）SQL XML / DDL 放本模块；Controller 放对应 starter  
2. **新业务域**：优先新建独立 `cyrene-service-*` 模块，避免本模块无限膨胀  
3. **事务方法**：继续双注解 `@Tran` + `@Transactional`  
4. **公共能力**（分页外壳、枚举、Redis 封装）：下沉到 `cyrene-common`，不要回灌框架特有代码

## 相关文档

- 库表 E-R 与数据库文档：[src/main/resources/db/DATABASE.md](src/main/resources/db/DATABASE.md)
- 公共模块：[../cyrene-common/README.md](../cyrene-common/README.md)
- 仓库总览：[../readme.md](../readme.md)
- 接口文档：[../doc-api/](../doc-api/)
