package com.xm3qzt.service;

import com.xm3qzt.dto.agent.AgentDeleteCheck;
import com.xm3qzt.dto.agent.AgentDeleteResult;
import com.xm3qzt.dto.agent.AgentLibraryResult;
import com.xm3qzt.dto.agent.AgentSummary;
import com.xm3qzt.security.AuthenticatedUser;

import java.util.List;

public interface AgentService {
    List<AgentSummary> listVisible(AuthenticatedUser user, String keyword);

    List<AgentSummary> listCatalog(AuthenticatedUser user, String keyword);

    AgentLibraryResult addSystemAgent(AuthenticatedUser user, Long agentId);

    AgentDeleteCheck getDeleteCheck(AuthenticatedUser user, Long agentId);

    AgentDeleteResult deleteAgent(AuthenticatedUser user, Long agentId);
}
