package com.xm3qzt.dto.agent;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AgentSummary {
    private Long agentId;
    private String agentName;
    private String agentType;
    private String deleteMode;
    private boolean deletable;
    private boolean inUserLibrary;
}
