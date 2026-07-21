package com.xm3qzt.dto.agent;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AgentDeleteResult {
    private Long agentId;
    private String agentName;
    private String deleteMode;
    private boolean deleted;
    private boolean alreadyDeleted;
}
