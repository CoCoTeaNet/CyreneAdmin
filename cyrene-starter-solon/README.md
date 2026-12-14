# cyrene-starter-solon

CyreneAdmin 的 **Solon 启动模块**：负责把 `cyrene-service-system` 的业务能力组装成可运行的 HTTP 服务。本模块提供启动类、Web 层 Controller、框架装配（Sa-Token / SQLToy / Redis / FastJSON）、统一异常与操作日志过滤器。业务逻辑一律不写在这里。

Solon `3.10.7`，JDK 17。

> 与 [`cyrene-starter-springboot`](../cyrene-starter-springboot/) 等价：两者引用**同一套** Service 实现，只替换 Web 框架与装配方式。对照见[与 Spring Boot 启动模块对照](#与-spring-boot-启动模块对照)。

## 职责边界

| 放入本模块 | 不放入本模块 |
| --- | --- |
| 启动类 `SolonStarter` | 实体、DTO、VO（见 `cyrene-service-system`） |
| Controller（`/system/**`） | 业务规则、SQL、事务（Service 层） |
| `@Configuration` 装配：数据源、Redis、Sa-Token、序列化 | 通用外壳 `ApiResult` / `ApiPage` / 枚举（见 `cyrene-common`） |
| 过滤器 / 参数校验拦截器 / `StpInterface` 实现 | 建表与种子 SQL（`cyrene-service-system/src/main/resources/db`） |
| `app.yml` / `app-*.yml`、`logback.xml`、`banner.txt` | 前端页面与构建 |

## 目录结构

```
cyrene-starter-solon/
├── pom.xml
└── src/main/
    ├── java/net/cocotea/cyreneadmin/
    │   ├── SolonStarter.java                # @SolonMain 启动类，启动后跑 auto-ddl
    │   ├── config/
    │   │   ├── BeanConfig.java              # AppSystemProp、Service 手动注册、校验器
    │   │   ├── DbConfig.java                # db1 数据源（Hikari）+ RedisClient
    │   │   ├── WebMvcConfig.java            # SaTokenInterceptor + SaTokenDao（Redis）
    │   │   └── AutoDdlBootstrap.java        # 启动期执行建表/种子脚本
    │   ├── controller/                      # 7 个 Controller，统一前缀 /system
    │   ├── filter/
    │   │   ├── AppFilter.java               # 404/异常兜底、在线续期、操作日志落库
    │   │   └── ParameterInterceptor.java    # @Validated 参数校验（挂到 Valid 注解切面）
    │   ├── handler/
    │   │   ├── StpInterfaceImpl.java        # Sa-Token 权限/角色来源
    │   │   └── SqlToyUnifyFieldsHandler.java# 审计字段自动填充
    │   └── (autoddl / util 类位于 cyrene-common；Service 实现位于 cyrene-service-system)
    └── resources/
        ├── app.yml                          # 默认（本地开发）
        ├── app-docker.yml                   # --env=docker：mysql / redis 服务名
        ├── app-test.yml                     # e2e 测试环境
        ├── logback.xml                      # 控制台 + 按天滚动文件
        └── banner.txt                       # 启动横幅（打印 Solon 版本）
```

## 构建与运行

```shell
# 本地开发（需自行准备 MySQL / Redis，先改 app.yml）
mvn -pl cyrene-starter-solon -am package -DskipTests
java -jar cyrene-starter-solon/target/launcher.jar

# 指定环境（读取 classpath:app-<env>.yml）
java -jar cyrene-starter-solon/target/launcher.jar --env=docker

# 测试环境：e2e 脚本用 -Dsolon.profiles.active=test，并显式覆盖 myapp.db1.* / myapp.rd1.*
java -jar cyrene-starter-solon/target/launcher.jar -Dsolon.profiles.active=test \
  --myapp.db1.username=root --myapp.db1.password=test123456
```

打包产物固定为 `target/launcher.jar`（`<finalName>` + `solon-maven-plugin` 的 `repackage`），与 Spring Boot 模块产物同名，便于共用 Dockerfile。启动参数（`--myapp.db1.jdbcUrl=...`）优先级高于 `app-*.yml`，e2e 脚本就是靠它覆盖库表与 Redis 地址的。

Docker 部署由仓库 `docker-compose.yml` 驱动，镜像构建时用 `STARTER` 选择本模块：

```shell
CYRENE_STARTER=solon docker compose up -d --build               # Linux / macOS
$env:CYRENE_STARTER = "solon"; docker compose up -d --build      # Windows PowerShell

docker build -f docker/backend/Dockerfile --build-arg STARTER=solon -t cocotea/cyrene-server:solon .
```

容器内由 `docker/backend/entrypoint.sh` 依据 `APP_STARTER=solon` 追加 `--env=docker`，因此读取 `app-docker.yml`（Spring Boot 侧则是 `SPRING_PROFILES_ACTIVE=docker`）。

## 配置说明

### 端口与上下文

| 配置 | 值 | 说明 |
| --- | --- | --- |
| `server.port` | `9000` | 后端端口 |
| `server.contextPath` | `/api` | 所有接口带 `/api` 前缀，与前端 `VITE_API_CONTEXT_PATH` 对齐 |

### `solon.*`（Solon 自身配置）

| 配置 | 说明 |
| --- | --- |
| `solon.app.name` | 应用名 `cyrene-admin-web` |
| `solon.staticfiles.mappings` | `/download/` 映射到本地文件目录，便于下载上传文件 |
| `solon.serialization.json` | JSON 序列化规则，见下表 |

| 序列化项 | 值 | 效果 |
| --- | --- | --- |
| `dateAsFormat` | `yyyy-MM-dd HH:mm:ss` | 日期格式（对 `Date` / `LocalDateTime` 有效） |
| `dateAsTimeZone` | `GMT+8` | 时区 |
| `longAsString` | `true` | `long` 转字符串，避免前端精度丢失 |
| `nullAsWriteable` | `false` | 不输出 `null` 字段 |
| `nullStringAsEmpty` / `nullBoolAsFalse` / `nullNumberAsZero` / `nullArrayAsEmpty` | `false` | 保留空值语义，不做隐式替换 |
| `enumAsName` | `false` | 不强制按枚举名序列化 |

### `myapp.*`（应用自身参数）

由 `BeanConfig#buildDefaultProp` 通过 `@Inject("${myapp.xxx}")` **逐个显式注入**到 `AppSystemProp`（非宽松绑定，新增字段必须同步加参数）：

| 配置 | 含义 | 是否注入 `AppSystemProp` |
| --- | --- | --- |
| `myapp.password` | 新建用户默认密码 | 是 |
| `myapp.password-salt` | 密码摘要（SM3）加盐 | 是 |
| `myapp.permission-cache` | 是否缓存用户权限 | 是 |
| `myapp.save-log` | 是否持久化操作/登录日志 | 是 |
| `myapp.excludes` | 免登录放行路径，逗号分隔 | 是 |
| `myapp.file.avatar` | 头像保存目录 | 是 |
| `myapp.file.support-filetype` | 上传允许的文件后缀（逗号分隔） | 是 |
| `myapp.db1.*` | MySQL：`schema` / `jdbcUrl` / `driverClassName` / `username` / `password` | 否：由 `DbConfig` 绑定为 `HikariDataSource` |
| `myapp.rd1.*` | Redis：`server` / `db` / `password` | 否：绑定为 `RedisClient` |
| `myapp.auto-ddl.enabled` | 启动时执行建表与种子脚本 | 否：`AutoDdlBootstrap` 直接读 `Solon.cfg()` |
| `myapp.auto-ddl.scripts` | 脚本列表，按序执行，支持 `classpath:` / `file:` | 否：同上 |

### `sqltoy.*`

| 配置 | 说明 |
| --- | --- |
| `sqltoy.sqlResourcesDir` | `classpath:sqltoy`，加载各模块 SQL XML |
| `sqltoy.unify-fields-handler` | 指向 `SqlToyUnifyFieldsHandler` |
| `sqltoy.debug` | 本地 `false`、测试环境 `true` |

### Profile

| 文件 | 场景 | 差异 |
| --- | --- | --- |
| `app.yml` | 本地开发 | `127.0.0.1:6379`、`./files/`、直连本机 MySQL |
| `app-docker.yml` | 容器 | `redis:6379`、`/data/files/`、`mysql:3306`、`useSSL=false&allowPublicKeyRetrieval=true` |
| `app-test.yml` | e2e 测试 | MySQL `13306`、Redis `16379`、关闭 auto-ddl（由容器初始化库表）；e2e 启动时还会显式覆盖 DB / Redis 参数 |

## 核心组件

| 组件 | 作用 |
| --- | --- |
| `SolonStarter` | `@SolonMain` + `@Import(scanPackages = "net.cocotea.cyreneadmin")`；启动后执行 `AutoDdlBootstrap.run`，打印权限缓存开关并记录 `GlobalConst.START_TIME` |
| `BeanConfig` | 装配 `AppSystemProp`；用 `context.wrapAndPut` 注册 Service 与工具类；自定义 `Validator`（`ParameterMessageInterpolator`）；把 `ParameterInterceptor` 挂到 `@Valid` 切面 |
| `DbConfig` | `db1` 数据源（`typed = true`，默认库，`@Db` 免名字注入）、`RedisClient` |
| `WebMvcConfig` | 注册 `SaTokenInterceptor`（`@Bean(index = -100)`）：放行 `myapp.excludes`、认证函数 `StpUtil::checkLogin`、前置函数写安全响应头；`SaTokenDao` 改为 Redis 实现 |
| `AppFilter` | 未命中路由输出 404；集中捕获异常转 `ApiResult`；登录态请求异步续期在线用户；带 `@LogPersistence` 的写接口落操作日志 |
| `ParameterInterceptor` | 遍历方法参数上的 `@Validated`，校验失败直接返回 `ApiResult.error` |
| `StpInterfaceImpl` | 提供权限码与角色 key，超管直接返回 `*` |
| `SqlToyUnifyFieldsHandler` | 新增/更新时自动填充 `createBy` / `createTime` / `updateBy` / `updateTime` / `deleteStatus` / `sort` |
| `AutoDdlBootstrap` | 读取 `myapp.auto-ddl.*`，用容器内 `DataSource` 执行 `ddl.sql` → `init-data.sql` → `init-menu-zh.sql` |

## 关键设计说明

### 1. 为什么手动注册 Service

`cyrene-service-system` 的 `*ServiceImpl` **不带** `@Service`（避免被 Spring 的组件扫描语义绑定），因此本模块在 `BeanConfig#init` 里按依赖顺序 `context.wrapAndPut` 显式装配：

```text
redisService        <- redisClient
securityUtils       <- appSystemProp
sysDictionaryService<- lightDao
sysLogService       <- appSystemProp, lightDao
sysDashboardService <- lightDao, redisService
sysRoleService      <- lightDao, redisService
sysMenuService      <- lightDao, redisService, sysRoleService
sysUserService      <- appSystemProp, redisService, securityUtils, lightDao, sysRoleService
```

`lightDao` 由 `sagacity-sqltoy-solon-plugin` 提供。新增 Service 时**必须**在这里补一行并注意依赖顺序，否则 `@Inject` 取不到 Bean。

### 2. 参数校验：`@Valid` + 自定义 Validator

为了让两个启动模块的 Controller 写法保持一致，本模块用 `@Validated` 标注 DTO 参数，并通过 `context.beanInterceptorAdd(Valid.class, new ParameterInterceptor())` 把 jakarta 校验挂到控制器类 `@Valid` 的切面上：

```text
@Valid 类注解 → ParameterInterceptor → 校验带 @Validated 的参数 → 失败直接返回 ApiResult.error
```

自定义 `Validator` 使用 `ParameterMessageInterpolator`，可直接在 `@NotBlank(message = "xxx")` 里写中文提示，不依赖 EL 实现。

> 注意：校验失败是「返回错误结果」而非抛异常，因此 `AppFilter` 走的是成功分支，不会写错误日志。需要错误日志落库的校验，请在 Service 层抛 `BusinessException`。

### 3. 鉴权链

```text
AppFilter（过滤器：404 兜底 / 异常转 ApiResult / 在线续期 / 操作日志）
  └─ SaTokenInterceptor（index=-100：写安全响应头、按 myapp.excludes 放行、StpUtil.checkLogin）
       └─ @SaCheckPermission / @SaCheckRole（方法级）
```

- `myapp.excludes` 默认放行 `/system/dashboard/index`、`/system/login`、`/system/captcha`、`/`，启动日志会逐条回显
- 权限码来源 `StpInterfaceImpl`：超管返回 `["*"]`；其余按 `myapp.permission-cache` 决定实时查库或读 Redis 缓存
- 角色 key：`role:super:admin` / `role:simple:admin`，查询类接口用 `SaMode.OR` 放行其一
- 安全响应头：`X-Frame-Options: SAMEORIGIN`、`X-Content-Type-Options: nosniff`
  （不发送 `X-XSS-Protection`：其对应的 XSS Auditor 已被主流浏览器移除，OWASP 建议移除或显式设为 `0`）

### 4. 操作日志：成功与失败各一条

| 场景 | 写入点 | 条件 |
| --- | --- | --- |
| 成功 | `AppFilter.doFilter` 尾部 | 请求未抛异常，方法带 `@LogPersistence(logType = OPERATION)` 且已登录 |
| 失败 | `AppFilter` 的 catch 分支 | `NotLoginException` / `NotPermissionException` / `BusinessException` / `StatusException` / 未知异常 |

`AppFilter` 用局部变量 `failed` 标记是否已写过失败日志，避免同一请求重复落库。日志异步落库（`ThreadUtil.execAsync`），且 `LoginUtils.loginId()` 必须在**请求线程**内先解析（Sa-Token 上下文基于 ThreadLocal，异步线程取不到）。

写接口（`add` / `update` / `delete` / `deleteBatch` / `grant*`）均已标注 `@LogPersistence`。新增写接口时别忘了加。

### 5. 统一响应与序列化

- 所有接口返回 `ApiResult<T>`，分页返回 `ApiPage<T>`（定义在 `cyrene-common`）
- 序列化由 `solon-serialization-fastjson2` 承担，行为由 `solon.serialization.json` 控制（见上文配置说明）

### 6. AutoDdl

`myapp.auto-ddl.enabled=true` 时，在 `Solon.start` 之后、业务就绪前执行 `ddl.sql` → `init-data.sql` → `init-menu-zh.sql`。脚本要求**幂等**，可重复执行；`app-test.yml` 中显式关闭，交由测试容器的 `docker-entrypoint-initdb.d` 初始化。

### 7. 登录流程（`SysLoginController`）

1. `GET /system/captcha?timestamp=` → 生成 `captchaId` + 4 位图片验证码 + SM2 密钥对，均写 Redis（300s）
2. 前端用 `publicKey` 对密码做 SM2 加密
3. `POST /system/login` → 用 Redis 中私钥解密密码 → `userService.login` → 删除密钥缓存 → 写登录日志 → 返回 token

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

## 与 Spring Boot 启动模块对照

| 维度 | cyrene-starter-solon | cyrene-starter-springboot |
| --- | --- | --- |
| 启动类 | `SolonStarter`（`@SolonMain` + `@Import(scanPackages)`） | `SpringStarter`（`@SpringBootApplication`） |
| 装配方式 | `@Configuration` + `context.wrapAndPut` | `@Configuration` + `BeanDefinitionRegistryPostProcessor` |
| Web 层 | `@Controller` + `@Mapping` | `@RestController` + `@RequestMapping` |
| 参数注入 | `@Body` / `@Param` | `@RequestBody` / `@PathVariable` / `@RequestParam` |
| 校验 | `@Valid` + `solon-security-validation` + `ParameterInterceptor` | `@Valid` + `spring-boot-starter-validation` |
| 日志拦截 | `AppFilter`（`Filter`）+ `@LogPersistence` | `HandlerInterceptor.afterCompletion` + `@LogPersistence` |
| 全局异常 | 过滤器内 try/catch | `@RestControllerAdvice` |
| profile | `app.yml` + `--env=docker`（或 `-Dsolon.profiles.active=test`） | `application.yml` + `SPRING_PROFILES_ACTIVE` |
| 打包产物 | `target/launcher.jar` | `target/launcher.jar` |

## 主要依赖

版本由父工程 `dependencyManagement` 统一管理（`solon.version` / `sa-token.version` / `sqltoy.version`）：

- `cyrene-common`、`cyrene-service-system`
- `solon-web`
- `solon-security-validation`
- `sagacity-sqltoy-solon-plugin`（提供 `LightDao`、`@Db` 注入）
- `sa-token-solon-plugin`、`sa-token-redisx`、`sa-token-fastjson2`
- `solon-serialization-fastjson2`
- `solon-config-banner`
- Lombok（provided）

## 扩展指南

1. **新增接口**：Controller 放 `controller/`，业务写进 `cyrene-service-system`；写操作记得加 `@LogPersistence`
2. **新增 Service**：Service 实现类无 `@Component`，需在 `BeanConfig#init` 补 `context.wrapAndPut`，注意构造参数依赖顺序
3. **新增放行路径**：改 `myapp.excludes`（逗号分隔），启动日志会回显
4. **新增配置项**：加在 `myapp.*` → `BeanConfig#buildDefaultProp` 注入 → `AppSystemProp` 字段；Spring Boot 侧同步 `AppConfig`
5. **改序列化行为**：调整 `solon.serialization.json`，注意与前端约定保持一致
6. **新增过滤器**：实现 `Filter` 并标 `@Component`；需要控制顺序时用 `index`（参见 `SaTokenInterceptor` 的 `@Bean(index = -100)`）
7. **不要把业务逻辑写进过滤器**：过滤器只做横切（日志、续期、异常兜底），业务判定回到 Service

## 相关文档

- 系统业务模块：[../cyrene-service-system/README.md](../cyrene-service-system/README.md)
- 公共模块：[../cyrene-common/README.md](../cyrene-common/README.md)
- 库表 E-R 与数据库文档：[../cyrene-service-system/src/main/resources/db/DATABASE.md](../cyrene-service-system/src/main/resources/db/DATABASE.md)
- 接口文档：[../doc-api/](../doc-api/)
- 端到端测试：[../e2e/README.md](../e2e/README.md)（默认跑本模块）
- 仓库总览：[../readme.md](../readme.md)
