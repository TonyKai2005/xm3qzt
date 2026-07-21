package com.xm3qzt.dto.conversation;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class ConversationSummary {
    private Long conversationId;
    private String title;
    private LocalDateTime updateTime;
}
