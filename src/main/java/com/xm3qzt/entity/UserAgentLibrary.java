package com.xm3qzt.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_agent_library")
public class UserAgentLibrary {
    private Long userId;
    private Long agentId;
    private LocalDateTime createdAt;
}
