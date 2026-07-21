-- 企智通数据库初始化脚本（仅建表与系统预置 Agent，不写入用户、密码或 Token）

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

CREATE TABLE IF NOT EXISTS `preset_agent` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT,
    `name`            VARCHAR(50)  NOT NULL,
    `description`     VARCHAR(200) DEFAULT NULL,
    `keywords`        VARCHAR(500) NOT NULL,
    `prompt_template` TEXT         NOT NULL,
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`         TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_preset_agent_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='预设Agent模板';

CREATE TABLE IF NOT EXISTS `agent` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT,
    `name`            VARCHAR(128) NOT NULL,
    `prompt`          LONGTEXT     NOT NULL,
    `category`        VARCHAR(50)  DEFAULT NULL,
    `preset_agent_id` BIGINT       DEFAULT NULL,
    `created_by`      BIGINT       DEFAULT NULL COMMENT '系统预置Agent为空，个人Agent为创建用户ID',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`         TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_agent_owner_deleted_name` (`created_by`, `deleted`, `name`),
    KEY `idx_agent_preset` (`preset_agent_id`),
    CONSTRAINT `fk_agent_creator` FOREIGN KEY (`created_by`) REFERENCES `user` (`id`),
    CONSTRAINT `fk_agent_preset` FOREIGN KEY (`preset_agent_id`) REFERENCES `preset_agent` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Agent';

CREATE TABLE IF NOT EXISTS `user_agent_library` (
    `user_id`    BIGINT   NOT NULL,
    `agent_id`   BIGINT   NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`user_id`, `agent_id`),
    KEY `idx_user_agent_library_agent` (`agent_id`),
    CONSTRAINT `fk_user_agent_library_user`
        FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_user_agent_library_agent`
        FOREIGN KEY (`agent_id`) REFERENCES `agent` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户Agent列表';

CREATE TABLE IF NOT EXISTS `conversation` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`     BIGINT       NOT NULL,
    `title`       VARCHAR(120) NOT NULL DEFAULT '新建对话',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_conversation_user` (`user_id`, `deleted`, `update_time`),
    CONSTRAINT `fk_conversation_user`
        FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话';

CREATE TABLE IF NOT EXISTS `conversation_message` (
    `id`              BIGINT      NOT NULL AUTO_INCREMENT,
    `conversation_id` BIGINT      NOT NULL,
    `role`            VARCHAR(20) NOT NULL,
    `content`         LONGTEXT    NOT NULL,
    `agent_id`        BIGINT      DEFAULT NULL COMMENT '实际调用的Agent',
    `create_time`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`         TINYINT     NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_conversation_message_conversation` (`conversation_id`, `deleted`, `id`),
    KEY `idx_conversation_message_agent` (`agent_id`, `deleted`),
    CONSTRAINT `fk_conversation_message_conversation`
        FOREIGN KEY (`conversation_id`) REFERENCES `conversation` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话消息';

CREATE TABLE IF NOT EXISTS `agent_invocation_log` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`         BIGINT       NOT NULL,
    `agent_id`        BIGINT       NOT NULL,
    `conversation_id` BIGINT       NOT NULL,
    `invoked_at`      DATETIME     NOT NULL,
    `result`          VARCHAR(20)  NOT NULL,
    `failure_reason`  VARCHAR(500) DEFAULT NULL,
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted`         TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_agent_invocation_user_time` (`user_id`, `invoked_at`),
    KEY `idx_agent_invocation_agent_time` (`agent_id`, `invoked_at`),
    CONSTRAINT `fk_agent_invocation_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
    CONSTRAINT `fk_agent_invocation_agent` FOREIGN KEY (`agent_id`) REFERENCES `agent` (`id`),
    CONSTRAINT `fk_agent_invocation_conversation`
        FOREIGN KEY (`conversation_id`) REFERENCES `conversation` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Agent调用日志';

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
