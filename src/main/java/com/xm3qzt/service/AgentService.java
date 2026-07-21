package com.xm3qzt.service;

import com.xm3qzt.dto.CreateAgentRequest;
import com.xm3qzt.dto.agent.AgentDeleteCheck;
import com.xm3qzt.dto.agent.AgentDeleteResult;
import com.xm3qzt.dto.agent.AgentLibraryResult;
import com.xm3qzt.dto.agent.AgentSummary;
import com.xm3qzt.entity.Agent;
import com.xm3qzt.security.AuthenticatedUser;
import com.xm3qzt.vo.AgentVO;

import java.util.List;

public interface AgentService {
    AgentVO create(AuthenticatedUser user, CreateAgentRequest request);

    List<AgentVO> listPersonal(AuthenticatedUser user);

    List<AgentVO> listPresets();

    int count(AuthenticatedUser user);

    List<AgentSummary> listVisible(AuthenticatedUser user, String keyword);

    List<AgentSummary> listCatalog(AuthenticatedUser user, String keyword);

    AgentLibraryResult addSystemAgent(AuthenticatedUser user, Long agentId);

    AgentDeleteCheck getDeleteCheck(AuthenticatedUser user, Long agentId);

    AgentDeleteResult deleteAgent(AuthenticatedUser user, Long agentId);

    Agent requireInvokableAgent(AuthenticatedUser user, Long agentId);
}
