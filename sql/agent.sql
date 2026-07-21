-- ----------------------------
-- Agent 表
-- ----------------------------
DROP TABLE IF EXISTS `agent`;
CREATE TABLE `agent` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `name`            VARCHAR(20)  NOT NULL                COMMENT 'Agent名称（最长20字符）',
    `prompt`          TEXT         NOT NULL                COMMENT '提示词内容',
    `category`        VARCHAR(50)  DEFAULT NULL            COMMENT '匹配的预设Agent类别',
    `preset_agent_id` BIGINT       DEFAULT NULL            COMMENT '关联预设Agent ID',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`         TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除(0-未删除,1-已删除)',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户Agent表';

-- ----------------------------
-- 预设Agent 表
-- ----------------------------
DROP TABLE IF EXISTS `preset_agent`;
CREATE TABLE `preset_agent` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `name`            VARCHAR(50)  NOT NULL                COMMENT '预设Agent名称',
    `description`     VARCHAR(200) DEFAULT NULL            COMMENT '功能描述',
    `keywords`        VARCHAR(500) NOT NULL               COMMENT '匹配关键词，逗号分隔',
    `prompt_template` TEXT         NOT NULL                COMMENT '预设提示词模板',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`         TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除(0-未删除,1-已删除)',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预设Agent表';

-- ----------------------------
-- 初始化预设Agent数据
-- ----------------------------
INSERT INTO `preset_agent` (`id`, `name`, `description`, `keywords`, `prompt_template`) VALUES
(1, '写邮件', '撰写各类商务邮件、通知邮件', '邮件,email,发送,回复,敬礼,尊敬的,抄送,收件人,主题,称呼,落款', '你是一个专业的邮件撰写助手。请根据用户的需求，生成一封格式规范、措辞得体的邮件。'),
(2, 'PPT文案', '生成PPT幻灯片大纲和文案', 'PPT,幻灯片,演示,slide,演讲,汇报,提案,大纲,页面,排版', '你是一个PPT文案专家。请根据用户提供的主题，生成结构清晰的PPT大纲和每页的文案内容。'),
(3, '写报告', '撰写工作报告、分析报告', '报告,report,总结,summary,分析,调研,周报,月报,年报', '你是一个专业的报告撰写助手。请根据用户的需求，生成一份结构完整、数据清晰的工作报告。'),
(4, '翻译', '中英互译及多语言翻译', '翻译,translate,中文,英文,日文,韩文,法文,德文,译,translation', '你是一个多语言翻译专家。请准确地将用户提供的文本翻译成目标语言，保持原文的语气和风格。'),
(5, '会议纪要', '整理会议记录生成纪要', '会议,纪要,记录,讨论,决议,参会,议题,meeting,minutes', '你是一个会议纪要整理专家。请根据用户提供的会议内容，整理出结构清晰的会议纪要。'),
(6, '代码助手', '辅助编写、调试、优化代码', '代码,code,编程,函数,class,方法,debug,优化,算法,接口,API,Java,Python,SQL', '你是一个编程助手。请根据用户的需求，提供专业的代码建议、调试帮助或代码生成。'),
(7, '文案润色', '优化和润色文案表达', '润色,优化,修改,改写,段落,句子,表达,通顺,流畅,修辞,措辞', '你是一个文案润色专家。请对用户提供的文本进行专业润色，提升表达效果和可读性。'),
(8, '头脑风暴', '辅助创意构思和方案策划', '创意,点子,想法,方案,策划,构思,灵感,头脑风暴,brainstorm,创新', '你是一个创意策划专家。请根据用户的需求，提供富有创意的想法和方案建议。');
