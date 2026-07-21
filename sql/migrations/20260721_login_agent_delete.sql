-- 既有 xm3qzt 数据库升级脚本。脚本不创建用户、不写入密码或 Token。

DROP PROCEDURE IF EXISTS xm3qzt_add_column_if_missing;
DELIMITER //
CREATE PROCEDURE xm3qzt_add_column_if_missing(
    IN table_name_value VARCHAR(64),
    IN column_name_value VARCHAR(64),
    IN column_definition_value TEXT
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
         WHERE TABLE_SCHEMA = DATABASE()
           AND TABLE_NAME = table_name_value
           AND COLUMN_NAME = column_name_value
    ) THEN
        SET @column_sql = CONCAT(
            'ALTER TABLE `', table_name_value, '` ADD COLUMN `',
            column_name_value, '` ', column_definition_value
        );
        PREPARE column_statement FROM @column_sql;
        EXECUTE column_statement;
        DEALLOCATE PREPARE column_statement;
    END IF;
END//
DELIMITER ;

CALL xm3qzt_add_column_if_missing(
    'user', 'role', 'VARCHAR(20) NOT NULL DEFAULT ''USER'' AFTER `phone`'
);

CREATE TABLE IF NOT EXISTS `agents` (
    `agent_id` BIGINT NOT NULL AUTO_INCREMENT,
    `agent_name` VARCHAR(128) NOT NULL,
    `created_by` BIGINT NOT NULL,
    `agent_type` VARCHAR(32) NOT NULL DEFAULT 'USER_CREATED',
    `status` TINYINT NOT NULL DEFAULT 1,
    `prompt` LONGTEXT NOT NULL,
    `base_model` VARCHAR(100) NOT NULL DEFAULT '',
    `preset_category` VARCHAR(50) NOT NULL DEFAULT 'general',
    `available` TINYINT(1) NOT NULL DEFAULT 1,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`agent_id`),
    KEY `idx_agents_owner_status` (`created_by`, `status`),
    KEY `idx_agents_type_status_name` (`agent_type`, `status`, `agent_name`),
    CONSTRAINT `fk_agents_creator` FOREIGN KEY (`created_by`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `user_agent_library` (
    `user_id` BIGINT NOT NULL,
    `agent_id` BIGINT NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`user_id`, `agent_id`),
    KEY `idx_user_agent_library_agent` (`agent_id`),
    CONSTRAINT `fk_user_agent_library_user`
        FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_user_agent_library_agent`
        FOREIGN KEY (`agent_id`) REFERENCES `agents` (`agent_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `conversations` (
    `conversation_id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `title` VARCHAR(120) NOT NULL DEFAULT '新建对话',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`conversation_id`),
    KEY `idx_conversations_user` (`user_id`),
    CONSTRAINT `fk_conversations_user`
        FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `conversation_messages` (
    `message_id` BIGINT NOT NULL AUTO_INCREMENT,
    `conversation_id` BIGINT NOT NULL,
    `agent_id` BIGINT DEFAULT NULL,
    `content` LONGTEXT NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`message_id`),
    KEY `idx_conversation_messages_conversation` (`conversation_id`),
    KEY `idx_conversation_messages_agent` (`agent_id`),
    CONSTRAINT `fk_conversation_messages_conversation`
        FOREIGN KEY (`conversation_id`) REFERENCES `conversations` (`conversation_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP PROCEDURE IF EXISTS xm3qzt_add_column_if_missing;
