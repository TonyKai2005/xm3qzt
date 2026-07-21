package com.xm3qzt.dto.conversation;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class AgentInvokeResponse {
    private Long conversationId;
    private Long messageId;
    private Long agentId;
    private String agentName;
    private String content;
    private LocalDateTime invokedAt;
}
