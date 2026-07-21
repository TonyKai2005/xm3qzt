package com.xm3qzt.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("agent_invocation_log")
public class AgentInvocationLog extends BaseEntity {
    public static final String RESULT_PENDING = "PENDING";
    public static final String RESULT_SUCCESS = "SUCCESS";
    public static final String RESULT_FAILURE = "FAILURE";

    private Long userId;
    private Long agentId;
    private Long conversationId;
    private LocalDateTime invokedAt;
    private String result;
    private String failureReason;
}
