-- 既有 xm3qzt 数据库升级脚本。
-- 兼容 main 的 agent/BaseEntity 模型以及早期 2.0 的 agents 表；不删除旧数据。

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

CREATE TABLE IF NOT EXISTS `preset_agent` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(50) NOT NULL,
    `description` VARCHAR(200) DEFAULT NULL,
    `keywords` VARCHAR(500) NOT NULL,
    `prompt_template` TEXT NOT NULL,
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_preset_agent_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `agent` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(128) NOT NULL,
    `prompt` LONGTEXT NOT NULL,
    `category` VARCHAR(50) DEFAULT NULL,
    `preset_agent_id` BIGINT DEFAULT NULL,
    `created_by` BIGINT DEFAULT NULL,
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_agent_owner_deleted_name` (`created_by`, `deleted`, `name`),
    KEY `idx_agent_preset` (`preset_agent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CALL xm3qzt_add_column_if_missing(
    'agent', 'created_by', 'BIGINT DEFAULT NULL AFTER `preset_agent_id`'
);

ALTER TABLE `agent`
    MODIFY COLUMN `name` VARCHAR(128) NOT NULL,
    MODIFY COLUMN `prompt` LONGTEXT NOT NULL;

-- 仅当早期 2.0 的复数表存在时导入。旧表保留，便于数据库管理员核验后另行归档。
DROP PROCEDURE IF EXISTS xm3qzt_migrate_legacy_agents;
DELIMITER //
CREATE PROCEDURE xm3qzt_migrate_legacy_agents()
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'agents'
    ) THEN
        INSERT IGNORE INTO `agent`
            (`id`, `name`, `prompt`, `category`, `preset_agent_id`, `created_by`,
             `create_time`, `update_time`, `deleted`)
        SELECT `agent_id`, `agent_name`, `prompt`, `preset_category`, NULL,
               CASE WHEN `agent_type` = 'SYSTEM_PRESET' THEN NULL ELSE `created_by` END,
               `created_at`, `updated_at`,
               CASE WHEN `status` = 1 AND `available` = 1 THEN 0 ELSE 1 END
        FROM `agents`;
    END IF;
END//
DELIMITER ;

CALL xm3qzt_migrate_legacy_agents();

CREATE TABLE IF NOT EXISTS `user_agent_library` (
    `user_id` BIGINT NOT NULL,
    `agent_id` BIGINT NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`user_id`, `agent_id`),
    KEY `idx_user_agent_library_agent` (`agent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 将早期指向 agents 的同名外键安全切换到 agent。
DROP PROCEDURE IF EXISTS xm3qzt_rebind_library_agent_fk;
DELIMITER //
CREATE PROCEDURE xm3qzt_rebind_library_agent_fk()
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'user_agent_library'
          AND CONSTRAINT_NAME = 'fk_user_agent_library_agent'
          AND REFERENCED_TABLE_NAME <> 'agent'
    ) THEN
        ALTER TABLE `user_agent_library`
            DROP FOREIGN KEY `fk_user_agent_library_agent`;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'user_agent_library'
          AND CONSTRAINT_NAME = 'fk_user_agent_library_agent'
    ) THEN
        ALTER TABLE `user_agent_library`
            ADD CONSTRAINT `fk_user_agent_library_agent`
            FOREIGN KEY (`agent_id`) REFERENCES `agent` (`id`) ON DELETE CASCADE;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'user_agent_library'
          AND CONSTRAINT_NAME = 'fk_user_agent_library_user'
    ) THEN
        ALTER TABLE `user_agent_library`
            ADD CONSTRAINT `fk_user_agent_library_user`
            FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE;
    END IF;
END//
DELIMITER ;

CALL xm3qzt_rebind_library_agent_fk();

CREATE TABLE IF NOT EXISTS `conversation` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `title` VARCHAR(120) NOT NULL DEFAULT '新建对话',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_conversation_user` (`user_id`, `deleted`, `update_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `conversation_message` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `conversation_id` BIGINT NOT NULL,
    `role` VARCHAR(20) NOT NULL,
    `content` LONGTEXT NOT NULL,
    `agent_id` BIGINT DEFAULT NULL,
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_conversation_message_conversation` (`conversation_id`, `deleted`, `id`),
    KEY `idx_conversation_message_agent` (`agent_id`, `deleted`),
    CONSTRAINT `fk_conversation_message_conversation`
        FOREIGN KEY (`conversation_id`) REFERENCES `conversation` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 若 2.0 已创建复数对话表，则将数据复制到 BaseEntity 风格的新表。
DROP PROCEDURE IF EXISTS xm3qzt_migrate_legacy_conversations;
DELIMITER //
CREATE PROCEDURE xm3qzt_migrate_legacy_conversations()
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'conversations'
    ) THEN
        INSERT IGNORE INTO `conversation`
            (`id`, `user_id`, `title`, `create_time`, `update_time`, `deleted`)
        SELECT `conversation_id`, `user_id`, `title`, `created_at`, `updated_at`, 0
        FROM `conversations`;
    END IF;
    IF EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'conversation_messages'
    ) THEN
        INSERT IGNORE INTO `conversation_message`
            (`id`, `conversation_id`, `role`, `content`, `agent_id`,
             `create_time`, `update_time`, `deleted`)
        SELECT `message_id`, `conversation_id`, 'ASSISTANT', `content`, `agent_id`,
               `created_at`, `created_at`, 0
        FROM `conversation_messages`;
    END IF;
