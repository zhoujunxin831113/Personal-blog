-- =============================================================
-- 个人博客系统 · 数据库设计
-- MySQL >= 8.0 · utf8mb4 · InnoDB
-- =============================================================

CREATE DATABASE IF NOT EXISTS blog
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE blog;

-- -------------------------------------------------------------
-- 用户表：注册 / 登录，发布自己的文章
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
  id            BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  username      VARCHAR(50)      NOT NULL                COMMENT '用户名，登录用',
  password_hash VARCHAR(255)     NOT NULL                COMMENT '密码哈希（bcrypt/argon2，禁止存明文）',
  email         VARCHAR(100)     NOT NULL                COMMENT '邮箱',
  nickname      VARCHAR(50)      NULL                    COMMENT '昵称，展示用',
  avatar        VARCHAR(500)     NULL                    COMMENT '头像URL',
  status        TINYINT UNSIGNED NOT NULL DEFAULT 1      COMMENT '状态：1正常 0禁用',
  created_at    DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  updated_at    DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_username (username),
  UNIQUE KEY uk_users_email (email)
) ENGINE = InnoDB COMMENT = '用户表';

-- -------------------------------------------------------------
-- 文章表：发布 / 编辑 / 删除 / 查看
-- content 存 Markdown 原文，渲染后 HTML 不入库（前端渲染）
-- category 直接存分类名称字符串；tags 为 JSON 数组
-- 首页列表：WHERE status='published' AND deleted_at IS NULL
--           ORDER BY created_at DESC LIMIT ? OFFSET ?
-- 删除为软删除（写 deleted_at）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS articles (
  id         BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '文章ID',
  author_id  BIGINT UNSIGNED  NOT NULL                COMMENT '作者ID，外键关联 users.id',
  title      VARCHAR(200)     NOT NULL                COMMENT '标题',
  content    MEDIUMTEXT       NOT NULL                COMMENT '内容，Markdown 格式',
  cover      VARCHAR(500)     NULL                    COMMENT '封面图URL',
  category   VARCHAR(50)      NULL                    COMMENT '分类名称',
  tags       JSON             NULL                    COMMENT '标签，JSON数组，如 ["MySQL", "随笔"]',
  status     ENUM('draft','published') NOT NULL DEFAULT 'draft' COMMENT 'draft草稿 / published已发布',
  views      INT UNSIGNED     NOT NULL DEFAULT 0      COMMENT '浏览次数',
  deleted_at DATETIME         NULL                    COMMENT '软删除时间，NULL为未删除',
  created_at DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_articles_author (author_id),
  KEY idx_articles_category (category) COMMENT '按分类筛选',
  KEY idx_articles_list (status, deleted_at, created_at) COMMENT '首页分页列表查询',
  FULLTEXT KEY ft_articles_search (title, content) WITH PARSER ngram COMMENT '标题+正文中文全文搜索',
  CONSTRAINT fk_articles_author FOREIGN KEY (author_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE = InnoDB COMMENT = '文章表';
