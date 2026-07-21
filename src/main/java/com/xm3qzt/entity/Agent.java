package com.xm3qzt.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Agent 实体。系统预置 Agent 的 createdBy 为空，个人 Agent 记录创建人。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("agent")
public class Agent extends BaseEntity {

    public static final String TYPE_SYSTEM_PRESET = "SYSTEM_PRESET";
    public static final String TYPE_USER_CREATED = "USER_CREATED";

    private String name;
    private String prompt;
    private String category;
    private Long presetAgentId;
    private Long createdBy;

    public boolean isSystemPreset() {
        return createdBy == null;
    }

    public boolean isOwnedBy(Long userId) {
        return userId != null && userId.equals(createdBy);
    }

    public boolean isActive() {
        return getDeleted() == null || Integer.valueOf(0).equals(getDeleted());
    }

    public String getAgentType() {
        return isSystemPreset() ? TYPE_SYSTEM_PRESET : TYPE_USER_CREATED;
    }
}
