# cyrene-starter-springboot

CyreneAdmin 的 **Spring Boot 启动模块**：负责把 `cyrene-service-system` 的业务能力组装成可运行的 HTTP 服务。  本模块提供启动类、Web 层 Controller、框架装配（Sa-Token / SQLToy / Redis / FastJSON）、全局异常与操作日志拦截。业务逻辑一律不写在这里。

Spring Boot `3.5.16`，Spring Framework `6.2.19`，JDK 17。

> 与 [`cyrene-starter-solon`](../cyrene-starter-solon/) 等价：两者引用**同一套** Service 实现，只替换 Web 框架与装配方式。差异见[与 Solon 启动模块对照](#与-solon-启动模块对照)。

## 职责边界

| 放入本模块 | 不放入本模块 |
| --- | --- |
| 启动类 `SpringStarter` | 实体、DTO、VO（见 `cyrene-service-system`） |
| Controller（`/system/**`） | 业务规则、SQL、事务（Service 层） |
| `@Configuration` 装配：数据源、Redis、Sa-Token、FastJSON | 通用外壳 `ApiResult` / `ApiPage` / 枚举（见 `cyrene-common`） |
| 拦截器 / 全局异常 / `StpInterface` 实现 | 建表与种子 SQL（`cyrene-service-system/src/main/resources/db`） |
| `application*.yml`、`logback.xml`、`banner.txt` | 前端页面与构建 |

## 目录结构

```
cyrene-starter-springboot/
├── pom.xml
└── src/main/
    ├── java/net/cocotea/cyreneadmin/
    │   ├── SpringStarter.java              # @SpringBootApplication 启动类
    │   ├── config/
    │   │   ├── AppConfig.java              # myapp.* 绑定、RedisClient、AutoDdl Runner
    │   │   ├── AutoDdlProperties.java      # myapp.auto-ddl.* 配置模型
    │   │   ├── WebMvcConfig.java           # 拦截器、FastJSON 转换器、Sa-Token 过滤器与 Redis DAO
    │   │   └── ServiceBeanDefinitionRegistryPostProcessor.java  # 手动注册 Service Bean
    │   ├── controller/                     # 7 个 Controller，统一前缀 /system
    │   ├── handler/
    │   │   ├── WebApiInterceptor.java      # 请求日志 + 在线续期 + 操作日志落库
    │   │   ├── GlobalExceptionInterceptor.java  # @RestControllerAdvice
    │   │   ├── StpInterfaceInterceptor.java     # Sa-Token 权限/角色来源
    │   │   └── SqlToyUnifyFieldsHandler.java    # 审计字段自动填充
    │   └── util/IpUtils.java               # 代理场景取真实 IP
    └── resources/
        ├── application.yml                 # 默认（本地开发）
        ├── application-docker.yml          # docker profile：mysql / redis 服务名
        ├── logback.xml                     # 控制台 + 按天滚动文件
        └── banner.txt
```

## 构建与运行

```shell
# 本地开发（需自行准备 MySQL / Redis，先改 application.yml）
mvn -pl cyrene-starter-springboot -am spring-boot:run

# 打包（产物为 target/launcher.jar，由 spring-boot-maven-plugin repackage）
mvn -pl cyrene-starter-springboot -am package -DskipTests
java -jar cyrene-starter-springboot/target/launcher.jar

# 指定 profile
java -jar target/launcher.jar --spring.profiles.active=docker
```

Docker 部署由仓库 `docker-compose.yml` 驱动，镜像构建时用 `STARTER` 选择本模块：

```shell
docker compose up -d --build                       # 默认 springboot
docker build -f docker/backend/Dockerfile --build-arg STARTER=springboot -t cocotea/cyrene-server:springboot .
```

容器内由 `docker/backend/entrypoint.sh` 注入 `SPRING_PROFILES_ACTIVE=docker`，因此读取 `application-docker.yml`。

## 配置说明

### 端口与上下文

| 配置 | 值 | 说明 |
| --- | --- | --- |
| `server.port` | `9000` | 后端端口 |
| `server.servlet.context-path` | `/api` | 所有接口带 `/api` 前缀，与前端 `VITE_API_CONTEXT_PATH` 对齐 |

### `myapp.*`（应用自身参数）

由 `AppConfig` 显式绑定到 `AppSystemProp`（`@Value` 逐个注入，非宽松绑定）：

| 配置 | 含义 | Spring Boot 侧是否绑定 |
| --- | --- | --- |
| `myapp.password` | 新建用户默认密码 | 是 |
| `myapp.password-salt` | 密码摘要（SM3）加盐 | 是 |
| `myapp.permission-cache` | 是否缓存用户权限 | 是 |
| `myapp.save-log` | 是否持久化操作/登录日志 | 是 |
| `myapp.excludes` | 免登录放行路径，逗号分隔 | 是 |
| `myapp.file.avatar` | 头像保存目录 | 是 |
| `myapp.file.support-filetype` | 上传允许的文件后缀（逗号分隔） | 是 |
| `myapp.rd1.server` / `db` / `password` | Redis 连接（`RedisClient`） | 是 |
| `myapp.auto-ddl.enabled` | 启动时执行建表与种子脚本 | 是 |
| `myapp.auto-ddl.scripts` | 脚本列表，按序执行，支持 `classpath:` / `file:` | 是 |

### 其他配置块

| 配置 | 说明 |
| --- | --- |
| `spring.datasource.*` | HikariCP + MySQL；`application-docker.yml` 指向 `mysql:3306` |
| `spring.sqltoy.sqlResourcesDir` | `classpath:sqltoy`，加载各模块 SQL XML |
| `spring.sqltoy.unify-fields-handler` | 指向 `SqlToyUnifyFieldsHandler` |
| `spring.servlet.multipart.max-file-size` | 上传上限 10MB |
| `sa-token.*` | token 名 `Authorization`、有效期、并发登录、token 风格 |
| `spring.mvc.pathmatch.matching-strategy` | `ant_path_matcher`，兼容旧的路径匹配语义 |

### Profile

| 文件 | 场景 | 差异 |
| --- | --- | --- |
| `application.yml` | 本地开发 | `127.0.0.1:6379`、`./files/`、直连本机 MySQL |
| `application-docker.yml` | 容器 | `redis:6379`、`/data/files/`、`mysql:3306`、`useSSL=false&allowPublicKeyRetrieval=true` |

## 核心组件

| 组件 | 作用 |
| --- | --- |
| `SpringStarter` | `SpringApplication.run`；启动后打印权限缓存开关并记录 `GlobalConst.START_TIME` |
| `AppConfig` | 装配 `AppSystemProp`、`AutoDdlProperties`、`RedisClient`；`ApplicationRunner` 在最高优先级执行 AutoDdl |
| `WebMvcConfig` | 注册 Sa-Token 登录拦截器与 `WebApiInterceptor`；FastJSON 消息转换器；`SaServletFilter` 安全响应头；`SaTokenDao` 改用 Redis |
| `ServiceBeanDefinitionRegistryPostProcessor` | 手动注册 Service Bean（见下） |
| `WebApiInterceptor` | 打印请求、在线用户续期、请求成功后写操作日志 |
| `GlobalExceptionInterceptor` | 统一异常 → `ApiResult`，并写错误日志 |
| `StpInterfaceInterceptor` | 提供用户权限码与角色 key，超管直接返回 `*` |
| `SqlToyUnifyFieldsHandler` | 新增/更新时自动填充 `createBy` / `createTime` / `updateBy` / `updateTime` / `deleteStatus` / `sort` |
| `IpUtils` | 依次取 `x-forwarded-for` → `Proxy-Client-IP` → `WL-Proxy-Client-IP` → `remoteAddr` |

## 关键设计说明

### 1. 为什么手动注册 Service Bean

`cyrene-service-system` 的 `*ServiceImpl` **不带** `@Service`（否则 Solon 侧也要被 Spring 扫描语义污染），因此本模块用 `BeanDefinitionRegistryPostProcessor` 按构造函数显式装配：

```text
redisService  <- redisClient
securityUtils <- appSystemProp
sysDictionaryService <- lightDao
sysLogService        <- appSystemProp, lightDao
sysDashboardService  <- lightDao, redisService
sysRoleService       <- lightDao, redisService
sysMenuService       <- lightDao, redisService, sysRoleService
sysUserService       <- appSystemProp, redisService, securityUtils, lightDao, sysRoleService
```

`lightDao` 由 `sagacity-sqltoy-spring-starter` 自动提供。新增 Service 时**必须**在这里补一行，否则注入失败。

### 2. 鉴权链

```text
SaServletFilter（安全响应头）
  └─ SaInterceptor(checkLogin)  ← excludePathPatterns(myapp.excludes)
       └─ WebApiInterceptor（日志 / 在线续期）
            └─ @SaCheckPermission / @SaCheckRole（方法级）
```

- `myapp.excludes` 默认放行 `/system/dashboard/index`、`/system/login`、`/system/captcha`、`/`，启动时打印到日志
- 权限码来源 `StpInterfaceInterceptor`：超管返回 `["*"]`；其余按 `myapp.permission-cache` 决定实时查库或读 Redis 缓存
- 角色 key：`role:super:admin` / `role:simple:admin`，查询类接口用 `SaMode.OR` 放行其一

### 3. 操作日志：成功与失败各一条

| 场景 | 写入点 | 条件 |
| --- | --- | --- |
| 成功 | `WebApiInterceptor.afterCompletion` | 方法带 `@LogPersistence(logType = OPERATION)` 且已登录 |
| 失败 | `GlobalExceptionInterceptor.saveLog` | `BusinessException` / 校验异常 / 未登录 / 权限不足等 |

两条路径通过请求属性 `cyrene.request.log.saved` 互斥，避免同一请求同时落成功 + 失败两条。日志异步落库（`ThreadUtil.execAsync`），且 `LoginUtils.loginId()` 必须在**请求线程**内先解析（Sa-Token 上下文基于 ThreadLocal，异步线程取不到）。

写接口（`add` / `update` / `delete` / `deleteBatch` / `grant*`）均已标注 `@LogPersistence`。新增写接口时别忘了加。

### 4. 统一响应与序列化

- 所有接口返回 `ApiResult<T>`，分页返回 `ApiPage<T>`（定义在 `cyrene-common`）
- `FastJsonHttpMessageConverter` 配置：日期 `yyyy-MM-dd HH:mm:ss`、`null` 值保留、空数字写 0、空字符串写 `""`、`BrowserCompatible`

### 5. AutoDdl

`myapp.auto-ddl.enabled=true` 时，在应用启动（最高优先级 `ApplicationRunner`）执行 `ddl.sql` → `init-data.sql` → `init-menu-zh.sql`。脚本要求**幂等**，可重复执行。

### 6. 登录流程（`SysLoginController`）

1. `GET /system/captcha?timestamp=` → 生成 `captchaId` + 4 位图片验证码 + SM2 密钥对，均写 Redis（300s）
2. 前端用 `publicKey` 对密码做 SM2 加密
3. `POST /system/login` → 校验验证码 → 用 Redis 中私钥解密密码 → `userService.login` → 删除密钥缓存 → 写登录日志 → 返回 token

## 接口一览

统一前缀 `/api/system`。「鉴权」列中「登录」表示需登录态（全局拦截器），其余为 `@SaCheckPermission` 权限码或 `@SaCheckRole` 角色。

| 接口 | 方法 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| `/login` | POST | 放行 | 登录，返回 token |
| `/logout` | POST | 登录 | 退出，清理权限与在线用户缓存 |
| `/loginInfo` | GET | 登录 | 当前用户信息 + 按钮级权限 |
| `/user/menus` | GET | 登录 | 当前用户菜单树 |
| `/captcha` | GET | 放行 | 图形验证码 + SM2 公钥 |
| `/dashboard/index` | GET | 放行 | 存活探测 |
| `/dashboard/getCount` | GET | 登录 | 概览计数 |
| `/dashboard/getSystemInfo` | GET | 登录 | 主机 / 运行时信息 |
| `/user/add` | POST | `system:user:add` | 新增用户（记日志） |
| `/user/update` | POST | `system:user:update` | 更新用户（记日志） |
| `/user/delete/{id}` | POST | `system:user:delete` | 删除单个（记日志） |
| `/user/deleteBatch` | POST | `system:user:delete` | 批量删除（记日志） |
| `/user/listByPage` | POST | 角色 | 用户分页 |
| `/user/getDetail` | GET | 登录 | 个人信息 |
| `/user/updateByUser` | POST | 登录 | 修改个人资料 |
| `/user/doModifyPassword` | POST | 登录 | 修改密码 |
| `/user/getAvatar` | GET | 登录 | 读取头像 |
| `/user/avatar/upload` | POST | 登录 | 上传头像 |
| `/role/add` | POST | `system:role:add` | 新增角色（记日志） |
| `/role/update` | POST | `system:role:update` | 更新角色（记日志） |
| `/role/delete/{id}` | POST | `system:role:delete` | 删除（记日志） |
| `/role/deleteBatch` | POST | `system:role:delete` | 批量删除（记日志） |
| `/role/grantPermissionsByRoleId` | POST | `system:role:grant` | 授权（记日志） |
| `/role/listByPage` | POST | 角色 | 角色分页 |
| `/menu/add` | POST | `system:menu:add` | 新增菜单（记日志） |
| `/menu/update` | POST | `system:menu:update` | 更新菜单（记日志） |
| `/menu/deleteBatch` | POST | `system:menu:delete` | 批量删除（记日志） |
| `/menu/listByPage` | POST | 角色 | 菜单分页 |
| `/menu/listByTree` | POST | 角色 | 菜单树 |
| `/menu/listByTreeAsRoleSelection` | POST | 角色 | 授权用菜单树 |
| `/menu/listByRoleId/{roleId}` | GET | 角色 | 角色已授权菜单 |
| `/dictionary/add` | POST | `system:dictionary:add` | 新增字典（记日志） |
| `/dictionary/update` | POST | `system:dictionary:update` | 更新字典（记日志） |
| `/dictionary/deleteBatch` | POST | `system:dictionary:delete` | 批量删除（记日志） |
| `/dictionary/listByTree` | POST | 角色 | 字典树 |
| `/dictionary/listByPage` | POST | 角色 | 字典分页 |
| `/dictionary/cache` | POST | 登录 | 启用项按分类缓存 |
| `/log/listByPage` | POST | 角色 | 操作日志分页 |
| `/log/deleteBatch` | POST | `system:log:delete` | 批量删除日志（记日志） |

字段级细节见 [`doc-api/`](../doc-api/)。

## 与 Solon 启动模块对照

| 维度 | cyrene-starter-springboot | cyrene-starter-solon |
| --- | --- | --- |
| 启动类 | `SpringStarter`（`@SpringBootApplication`） | `SolonStarter`（`@SolonMain`） |
| 装配方式 | `@Configuration` + `BeanDefinitionRegistryPostProcessor` | `@Configuration`（Solon `@Bean` / `@Inject`） |
| Web 层 | `@RestController` + `@RequestMapping` | `@Controller` + `@Mapping` |
| 参数注入 | `@RequestBody` / `@PathVariable` / `@RequestParam` | `@Body` / `@Param` |
| 校验 | `@Valid` + `spring-boot-starter-validation` | `@Validated` + `solon-security-validation` |
| 日志拦截 | `HandlerInterceptor.afterCompletion` | `AppFilter`（`Filter`） |
| 全局异常 | `@RestControllerAdvice` | 过滤器内 try/catch |
| profile | `application.yml` + `SPRING_PROFILES_ACTIVE` | `app.yml` + `--env=docker` |
| 打包产物 | `target/launcher.jar` | `target/launcher.jar` |

## 主要依赖

版本由父工程 `dependencyManagement` 统一管理（`springboot.version` / `sa-token.version` / `sqltoy.version`）：

- `cyrene-common`、`cyrene-service-system`
- `spring-boot-starter-web`、`spring-boot-starter-validation`
- `fastjson2-extension-spring6`
- `sagacity-sqltoy-spring-starter`（提供 `LightDao`、SQLToy 自动装配）
- `sa-token-spring-boot3-starter`、`sa-token-redisx`、`sa-token-fastjson2`
- `mysql-connector-j`（runtime）
- Lombok（provided）

## 扩展指南

1. **新增接口**：Controller 放 `controller/`，业务写进 `cyrene-service-system`；写操作记得加 `@LogPersistence`
2. **新增 Service**：因为 Service 实现类无 `@Service`，需在 `ServiceBeanDefinitionRegistryPostProcessor` 中补注册（构造参数按实际依赖顺序排）
3. **新增放行路径**：改 `myapp.excludes`（逗号分隔），启动日志会回显
4. **新增配置项**：加在 `myapp.*` → `AppConfig` 注入 → `AppSystemProp` 字段；Solon 侧同步 `BeanConfig` / `AppSystemProp` 使用
5. **改序列化行为**：调整 `WebMvcConfig#getFastJsonConfig`，注意与前端约定保持一致
6. **不要把业务逻辑写进拦截器**：拦截器只做横切（日志、续期、鉴权），业务判定回到 Service

## 相关文档

- 系统业务模块：[../cyrene-service-system/README.md](../cyrene-service-system/README.md)
- 公共模块：[../cyrene-common/README.md](../cyrene-common/README.md)
- 库表 E-R 与数据库文档：[../cyrene-service-system/src/main/resources/db/DATABASE.md](../cyrene-service-system/src/main/resources/db/DATABASE.md)
- 接口文档：[../doc-api/](../doc-api/)
- 仓库总览：[../readme.md](../readme.md)
