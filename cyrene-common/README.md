# cyrene-common

CyreneAdmin 的公共基础模块，被 `cyrene-service-system`、`cyrene-starter-springboot`、`cyrene-starter-solon` 共同依赖。  
本模块**不绑定**具体 Web 框架，只提供跨启动器复用的模型、常量、枚举、服务契约与工具能力。

## 职责边界

| 放入本模块 | 不放入本模块 |
| --- | --- |
| 统一 API 返回 / 分页模型 | 具体业务实体（PO/DTO/VO） |
| 业务异常与日志注解 | Controller / 拦截器 |
| CRUD 服务接口契约 | 具体业务 Service 实现 |
| Redis 封装、AutoDdl 脚本执行器 | 启动类、框架配置 Bean |
| 全局常量、通用枚举、工具类 | 前端资源、SQL XML |

## 目录结构

```
cyrene-common/
├── pom.xml
└── src/main/java/net/cocotea/cyreneadmin/
    ├── annotation/          # 注解
    │   └── LogPersistence   # Controller 方法操作日志持久化标记
    ├── autoddl/             # 启动期幂等建表 / 种子脚本执行
    │   └── AutoDdlExecutor
    ├── constant/            # 常量
    │   ├── CommonConst
    │   ├── GlobalConst      # 角色键、系统启动时间等
    │   ├── NotifyConst
    │   └── RedisKeyConst    # Redis 键模板
    ├── enums/               # 枚举
    │   ├── ApiResultEnum    # 接口状态码
    │   ├── IsEnum
    │   ├── LogStatusEnum
    │   ├── LogTypeEnum
    │   └── MenuTypeEnum
    ├── model/               # 公共模型
    │   ├── ApiResult        # 统一响应
    │   ├── ApiPage / ApiPageDTO
    │   ├── BusinessException
    │   └── NotLogException
    ├── service/             # 服务契约
    │   ├── BaseService      # 增删改查分页
    │   ├── DetailService    # 在 BaseService 上扩展详情
    │   ├── RedisService
    │   └── impl/RedisServiceImpl
    └── util/                # 工具
        ├── FileUploadUtils
        ├── LoopUtils
        └── ParamUtils
```

## 核心能力说明

### 1. 统一响应与分页

- `ApiResult<T>`：接口统一外壳（`code` / `data` / `message` / `time`）
- `ApiResultEnum`：约定业务状态码（如成功 `200`、未登录 `4001`、无权限 `4002`）
- `ApiPage` / `ApiPageDTO`：分页查询入参与出参，对接 SQLToy `Page`

业务 Controller 应优先通过 `ApiResult` 工厂方法返回，避免各端自定义响应结构。

### 2. 服务契约

```text
BaseService<T, S, A, U>
  ├── add(A)
  ├── update(U)
  ├── delete / deleteBatch
  └── listByPage(S)

DetailService<..., D> extends BaseService
  └── 增加详情查询能力
```

业务模块（如系统用户、角色、字典）实现这些接口，保证 Spring Boot / Solon 两套启动器行为一致。

### 3. Redis 封装

`RedisService` / `RedisServiceImpl` 基于 RedisX，提供：

- 按秒 / 分钟 / 小时 / 永久写入
- 按 key 读写删除
- `SCAN` 风格按 pattern 统计、批量删除（避免 `KEYS` 阻塞）

键名约定见 `RedisKeyConst`（验证码、SM2 密钥、在线用户、权限缓存、通知集合等）。

### 4. AutoDdl

`AutoDdlExecutor` 在应用启动时按配置顺序执行 `classpath:` / `file:` 脚本：

- 脚本需幂等（`CREATE TABLE IF NOT EXISTS`、`INSERT IGNORE` 等）
- 自动跳过 `CREATE DATABASE` / `USE`
- 连接上会执行 `SET NAMES utf8mb4`，降低中文种子双重编码风险

具体脚本列表由各 starter 的配置（如 `myapp.auto-ddl.scripts`）决定。

### 5. 日志注解

在 Controller 方法上标注 `@LogPersistence`，由启动器侧拦截器读取并落库：

| 属性 | 含义 | 默认 |
| --- | --- | --- |
| `logType` | `LogTypeEnum`：`LOGIN` / `OPERATION` | `OPERATION` |
| `desc` | 描述 | 空 |

### 6. 异常约定

| 类型 | 用途 |
| --- | --- |
| `BusinessException` | 可预期业务失败，通常映射为业务错误码响应 |
| `NotLogException` | 需要抛出但不希望记入操作日志的场景 |

## 主要依赖

版本由父工程 `cyrene-admin` 的 `dependencyManagement` 统一管理：

- SQLToy、HikariCP、mysql-connector-j
- Hibernate Validator、Fastjson2、Hutool
- RedisX、Logback、Lombok、BouncyCastle、Oshi

## 使用方式

本模块作为内部 jar 依赖引入即可，例如：

```xml
<dependency>
    <groupId>net.cocotea</groupId>
    <artifactId>cyrene-common</artifactId>
</dependency>
```

单独编译：

```shell
mvn -pl cyrene-common -am compile
```

## 扩展建议

1. **新常量 / 枚举**：优先放本模块，避免在 starter 中散落魔法值  
2. **新公共工具**：确认与框架无关后再放入 `util`  
3. **业务模型**：放在 `cyrene-service-system`（或后续业务模块），不要回灌到 common  
4. **框架特有代码**（如 Spring `@Configuration`、Solon `@Bean`）：放对应 starter

## 相关文档

- 仓库总览：[../readme.md](../readme.md)
