# cyrene_admin 数据库文档

> 源文件：[`ddl.sql`](./ddl.sql)  
> 模块自述：[../../../../README.md](../../../../README.md) · 仓库总览：[../../../../../readme.md](../../../../../readme.md)  
> 字符集：`utf8mb4` / `utf8mb4_unicode_ci`  
> 说明：DDL **未声明物理外键**；下图与文中关系均为业务逻辑关联（应用层维护）。

## 脚本清单

| 文件 | 用途 |
| --- | --- |
| `ddl.sql` | 建库建表、幂等加列与关联表唯一索引 |
| `init-data.sql` | 角色 / 用户 / 用户角色等基础数据 |
| `init-data-test.sql` | 测试环境补充数据 |
| `init-menu-zh.sql` | 中文菜单与角色菜单授权 |
| `init-menu-en.sql` | 英文菜单与角色菜单授权 |

## E-R 图

```mermaid
erDiagram
    sys_user ||--o{ sys_user_role : "user_id"
    sys_role ||--o{ sys_user_role : "role_id"
    sys_role ||--o{ sys_role_menu : "role_id"
    sys_menu ||--o{ sys_role_menu : "menu_id"
    sys_menu ||--o{ sys_menu : "parent_id"
    sys_dictionary ||--o{ sys_dictionary : "parent_id"
    sys_user ||--o{ sys_log : "operator"

    sys_user {
        bigint id PK "用户id"
        varchar username UK "登录账号"
        varchar nickname "用户昵称"
        varchar password "密码"
        tinyint sex "性别"
        varchar email "邮箱"
        varchar mobile_phone "手机号"
        tinyint account_status "账号状态"
        varchar avatar "头像"
        varchar last_login_ip "最后登录IP"
        datetime last_login_time "最后登录时间"
        bigint create_by "创建人"
        datetime create_time "创建时间"
        bigint update_by "更新人"
        datetime update_time "更新时间"
        tinyint is_deleted "逻辑删除"
        int revision "乐观锁"
    }

    sys_role {
        bigint id PK "角色id"
        varchar role_name "角色名称"
        varchar role_key "角色标识"
        varchar remark "备注"
        int sort "排序"
        bigint create_by "创建人"
        datetime create_time "创建时间"
        bigint update_by "更新人"
        datetime update_time "更新时间"
        tinyint is_deleted "逻辑删除"
        int revision "乐观锁"
    }

    sys_menu {
        bigint id PK "菜单id"
        varchar menu_name "菜单名称"
        varchar permission_code "权限编号"
        varchar router_path "路由地址"
        bigint parent_id "父级id"
        tinyint menu_type "类型"
        tinyint is_menu "是否菜单"
        tinyint menu_status "显示状态"
        varchar component_path "组件路径"
        tinyint is_external_link "是否外链"
        varchar icon_path "图标"
        int sort "排序"
        bigint create_by "创建人"
        datetime create_time "创建时间"
        bigint update_by "更新人"
        datetime update_time "更新时间"
        tinyint is_deleted "逻辑删除"
        int revision "乐观锁"
    }

    sys_user_role {
        bigint id PK "关联id"
        bigint user_id UK "用户id"
        bigint role_id UK "角色id"
    }

    sys_role_menu {
        bigint id PK "关联id"
        bigint role_id UK "角色id"
        bigint menu_id UK "菜单id"
    }

    sys_dictionary {
        bigint id PK "字典id"
        bigint parent_id "父级id"
        varchar dictionary_name "字典名称"
        varchar dictionary_value "字典值"
        varchar name_en "英文名称"
        varchar tag_type "标签颜色"
        varchar remark "备注"
        int sort "排序"
        tinyint enable_status "启用状态"
        bigint create_by "创建人"
        datetime create_time "创建时间"
        bigint update_by "更新人"
        datetime update_time "更新时间"
        tinyint is_deleted "逻辑删除"
        int revision "乐观锁"
    }

    sys_log {
        bigint id PK "日志编号"
        varchar ip_address "请求IP"
        bigint operator "操作人"
        varchar request_way "请求方式"
        tinyint log_status "日志状态"
        tinyint log_type "日志类型"
        varchar api_path "接口路径"
        datetime create_time "创建时间"
    }
```

## 关系说明

