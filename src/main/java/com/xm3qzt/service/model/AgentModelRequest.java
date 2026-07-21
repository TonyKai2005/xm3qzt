package com.xm3qzt.service.model;

import com.xm3qzt.entity.ConversationMessage;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class AgentModelRequest {
    private String systemPrompt;
    private String userMessage;
    private List<ConversationMessage> history;
}
