-- =============================================================================
-- 博客站点 blog_db 完整初始化脚本（与项目 application.yml：blog_db 一致）
-- 字符集：utf8mb4 / utf8mb4_unicode_ci
-- =============================================================================

CREATE DATABASE IF NOT EXISTS `blog_db`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE `blog_db`;

SET NAMES utf8mb4;

-- -----------------------------------------------------------------------------
-- 1. 用户信息表（与 Entity User / MyBatis 字段名下划线一致）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `user` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID（主键）',
  `name` VARCHAR(50) NOT NULL COMMENT '用户姓名（登录名）',
  `sex` VARCHAR(10) NULL DEFAULT '未知' COMMENT '性别：未知、男、女',
  `pwd` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '密码（注册接口为 MD5；管理员校验逻辑见代码）',
  `phone` VARCHAR(20) NULL DEFAULT NULL COMMENT '手机号（可选，唯一）',
  `email` VARCHAR(50) NULL DEFAULT NULL COMMENT '邮箱（可选，唯一）',
  `address` VARCHAR(255) DEFAULT '' COMMENT '用户地址',
  `hobby` VARCHAR(255) DEFAULT '' COMMENT '爱好（多个用逗号分隔）',
  `images` VARCHAR(512) DEFAULT '' COMMENT '头像路径，如 /images/xxx.png',
  `role` TINYINT NOT NULL DEFAULT 0 COMMENT '0 普通用户 1 管理员',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_name` (`name`),
  UNIQUE KEY `uk_user_phone` (`phone`),
  UNIQUE KEY `uk_user_email` (`email`),
  INDEX `idx_user_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户信息表';

-- -----------------------------------------------------------------------------
-- 2. 文章分类（前台导航「热门分类」、后台侧边栏）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `category` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `name` VARCHAR(64) NOT NULL COMMENT '分类名称，如：艺术评论',
  `slug` VARCHAR(64) DEFAULT NULL COMMENT '英文或拼音别名（可选）；未用时用 NULL 以避免唯一约束冲突',
  `description` VARCHAR(255) DEFAULT '' COMMENT '分类描述',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序，越大越靠前',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`),
  UNIQUE KEY `uk_category_slug` (`slug`),
  KEY `idx_category_sort` (`sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章分类';

-- -----------------------------------------------------------------------------
-- 3. 标签（与 article 多对多）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `tag` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '标签ID',
  `name` VARCHAR(32) NOT NULL COMMENT '标签名',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='标签';

-- -----------------------------------------------------------------------------
-- 4. 博文（我的博客、首页列表、草稿箱、置顶）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `article` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '文章ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '作者用户ID',
  `category_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '分类ID，可为空',
  `title` VARCHAR(200) NOT NULL COMMENT '标题',
  `summary` VARCHAR(500) DEFAULT '' COMMENT '摘要/列表预览',
  `content` MEDIUMTEXT NOT NULL COMMENT '正文 HTML 或 Markdown 渲染结果',
  `cover_image` VARCHAR(512) DEFAULT '' COMMENT '封面图路径',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '0 草稿 1 已发布 2 下架',
  `view_count` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '浏览次数',
  `is_top` TINYINT NOT NULL DEFAULT 0 COMMENT '0 普通 1 置顶',
  `publish_time` DATETIME DEFAULT NULL COMMENT '发布时间（草稿可为空）',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_article_user` (`user_id`),
  KEY `idx_article_category` (`category_id`),
  KEY `idx_article_status_publish` (`status`, `publish_time`),
  CONSTRAINT `fk_article_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_article_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`)
    ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='博客文章';

-- -----------------------------------------------------------------------------
-- 5. 文章–标签关联
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `article_tag` (
  `article_id` BIGINT UNSIGNED NOT NULL COMMENT '文章ID',
  `tag_id` BIGINT UNSIGNED NOT NULL COMMENT '标签ID',
  PRIMARY KEY (`article_id`, `tag_id`),
  KEY `idx_at_tag` (`tag_id`),
  CONSTRAINT `fk_at_article` FOREIGN KEY (`article_id`) REFERENCES `article` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_at_tag` FOREIGN KEY (`tag_id`) REFERENCES `tag` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章标签关联';

-- -----------------------------------------------------------------------------
-- 6. 评论（支持楼层回复）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comment` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '评论ID',
  `article_id` BIGINT UNSIGNED NOT NULL COMMENT '文章ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '评论用户ID',
  `parent_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '父评论ID，NULL 表示一级评论',
  `content` VARCHAR(2000) NOT NULL COMMENT '评论内容',
  `ip` VARCHAR(45) DEFAULT NULL COMMENT '可为空，防滥用或审计',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_comment_article` (`article_id`),
  KEY `idx_comment_user` (`user_id`),
  KEY `idx_comment_parent` (`parent_id`),
  CONSTRAINT `fk_comment_article` FOREIGN KEY (`article_id`) REFERENCES `article` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_comment_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_comment_parent` FOREIGN KEY (`parent_id`) REFERENCES `comment` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章评论';

-- -----------------------------------------------------------------------------
-- 7. 文章点赞（用户与文章唯一）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `article_like` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `article_id` BIGINT UNSIGNED NOT NULL COMMENT '文章ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_like_article_user` (`article_id`, `user_id`),
  KEY `idx_like_user` (`user_id`),
  CONSTRAINT `fk_like_article` FOREIGN KEY (`article_id`) REFERENCES `article` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_like_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章点赞';

-- -----------------------------------------------------------------------------
-- 8. 重置密码票据（前端 resetpass，后端发邮件/短信令牌后可校验）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `password_reset_ticket` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `token` CHAR(64) NOT NULL COMMENT '随机令牌',
  `expire_time` DATETIME NOT NULL COMMENT '过期时间',
  `used` TINYINT NOT NULL DEFAULT 0 COMMENT '1 表示已消费',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reset_token` (`token`),
  KEY `idx_reset_user` (`user_id`),
  CONSTRAINT `fk_reset_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='密码重置令牌';

-- -----------------------------------------------------------------------------
-- 9. 博客文章详情表 blog_text（用户编写 / 我的博客 / 前台列表可与 article 并行存在）
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `blog_text` (
  `blog_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '博客文章唯一ID',
  `blogger_name` VARCHAR(50) NOT NULL COMMENT '博主名称（与用户登录名对应）',
  `blog_title` VARCHAR(200) NOT NULL COMMENT '博客标题',
  `blog_tags` VARCHAR(300) NOT NULL COMMENT '文章属性/标签，多种用英文逗号分隔',
  `blog_content` TEXT NOT NULL COMMENT '博客文章内容（建议 1-100000 字，应用层校验）',
  `blog_images` VARCHAR(1000) NULL DEFAULT NULL COMMENT '文章图片URL，多个用英文逗号分隔',
  PRIMARY KEY (`blog_id`),
  KEY `idx_blog_text_blogger` (`blogger_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='博客文章详情表';

-- -----------------------------------------------------------------------------
-- 可选：初始化若干分类（与页面导航示例一致时可取消注释）
-- -----------------------------------------------------------------------------
-- INSERT INTO `category` (`name`, `slug`, `description`, `sort_order`) VALUES
-- ('艺术评论', 'art-critique', '艺术与设计相关随笔', 10),
-- ('技术随笔', 'tech', '开发与工程笔记', 9);
