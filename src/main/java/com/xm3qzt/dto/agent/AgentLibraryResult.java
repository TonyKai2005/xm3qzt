package com.xm3qzt.dto.agent;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AgentLibraryResult {
    private Long agentId;
    private String agentName;
    private boolean added;
    private boolean alreadyAdded;
}
