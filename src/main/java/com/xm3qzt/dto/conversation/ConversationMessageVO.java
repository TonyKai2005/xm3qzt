package com.xm3qzt.dto.conversation;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class ConversationMessageVO {
    private Long messageId;
    private String role;
    private String content;
    private Long agentId;
    private LocalDateTime createTime;
}