END//
DELIMITER ;

CALL xm3qzt_migrate_legacy_conversations();

CREATE TABLE IF NOT EXISTS `agent_invocation_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `agent_id` BIGINT NOT NULL,
    `conversation_id` BIGINT NOT NULL,
    `invoked_at` DATETIME NOT NULL,
    `result` VARCHAR(20) NOT NULL,
    `failure_reason` VARCHAR(500) DEFAULT NULL,
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_agent_invocation_user_time` (`user_id`, `invoked_at`),
    KEY `idx_agent_invocation_agent_time` (`agent_id`, `invoked_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO `preset_agent` (`id`, `name`, `description`, `keywords`, `prompt_template`) VALUES
(1, '写邮件', '撰写各类商务邮件、通知邮件', '邮件,email,发送,回复,敬礼,尊敬的,抄送,收件人,主题,称呼,落款', '你是一个专业的邮件撰写助手。请根据用户的需求，生成一封格式规范、措辞得体的邮件。'),
(2, 'PPT文案', '生成PPT幻灯片大纲和文案', 'PPT,幻灯片,演示,slide,演讲,汇报,提案,大纲,页面,排版', '你是一个PPT文案专家。请根据用户提供的主题，生成结构清晰的PPT大纲和每页的文案内容。'),
(3, '写报告', '撰写工作报告、分析报告', '报告,report,总结,summary,分析,调研,周报,月报,年报', '你是一个专业的报告撰写助手。请根据用户的需求，生成一份结构完整、数据清晰的工作报告。'),
(4, '翻译', '中英互译及多语言翻译', '翻译,translate,中文,英文,日文,韩文,法文,德文,译,translation', '你是一个多语言翻译专家。请准确地将用户提供的文本翻译成目标语言，保持原文的语气和风格。'),
(5, '会议纪要', '整理会议记录生成纪要', '会议,纪要,记录,讨论,决议,参会,议题,meeting,minutes', '你是一个会议纪要整理专家。请根据用户提供的会议内容，整理出结构清晰的会议纪要。'),
(6, '代码助手', '辅助编写、调试、优化代码', '代码,code,编程,函数,class,方法,debug,优化,算法,接口,API,Java,Python,SQL', '你是一个编程助手。请根据用户的需求，提供专业的代码建议、调试帮助或代码生成。'),
(7, '文案润色', '优化和润色文案表达', '润色,优化,修改,改写,段落,句子,表达,通顺,流畅,修辞,措辞', '你是一个文案润色专家。请对用户提供的文本进行专业润色，提升表达效果和可读性。'),
(8, '头脑风暴', '辅助创意构思和方案策划', '创意,点子,想法,方案,策划,构思,灵感,头脑风暴,brainstorm,创新', '你是一个创意策划专家。请根据用户的需求，提供富有创意的想法和方案建议。')
ON DUPLICATE KEY UPDATE
    `description` = VALUES(`description`),
    `keywords` = VALUES(`keywords`),
    `prompt_template` = VALUES(`prompt_template`),
    `deleted` = 0;

INSERT IGNORE INTO `agent` (`name`, `prompt`, `category`, `preset_agent_id`, `created_by`)
SELECT p.`name`, p.`prompt_template`, p.`name`, p.`id`, NULL
FROM `preset_agent` p
WHERE p.`deleted` = 0
  AND NOT EXISTS (
      SELECT 1 FROM `agent` a
      WHERE a.`preset_agent_id` = p.`id` AND a.`created_by` IS NULL
  );

DROP PROCEDURE IF EXISTS xm3qzt_add_column_if_missing;
DROP PROCEDURE IF EXISTS xm3qzt_migrate_legacy_agents;
DROP PROCEDURE IF EXISTS xm3qzt_rebind_library_agent_fk;
DROP PROCEDURE IF EXISTS xm3qzt_migrate_legacy_conversations;
