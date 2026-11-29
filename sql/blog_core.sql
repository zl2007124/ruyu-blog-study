-- ============================================================
-- Ruyu-Blog 学习骨架 · 核心建表脚本
-- 数据库名：blog（字符集 utf8mb4）
-- 只包含学习课程需要的核心表，完整版见原项目 sql/ 目录
-- ============================================================

CREATE DATABASE IF NOT EXISTS `blog` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `blog`;

-- ------------------------------------------------------------
-- 用户表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户id',
    `nickname`      VARCHAR(64)  DEFAULT NULL COMMENT '昵称',
    `username`      VARCHAR(64)  NOT NULL COMMENT '用户名',
    `password`      VARCHAR(128) NOT NULL COMMENT '密码(BCrypt)',
    `gender`        INT          DEFAULT 0 COMMENT '性别 0未定义 1男 2女',
    `avatar`        VARCHAR(255) DEFAULT NULL COMMENT '头像',
    `intro`         VARCHAR(255) DEFAULT NULL COMMENT '简介',
    `email`         VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
    `register_type` INT          DEFAULT 0 COMMENT '注册方式 0账号 1Gitee 2GitHub',
    `login_ip`      VARCHAR(64)  DEFAULT NULL COMMENT '登录IP',
    `is_disable`    INT          DEFAULT 0 COMMENT '是否禁用 0否 1是',
    `login_time`    DATETIME     DEFAULT NULL COMMENT '最近登录时间',
    `create_time`   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`    INT          DEFAULT 0 COMMENT '逻辑删除 0否 1是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ------------------------------------------------------------
-- 角色表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '角色id',
    `role_name`   VARCHAR(64) NOT NULL COMMENT '角色名称',
    `role_key`    VARCHAR(64) NOT NULL COMMENT '角色标识',
    `status`      INT         DEFAULT 0 COMMENT '状态 0正常 1停用',
    `order_num`   BIGINT      DEFAULT 0 COMMENT '顺序',
    `remark`      VARCHAR(255) DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME    DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`  INT         DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- ------------------------------------------------------------
-- 用户-角色关联表（多对多）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role` (
    `id`      BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户id',
    `role_id` BIGINT NOT NULL COMMENT '角色id',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- ------------------------------------------------------------
-- 菜单表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `sys_menu`;
CREATE TABLE `sys_menu` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `title`       VARCHAR(64)  NOT NULL COMMENT '菜单标题',
    `icon`        VARCHAR(64)  DEFAULT NULL COMMENT '图标',
    `path`        VARCHAR(128) DEFAULT NULL COMMENT '路由地址',
    `component`   VARCHAR(128) DEFAULT NULL COMMENT '组件名',
    `parent_id`   BIGINT       DEFAULT 0 COMMENT '父级菜单id',
    `order_num`   INT          DEFAULT 0 COMMENT '排序',
    `is_disable`  INT          DEFAULT 0 COMMENT '是否禁用 0否 1是',
    `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`  INT          DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单表';

-- ------------------------------------------------------------
-- 权限表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `sys_permission`;
CREATE TABLE `sys_permission` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT,
    `permission_desc` VARCHAR(128) NOT NULL COMMENT '权限描述',
    `permission_key`  VARCHAR(128) NOT NULL COMMENT '权限标识',
    `menu_id`         BIGINT       DEFAULT NULL COMMENT '关联菜单id',
    `create_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`      INT          DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

-- ------------------------------------------------------------
-- 角色-权限关联表（多对多）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `sys_role_permission`;
CREATE TABLE `sys_role_permission` (
    `id`            BIGINT NOT NULL AUTO_INCREMENT,
    `role_id`       BIGINT NOT NULL COMMENT '角色id',
    `permission_id` BIGINT NOT NULL COMMENT '权限id',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

-- ------------------------------------------------------------
-- 文章表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `t_article`;
CREATE TABLE `t_article` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`         BIGINT       NOT NULL COMMENT '作者id',
    `category_id`     BIGINT       DEFAULT NULL COMMENT '分类id',
    `article_cover`   VARCHAR(255) DEFAULT NULL COMMENT '封面',
    `article_title`   VARCHAR(255) NOT NULL COMMENT '标题',
    `article_content` LONGTEXT     COMMENT '内容',
    `article_type`    INT          DEFAULT 1 COMMENT '类型 1原创 2转载 3翻译',
    `is_top`          INT          DEFAULT 0 COMMENT '是否置顶 0否 1是',
    `status`          INT          DEFAULT 1 COMMENT '状态 1公开 2私密 3草稿',
    `visit_count`     BIGINT       DEFAULT 0 COMMENT '访问量',
    `create_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`      INT          DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章表';