| 关系 | 基数 | 关联字段 | 说明 |
| --- | --- | --- | --- |
| 用户 ↔ 角色 | N:N | `sys_user_role(user_id, role_id)` | 唯一约束 `uk_user_role`；反查索引 `idx_user_role_role_id` |
| 角色 ↔ 菜单 | N:N | `sys_role_menu(role_id, menu_id)` | 唯一约束 `uk_role_menu`；反查索引 `idx_role_menu_menu_id` |
| 菜单树 | 1:N | `sys_menu.parent_id → sys_menu.id` | 目录 / 菜单 / 按钮层级 |
| 字典树 | 1:N | `sys_dictionary.parent_id → sys_dictionary.id` | 分类行与枚举子项 |
| 用户 → 日志 | 1:N | `sys_log.operator → sys_user.id` | 操作人；可为空（未登录异常等） |
| 审计字段 | 逻辑 | `create_by` / `update_by` | 指向用户，无物理 FK |

## 表总览

| 表名 | 说明 | 主键 | 关键索引 |
| --- | --- | --- | --- |
| `sys_user` | 系统用户 | `id` | `uk_username(username)` |
| `sys_role` | 系统角色 | `id` | — |
| `sys_menu` | 菜单与权限点 | `id` | — |
| `sys_user_role` | 用户-角色关联 | `id` | `uk_user_role(user_id, role_id)`，`idx_user_role_role_id(role_id)` |
| `sys_role_menu` | 角色-菜单关联 | `id` | `uk_role_menu(role_id, menu_id)`，`idx_role_menu_menu_id(menu_id)` |
| `sys_dictionary` | 系统字典 | `id` | — |
| `sys_log` | 操作 / 登录日志 | `id` | `sys_log_request_way_index(request_way)` |

---

## 表结构明细

### 1. `sys_user` — 系统用户表

| 列名 | 类型 | 空 | 默认 | 说明 |
| --- | --- | --- | --- | --- |
| `id` | bigint(20) | NO | — | 用户 id（PK） |
| `username` | varchar(30) | NO | — | 登录账号（UK） |
| `nickname` | varchar(30) | NO | — | 用户昵称 |
| `password` | varchar(64) | NO | — | 密码（加盐哈希） |
| `sex` | tinyint(4) | NO | — | 性别：`0` 未知 / `1` 男 / `2` 女 |
| `email` | varchar(128) | YES | NULL | 邮箱 |
| `mobile_phone` | varchar(20) | YES | NULL | 手机号 |
| `account_status` | tinyint(4) | NO | — | 账号状态：`0` 停用 / `1` 正常 / `2` 冻结 / `3` 封禁 |
| `avatar` | varchar(255) | YES | NULL | 头像地址 |
| `last_login_ip` | varchar(64) | YES | NULL | 最后登录 IP |
| `last_login_time` | datetime | YES | NULL | 最后登录时间 |
| `create_by` | bigint(20) | NO | — | 创建人 |
| `create_time` | datetime | NO | — | 创建时间 |
| `update_by` | bigint(20) | YES | NULL | 更新人 |
| `update_time` | datetime | YES | NULL | 更新时间 |
| `is_deleted` | tinyint(4) | NO | `0` | 逻辑删除 |
| `revision` | int(11) | YES | NULL | 乐观锁 |

### 2. `sys_role` — 系统角色表

| 列名 | 类型 | 空 | 默认 | 说明 |
| --- | --- | --- | --- | --- |
| `id` | bigint(20) | NO | — | 角色 id（PK） |
| `role_name` | varchar(30) | NO | — | 角色名称 |
| `role_key` | varchar(255) | NO | — | 角色标识（如 `role:super:admin`） |
| `remark` | varchar(255) | YES | NULL | 备注 |
| `sort` | int(11) | YES | NULL | 显示排序 |
| `create_by` | bigint(20) | NO | — | 创建人 |
| `create_time` | datetime | NO | — | 创建时间 |
| `update_by` | bigint(20) | YES | NULL | 更新人 |
| `update_time` | datetime | YES | NULL | 更新时间 |
| `is_deleted` | tinyint(4) | NO | `0` | 逻辑删除 |
| `revision` | int(11) | YES | NULL | 乐观锁 |

### 3. `sys_menu` — 系统菜单表

| 列名 | 类型 | 空 | 默认 | 说明 |
| --- | --- | --- | --- | --- |
| `id` | bigint(20) | NO | — | 菜单 id（PK） |
| `menu_name` | varchar(30) | NO | — | 菜单名称 |
| `permission_code` | varchar(64) | YES | NULL | 权限编号 |
| `router_path` | varchar(255) | YES | NULL | 路由地址 |
| `parent_id` | bigint(20) | YES | NULL | 父级 id（自关联） |
| `menu_type` | tinyint(4) | YES | NULL | `0` 目录 / `1` 菜单 / `2` 按钮 |
| `is_menu` | tinyint(4) | YES | NULL | 是否菜单 |
| `menu_status` | tinyint(4) | YES | `0` | `0` 显示 / `1` 隐藏 |
| `component_path` | varchar(64) | YES | NULL | 组件路径 |
| `is_external_link` | tinyint(4) | YES | `0` | 是否外链 |
| `icon_path` | varchar(255) | YES | NULL | 菜单图标 |
| `sort` | int(11) | YES | NULL | 显示顺序 |
| `create_by` | bigint(20) | NO | — | 创建人 |
| `create_time` | datetime | NO | — | 创建时间 |
| `update_by` | bigint(20) | YES | NULL | 更新人 |
| `update_time` | datetime | YES | NULL | 更新时间 |
| `is_deleted` | tinyint(4) | NO | `0` | 逻辑删除 |
| `revision` | int(11) | YES | NULL | 乐观锁 |

