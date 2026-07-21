-- 企智通数据库初始化脚本（仅建表，不写入测试账号或业务数据）

CREATE DATABASE IF NOT EXISTS xm3qzt
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE xm3qzt;

CREATE TABLE IF NOT EXISTS `user` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username`    VARCHAR(50)  NOT NULL                COMMENT '用户名',
    `password`    VARCHAR(255) NOT NULL                COMMENT 'BCrypt密码摘要',
    `nickname`    VARCHAR(50)  DEFAULT NULL            COMMENT '昵称',
    `email`       VARCHAR(100) DEFAULT NULL            COMMENT '邮箱',
    `phone`       VARCHAR(20)  DEFAULT NULL            COMMENT '手机号',
    `role`        VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT 'USER或ADMIN',
    `status`      TINYINT      NOT NULL DEFAULT 1      COMMENT '0停用，1启用',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`     TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除标记',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`),
    UNIQUE KEY `uk_user_email` (`email`),
    UNIQUE KEY `uk_user_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户';

CREATE TABLE IF NOT EXISTS `agents` (
    `agent_id`        BIGINT       NOT NULL AUTO_INCREMENT,
    `agent_name`      VARCHAR(128) NOT NULL,
    `created_by`      BIGINT       NOT NULL,
    `agent_type`      VARCHAR(32)  NOT NULL DEFAULT 'USER_CREATED',
    `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '0已删除，1启用',
    `prompt`          LONGTEXT     NOT NULL,
    `base_model`      VARCHAR(100) NOT NULL DEFAULT '',
    `preset_category` VARCHAR(50)  NOT NULL DEFAULT 'general',
    `available`       TINYINT(1)   NOT NULL DEFAULT 1,
    `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`agent_id`),
    KEY `idx_agents_owner_status` (`created_by`, `status`),
    KEY `idx_agents_type_status_name` (`agent_type`, `status`, `agent_name`),
    CONSTRAINT `fk_agents_creator` FOREIGN KEY (`created_by`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Agent系统库';

CREATE TABLE IF NOT EXISTS `user_agent_library` (
    `user_id`    BIGINT   NOT NULL,
    `agent_id`   BIGINT   NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`user_id`, `agent_id`),
    KEY `idx_user_agent_library_agent` (`agent_id`),
    CONSTRAINT `fk_user_agent_library_user`
        FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_user_agent_library_agent`
        FOREIGN KEY (`agent_id`) REFERENCES `agents` (`agent_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户Agent列表';

CREATE TABLE IF NOT EXISTS `conversations` (
    `conversation_id` BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`         BIGINT       NOT NULL,
    `title`           VARCHAR(120) NOT NULL DEFAULT '新建对话',
    `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`conversation_id`),
    KEY `idx_conversations_user` (`user_id`),
    CONSTRAINT `fk_conversations_user`
        FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话';

CREATE TABLE IF NOT EXISTS `conversation_messages` (
    `message_id`      BIGINT      NOT NULL AUTO_INCREMENT,
    `conversation_id` BIGINT      NOT NULL,
    `agent_id`        BIGINT      DEFAULT NULL COMMENT '引用的Agent，业务层负责删除校验',
    `content`         LONGTEXT    NOT NULL,
    `created_at`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`message_id`),
    KEY `idx_conversation_messages_conversation` (`conversation_id`),
    KEY `idx_conversation_messages_agent` (`agent_id`),
    CONSTRAINT `fk_conversation_messages_conversation`
        FOREIGN KEY (`conversation_id`) REFERENCES `conversations` (`conversation_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话消息';
