-- Agent 预置数据兼容脚本。先执行 init.sql 或对应迁移；本脚本不会删除现有表或业务数据。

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