### 4. `sys_user_role` — 用户角色关联表

| 列名 | 类型 | 空 | 默认 | 说明 |
| --- | --- | --- | --- | --- |
| `id` | bigint(20) | NO | — | 关联 id（PK） |
| `user_id` | bigint(20) | NO | — | 用户 id → `sys_user.id` |
| `role_id` | bigint(20) | NO | — | 角色 id → `sys_role.id` |

### 5. `sys_role_menu` — 角色菜单关联表

| 列名 | 类型 | 空 | 默认 | 说明 |
| --- | --- | --- | --- | --- |
| `id` | bigint(20) | NO | — | 关联 id（PK） |
| `role_id` | bigint(20) | NO | — | 角色 id → `sys_role.id` |
| `menu_id` | bigint(20) | NO | — | 菜单 id → `sys_menu.id` |

### 6. `sys_dictionary` — 系统字典表

| 列名 | 类型 | 空 | 默认 | 说明 |
| --- | --- | --- | --- | --- |
| `id` | bigint(20) | NO | — | 字典 id（PK） |
| `parent_id` | bigint(20) | YES | NULL | 父级 id（自关联；分类 / 子项） |
| `dictionary_name` | varchar(30) | NO | — | 字典名称 |
| `dictionary_value` | varchar(64) | YES | NULL | 分类行为查找键，子项为枚举码 |
| `name_en` | varchar(64) | YES | NULL | 英文名称 |
| `tag_type` | varchar(20) | YES | NULL | 标签颜色：`success` / `warning` / `danger` / `info` / `primary` |
| `remark` | varchar(255) | YES | NULL | 备注 |
| `sort` | int(11) | NO | — | 排序号 |
| `enable_status` | tinyint(4) | YES | `1` | `0` 关闭 / `1` 启用 |
| `create_by` | bigint(20) | NO | — | 创建人 |
| `create_time` | datetime | NO | — | 创建时间 |
| `update_by` | bigint(20) | YES | NULL | 更新人 |
| `update_time` | datetime | YES | NULL | 更新时间 |
| `is_deleted` | tinyint(4) | NO | `0` | 逻辑删除 |
| `revision` | int(11) | YES | NULL | 乐观锁 |

### 7. `sys_log` — 系统操作日志表

| 列名 | 类型 | 空 | 默认 | 说明 |
| --- | --- | --- | --- | --- |
| `id` | bigint(20) | NO | — | 日志编号（PK） |
| `ip_address` | varchar(128) | NO | — | 请求 IP |
| `operator` | bigint(20) | YES | NULL | 操作人 → `sys_user.id` |
| `request_way` | varchar(10) | NO | — | 请求方式（GET/POST 等） |
| `log_status` | tinyint(4) | YES | NULL | `0` 异常 / `1` 成功 |
| `log_type` | tinyint(4) | YES | NULL | `1` 登录 / `2` 操作 |
| `api_path` | varchar(255) | YES | NULL | 接口路径 |
| `create_time` | datetime | NO | — | 创建时间 |

> 本表无 `is_deleted` / 审计更新字段，为追加型日志。

---

## 公共约定

1. **主键**：业务表普遍使用雪花式 `bigint` 主键（应用侧生成）。
2. **逻辑删除**：业务主表用 `is_deleted`（`0` 未删 / `1` 已删）；关联表与日志表物理删除。
3. **乐观锁**：主表可选 `revision`。
4. **审计字段**：`create_by` / `create_time` / `update_by` / `update_time` 由 SqlToy 统一字段处理器维护。
5. **索引策略**：关联表在 `ddl.sql` 末尾幂等补齐唯一键与反查索引，避免重复授权行。

## 领域模型简图（RBAC）

```text
sys_user ──< sys_user_role >── sys_role ──< sys_role_menu >── sys_menu
                                      │
                                      └── role_key 控制超管旁路等

sys_dictionary（树）独立支撑前端下拉 / 标签
sys_log.operator ──> sys_user（审计追溯）
```
