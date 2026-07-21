package com.xm3qzt.dto.agent;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReferencedConversation {
    private Long conversationId;
    private String title;
}
