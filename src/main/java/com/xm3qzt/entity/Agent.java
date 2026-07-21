package com.xm3qzt.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户Agent实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("agent")
public class Agent extends BaseEntity {

    /** Agent名称，最长20字符 */
    private String name;

    /** 提示词内容 */
    private String prompt;

    /** 匹配到的预设Agent类别名 */
    private String category;

    /** 关联的预设Agent ID */
    private Long presetAgentId;
}
