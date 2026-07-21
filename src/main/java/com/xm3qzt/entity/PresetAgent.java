package com.xm3qzt.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 预设Agent实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("preset_agent")
public class PresetAgent extends BaseEntity {

    /** 预设名称，如"写邮件" */
    private String name;

    /** 功能描述 */
    private String description;

    /** 匹配关键词，逗号分隔 */
    private String keywords;

    /** 预设提示词模板 */
    private String promptTemplate;
}
