package com.xm3qzt.dto.agent;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class AgentDeleteCheck {
    private Long agentId;
    private String agentName;
    private String deleteMode;
    private boolean canDelete;
    private String reasonCode;
    private String reasonMessage;
    private List<ReferencedConversation> referencedConversations;
    private String confirmationMessage;
}
