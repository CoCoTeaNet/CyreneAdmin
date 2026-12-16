-- 如果数据库不存在则创建
CREATE DATABASE IF NOT EXISTS cyrene_admin CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 使用数据库
USE cyrene_admin;

-- cyrene_admin.sys_dictionary definition

CREATE TABLE IF NOT EXISTS `sys_dictionary` (
  `id` bigint(20) NOT NULL COMMENT '字典id',
  `parent_id` bigint(20) DEFAULT '0' COMMENT '父级id',
  `dictionary_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典名称',
  `dictionary_value` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '字典值;分类行为查找键,子项为枚举码',
  `name_en` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '英文名称',
  `tag_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '标签颜色;success/warning/danger/info/primary',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `sort` int(11) NOT NULL DEFAULT '0' COMMENT '排序号',
  `enable_status` tinyint(4) DEFAULT '1' COMMENT '启用状态;0关闭 1启用',
  `create_by` bigint(20) NOT NULL COMMENT '创建人',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `revision` int(11) DEFAULT NULL COMMENT '乐观锁',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC COMMENT='系统字典表';

-- 存量库幂等加列（MySQL 8 不支持 ADD COLUMN IF NOT EXISTS，用 information_schema 判定 + 预处理语句）
SET @dict_value_exists := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_dictionary' AND COLUMN_NAME = 'dictionary_value');
SET @dict_value_sql := IF(@dict_value_exists = 0, 'ALTER TABLE `sys_dictionary` ADD COLUMN `dictionary_value` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT ''字典值;分类行为查找键,子项为枚举码'' AFTER `dictionary_name`', 'SELECT 1');
PREPARE dict_value_stmt FROM @dict_value_sql;
EXECUTE dict_value_stmt;
DEALLOCATE PREPARE dict_value_stmt;

SET @dict_name_en_exists := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_dictionary' AND COLUMN_NAME = 'name_en');
SET @dict_name_en_sql := IF(@dict_name_en_exists = 0, 'ALTER TABLE `sys_dictionary` ADD COLUMN `name_en` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT ''英文名称'' AFTER `dictionary_value`', 'SELECT 1');
PREPARE dict_name_en_stmt FROM @dict_name_en_sql;
EXECUTE dict_name_en_stmt;
DEALLOCATE PREPARE dict_name_en_stmt;

SET @dict_tag_type_exists := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_dictionary' AND COLUMN_NAME = 'tag_type');
SET @dict_tag_type_sql := IF(@dict_tag_type_exists = 0, 'ALTER TABLE `sys_dictionary` ADD COLUMN `tag_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT ''标签颜色;success/warning/danger/info/primary'' AFTER `name_en`', 'SELECT 1');
PREPARE dict_tag_type_stmt FROM @dict_tag_type_sql;
EXECUTE dict_tag_type_stmt;
DEALLOCATE PREPARE dict_tag_type_stmt;

-- 存量库幂等修正字典父级/排序默认值（parent_id=0 表示顶层节点）
SET @dict_parent_default := (SELECT IFNULL(COLUMN_DEFAULT, 'NULL') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_dictionary' AND COLUMN_NAME = 'parent_id');
SET @dict_parent_default_sql := IF(@dict_parent_default = '0', 'SELECT 1', 'ALTER TABLE `sys_dictionary` MODIFY COLUMN `parent_id` bigint(20) DEFAULT ''0'' COMMENT ''父级id''');
PREPARE dict_parent_default_stmt FROM @dict_parent_default_sql;
EXECUTE dict_parent_default_stmt;
DEALLOCATE PREPARE dict_parent_default_stmt;

SET @dict_sort_default := (SELECT IFNULL(COLUMN_DEFAULT, 'NULL') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_dictionary' AND COLUMN_NAME = 'sort');
SET @dict_sort_default_sql := IF(@dict_sort_default = '0', 'SELECT 1', 'ALTER TABLE `sys_dictionary` MODIFY COLUMN `sort` int(11) NOT NULL DEFAULT ''0'' COMMENT ''排序号''');
PREPARE dict_sort_default_stmt FROM @dict_sort_default_sql;
EXECUTE dict_sort_default_stmt;
DEALLOCATE PREPARE dict_sort_default_stmt;

UPDATE `sys_dictionary` SET `parent_id` = 0 WHERE `parent_id` IS NULL;


-- cyrene_admin.sys_log definition

CREATE TABLE IF NOT EXISTS `sys_log` (
  `id` bigint(20) NOT NULL COMMENT '日志编号',
  `ip_address` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '请求ip地址',
  `operator` bigint(20) DEFAULT NULL COMMENT '操作人员',
  `request_way` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '请求方式',
  `log_status` tinyint(4) DEFAULT NULL COMMENT '日志状态;0异常 1成功',
  `log_type` tinyint(4) DEFAULT NULL COMMENT '日志类型：1登录 2操作 3登出',
  `api_path` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '接口请求路径',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `sys_log_request_way_index` (`request_way`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC COMMENT='系统操作日志表';


-- cyrene_admin.sys_menu definition

CREATE TABLE IF NOT EXISTS `sys_menu` (
  `id` bigint(20) NOT NULL COMMENT '菜单id',
  `menu_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '菜单名称',
  `permission_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '权限编号',
  `router_path` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '路由地址',
  `parent_id` bigint(20) DEFAULT NULL COMMENT '父级id',
  `menu_type` tinyint(4) DEFAULT NULL COMMENT '按钮类型;0目录 1菜单 2按钮',
  `is_menu` tinyint(4) DEFAULT NULL COMMENT '是否菜单',
  `menu_status` tinyint(4) DEFAULT '0' COMMENT '菜单状态：0显示 1隐藏',
  `component_path` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '组件路径',
  `is_external_link` tinyint(4) DEFAULT '0' COMMENT '是否外链',
  `icon_path` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单图标',
  `sort` int(11) DEFAULT NULL COMMENT '显示顺序',
  `create_by` bigint(20) NOT NULL COMMENT '创建人',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `revision` int(11) DEFAULT NULL COMMENT '乐观锁',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC COMMENT='系统菜单表';


-- cyrene_admin.sys_role definition

CREATE TABLE IF NOT EXISTS `sys_role` (
  `id` bigint(20) NOT NULL COMMENT '角色id',
  `role_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色名称',
  `role_key` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色标识',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `sort` int(11) DEFAULT NULL COMMENT '显示排序',
  `create_by` bigint(20) NOT NULL COMMENT '创建人',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `revision` int(11) DEFAULT NULL COMMENT '乐观锁',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC COMMENT='系统角色表';


-- cyrene_admin.sys_role_menu definition

CREATE TABLE IF NOT EXISTS `sys_role_menu` (
  `id` bigint(20) NOT NULL COMMENT '角色菜单关联id',
  `role_id` bigint(20) NOT NULL COMMENT '角色id',
  `menu_id` bigint(20) NOT NULL COMMENT '菜单id',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC COMMENT='角色菜单关联表';


-- cyrene_admin.sys_user definition

CREATE TABLE IF NOT EXISTS `sys_user` (
  `id` bigint(20) NOT NULL COMMENT '用户id',
  `username` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '登录账号',
  `nickname` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户昵称',
  `password` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密码',
  `sex` tinyint(4) NOT NULL COMMENT '用户性别;0未知 1男 2女',
  `email` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户邮箱',
  `mobile_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '手机号',
  `account_status` tinyint(4) NOT NULL COMMENT '账号状态;0停用 1正常 2冻结 3封禁',
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '头像地址',
  `last_login_ip` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '最后登录ip',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `create_by` bigint(20) NOT NULL COMMENT '创建人',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否删除',
  `revision` int(11) DEFAULT NULL COMMENT '乐观锁',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC COMMENT='系统用户表';


-- cyrene_admin.sys_user_role definition

CREATE TABLE IF NOT EXISTS `sys_user_role` (
  `id` bigint(20) NOT NULL COMMENT '用户角色关联id',
  `user_id` bigint(20) NOT NULL COMMENT '用户id',
  `role_id` bigint(20) NOT NULL COMMENT '角色id',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci ROW_FORMAT=DYNAMIC COMMENT='用户角色关联表';

-- 关联表冗余数据清理与唯一约束、反查索引（幂等：已存在则跳过）
DELETE a FROM sys_role_menu a INNER JOIN sys_role_menu b ON a.role_id = b.role_id AND a.menu_id = b.menu_id AND a.id < b.id;
DELETE a FROM sys_user_role a INNER JOIN sys_user_role b ON a.user_id = b.user_id AND a.role_id = b.role_id AND a.id < b.id;

SET @cyrene_ddl = (SELECT IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'sys_role_menu' AND index_name = 'uk_role_menu') = 0, 'ALTER TABLE sys_role_menu ADD UNIQUE KEY uk_role_menu (role_id, menu_id)', 'SELECT 1'));
PREPARE cyrene_stmt FROM @cyrene_ddl;
EXECUTE cyrene_stmt;
DEALLOCATE PREPARE cyrene_stmt;

SET @cyrene_ddl = (SELECT IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'sys_role_menu' AND index_name = 'idx_role_menu_menu_id') = 0, 'ALTER TABLE sys_role_menu ADD KEY idx_role_menu_menu_id (menu_id)', 'SELECT 1'));
PREPARE cyrene_stmt FROM @cyrene_ddl;
EXECUTE cyrene_stmt;
DEALLOCATE PREPARE cyrene_stmt;

SET @cyrene_ddl = (SELECT IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'sys_user_role' AND index_name = 'uk_user_role') = 0, 'ALTER TABLE sys_user_role ADD UNIQUE KEY uk_user_role (user_id, role_id)', 'SELECT 1'));
PREPARE cyrene_stmt FROM @cyrene_ddl;
EXECUTE cyrene_stmt;
DEALLOCATE PREPARE cyrene_stmt;

SET @cyrene_ddl = (SELECT IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'sys_user_role' AND index_name = 'idx_user_role_role_id') = 0, 'ALTER TABLE sys_user_role ADD KEY idx_user_role_role_id (role_id)', 'SELECT 1'));
PREPARE cyrene_stmt FROM @cyrene_ddl;
EXECUTE cyrene_stmt;
DEALLOCATE PREPARE cyrene_stmt;

-- 日志按操作人筛选走 a.operator in (:operatorIds)，补索引避免全表扫描（幂等：已存在则跳过）
SET @cyrene_ddl = (SELECT IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'sys_log' AND index_name = 'idx_sys_log_operator') = 0, 'ALTER TABLE sys_log ADD KEY idx_sys_log_operator (operator)', 'SELECT 1'));
PREPARE cyrene_stmt FROM @cyrene_ddl;
EXECUTE cyrene_stmt;
DEALLOCATE PREPARE cyrene_stmt;