-- ------------------------------------------------------------
-- 分类表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `t_category`;
CREATE TABLE `t_category` (
    `id`            BIGINT      NOT NULL AUTO_INCREMENT,
    `category_name` VARCHAR(64) NOT NULL COMMENT '分类名',
    `create_time`   DATETIME    DEFAULT CURRENT_TIMESTAMP,
    `update_time`   DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`    INT         DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分类表';

-- ------------------------------------------------------------
-- 标签表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `t_tag`;
CREATE TABLE `t_tag` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT,
    `tag_name`    VARCHAR(64) NOT NULL COMMENT '标签名',
    `create_time` DATETIME    DEFAULT CURRENT_TIMESTAMP,
    `is_deleted`  INT         DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签表';

-- ------------------------------------------------------------
-- 评论表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `t_comment`;
CREATE TABLE `t_comment` (
    `id`              BIGINT   NOT NULL AUTO_INCREMENT,
    `article_id`      BIGINT   NOT NULL COMMENT '文章id',
    `user_id`         BIGINT   NOT NULL COMMENT '评论人id',
    `parent_id`       BIGINT   DEFAULT 0 COMMENT '父评论id(0为顶级)',
    `reply_user_id`   BIGINT   DEFAULT NULL COMMENT '被回复用户id',
    `comment_content` TEXT     NOT NULL COMMENT '评论内容',
    `create_time`     DATETIME DEFAULT CURRENT_TIMESTAMP,
    `is_deleted`      INT      DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- ============================================================
-- 初始化数据
-- ============================================================

-- 角色
INSERT INTO `sys_role` (`id`, `role_name`, `role_key`, `status`, `order_num`, `remark`) VALUES
(1, '管理员', 'admin', 0, 1, '超级管理员'),
(2, '普通用户', 'user', 0, 2, '普通用户');

-- 菜单（后台菜单示例）
INSERT INTO `sys_menu` (`id`, `title`, `icon`, `path`, `component`, `parent_id`, `order_num`) VALUES
(1, '文章管理', NULL, '/article', 'article/index', 0, 1),
(2, '系统管理', NULL, '/system', NULL, 0, 2);

-- 权限
INSERT INTO `sys_permission` (`id`, `permission_desc`, `permission_key`, `menu_id`) VALUES
(1, '新增文章', 'system:article:add', 1),
(2, '修改文章', 'system:article:edit', 1),
(3, '删除文章', 'system:article:delete', 1);

-- 管理员角色拥有全部权限
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`) VALUES
(1, 1), (1, 2), (1, 3);

-- 管理员账号（用户名 admin，密码 123456）
-- 注意：password 必须是 BCrypt 加密后的值，下面这个占位符需要你替换。
-- 生成方式：在你的代码里执行下面这行，把结果贴到 password 字段：
--   System.out.println(new BCryptPasswordEncoder().encode("123456"));
INSERT INTO `sys_user` (`id`, `nickname`, `username`, `password`, `email`) VALUES
(1, '管理员', 'admin', '[REPLACE_WITH_BCRYPT_HASH]', 'admin@example.com');

-- 绑定 admin 用户 -> 管理员角色
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1, 1);
