package com.xm3qzt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("agents")
public class Agent {
    public static final int STATUS_DELETED = 0;
    public static final int STATUS_ACTIVE = 1;
    public static final String TYPE_SYSTEM_PRESET = "SYSTEM_PRESET";
    public static final String TYPE_USER_CREATED = "USER_CREATED";

    @TableId(value = "agent_id", type = IdType.AUTO)
    private Long id;
    private String agentName;
    private Long createdBy;
    private String agentType;
    private Integer status;
    private String prompt;
    private String baseModel;
    private String presetCategory;
    private Boolean available;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public boolean isSystemPreset() {
        return TYPE_SYSTEM_PRESET.equals(agentType);
    }

    public boolean isActive() {
        return Integer.valueOf(STATUS_ACTIVE).equals(status) && Boolean.TRUE.equals(available);
    }
}
