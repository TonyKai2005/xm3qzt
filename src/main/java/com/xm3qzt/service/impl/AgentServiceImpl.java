package com.xm3qzt.service.impl;

import com.xm3qzt.common.BusinessException;
import com.xm3qzt.dto.agent.AgentDeleteCheck;
import com.xm3qzt.dto.agent.AgentDeleteMode;
import com.xm3qzt.dto.agent.AgentDeleteResult;
import com.xm3qzt.dto.agent.AgentLibraryResult;
import com.xm3qzt.dto.agent.AgentSummary;
import com.xm3qzt.dto.agent.ReferencedConversation;
import com.xm3qzt.entity.Agent;
import com.xm3qzt.repository.AgentMapper;
import com.xm3qzt.repository.ConversationMessageMapper;
import com.xm3qzt.repository.UserAgentLibraryMapper;
import com.xm3qzt.security.AuthenticatedUser;
import com.xm3qzt.service.AgentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
public class AgentServiceImpl implements AgentService {

    private final AgentMapper agentMapper;
    private final UserAgentLibraryMapper libraryMapper;
    private final ConversationMessageMapper conversationMessageMapper;

    public AgentServiceImpl(
            AgentMapper agentMapper,
            UserAgentLibraryMapper libraryMapper,
            ConversationMessageMapper conversationMessageMapper) {
        this.agentMapper = agentMapper;
        this.libraryMapper = libraryMapper;
        this.conversationMessageMapper = conversationMessageMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AgentSummary> listVisible(AuthenticatedUser user, String keyword) {
        requireUser(user);
        List<Agent> agents = user.isAdmin()
                ? agentMapper.selectAllActive(normalize(keyword))
                : agentMapper.selectVisibleForUser(user.getUserId(), normalize(keyword));
        return toSummaries(user, agents, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AgentSummary> listCatalog(AuthenticatedUser user, String keyword) {
        requireUser(user);
        return toSummaries(user, agentMapper.selectSystemCatalog(normalize(keyword)), false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentLibraryResult addSystemAgent(AuthenticatedUser user, Long agentId) {
        requireUser(user);
        validateAgentId(agentId);
        Agent agent = agentMapper.selectByIdForUpdate(agentId);
        if (agent == null || !agent.isActive()) {
            throw new BusinessException(404, "Agent不存在");
        }
        if (!agent.isSystemPreset()) {
            throw new BusinessException(400, "仅系统预置Agent可加入用户库");
        }
        int inserted = libraryMapper.addLink(user.getUserId(), agentId);
        boolean alreadyAdded = inserted == 0;
        log.info("Agent library add operatorId={}, agentId={}, result={}",
                user.getUserId(), agentId, alreadyAdded ? "ALREADY_ADDED" : "ADDED");
        return new AgentLibraryResult(agentId, agent.getAgentName(), !alreadyAdded, alreadyAdded);
    }

    @Override
    @Transactional(readOnly = true)
    public AgentDeleteCheck getDeleteCheck(AuthenticatedUser user, Long agentId) {
        requireUser(user);
        validateAgentId(agentId);
        Agent agent = agentMapper.selectById(agentId);
        if (agent == null) {
            throw new BusinessException(404, "Agent不存在");
        }
        AgentDeleteMode mode = resolveDeleteMode(user, agent);
        boolean alreadyRemoved = mode == AgentDeleteMode.REMOVE_FROM_USER_LIBRARY
                && !isLinked(user.getUserId(), agentId);
        List<ReferencedConversation> references = alreadyRemoved
                ? Collections.<ReferencedConversation>emptyList()
                : findReferences(user, agentId, mode);
        boolean canDelete = references.isEmpty();
        return new AgentDeleteCheck(
                agentId,
                agent.getAgentName(),
                mode.name(),
                canDelete,
                canDelete ? null : "AGENT_IN_USE",
                canDelete ? null : referenceReason(references),
                references,
                "确定要删除 " + agent.getAgentName() + " 吗？");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentDeleteResult deleteAgent(AuthenticatedUser user, Long agentId) {
        requireUser(user);
        validateAgentId(agentId);
        Agent agent = agentMapper.selectByIdForUpdate(agentId);
        if (agent == null) {
            throw new BusinessException(404, "Agent不存在");
        }
        AgentDeleteMode mode = resolveDeleteMode(user, agent);

        if (mode == AgentDeleteMode.REMOVE_FROM_USER_LIBRARY
                && !isLinked(user.getUserId(), agentId)) {
            audit(user, agent, mode, "ALREADY_REMOVED");
            return new AgentDeleteResult(agentId, agent.getAgentName(), mode.name(), true, true);
        }
        if (mode != AgentDeleteMode.REMOVE_FROM_USER_LIBRARY && !agent.isActive()) {
            audit(user, agent, mode, "ALREADY_DELETED");
            return new AgentDeleteResult(agentId, agent.getAgentName(), mode.name(), true, true);
        }

        List<ReferencedConversation> references = findReferences(user, agentId, mode);
        if (!references.isEmpty()) {
            audit(user, agent, mode, "REJECTED_AGENT_IN_USE");
            throw new BusinessException(409, referenceReason(references));
        }

        if (mode == AgentDeleteMode.REMOVE_FROM_USER_LIBRARY) {
            libraryMapper.removeForUser(user.getUserId(), agentId);
        } else {
            libraryMapper.removeForAllUsers(agentId);
            int updated = agentMapper.markDeleted(agentId);
            if (updated == 0) {
                audit(user, agent, mode, "ALREADY_DELETED");
                return new AgentDeleteResult(agentId, agent.getAgentName(), mode.name(), true, true);
            }
        }
        audit(user, agent, mode, "SUCCESS");
        return new AgentDeleteResult(agentId, agent.getAgentName(), mode.name(), true, false);
    }

    private AgentDeleteMode resolveDeleteMode(AuthenticatedUser user, Agent agent) {
        if (user.isAdmin()) {
            return AgentDeleteMode.ADMIN_GLOBAL_DELETE;
        }
        if (agent.isSystemPreset()) {
            return AgentDeleteMode.REMOVE_FROM_USER_LIBRARY;
        }
        if (user.getUserId().equals(agent.getCreatedBy())) {
            return AgentDeleteMode.DELETE_USER_AGENT;
        }
        throw new BusinessException(403, "无权删除其他用户创建的Agent");
    }

    private List<ReferencedConversation> findReferences(
            AuthenticatedUser user,
            Long agentId,
            AgentDeleteMode mode) {
        List<ReferencedConversation> references = mode == AgentDeleteMode.REMOVE_FROM_USER_LIBRARY
                ? conversationMessageMapper.selectReferencesForUser(agentId, user.getUserId())
                : conversationMessageMapper.selectReferences(agentId);
        return references == null ? Collections.<ReferencedConversation>emptyList() : references;
    }

    private String referenceReason(List<ReferencedConversation> references) {
        String title = references.get(0).getTitle();
        return "该Agent在【" + title + "】对话中被引用";
    }

    private List<AgentSummary> toSummaries(
            AuthenticatedUser user,
            List<Agent> agents,
            boolean visibleList) {
        List<AgentSummary> summaries = new ArrayList<>();
        if (agents == null) {
            return summaries;
        }
        for (Agent agent : agents) {
            boolean linked = agent.isSystemPreset() && isLinked(user.getUserId(), agent.getId());
            boolean deletable = user.isAdmin()
                    || (!agent.isSystemPreset() && user.getUserId().equals(agent.getCreatedBy()))
                    || (agent.isSystemPreset() && linked);
            String mode = deletable ? resolveDeleteMode(user, agent).name() : null;
            summaries.add(new AgentSummary(
                    agent.getId(),
                    agent.getAgentName(),
                    agent.getAgentType(),
                    mode,
                    deletable,
                    linked || (!agent.isSystemPreset() && visibleList)));
        }
        return summaries;
    }

    private boolean isLinked(Long userId, Long agentId) {
        return libraryMapper.countLink(userId, agentId) > 0;
    }

    private String normalize(String keyword) {
        return keyword == null ? "" : keyword.trim();
    }

    private void requireUser(AuthenticatedUser user) {
        if (user == null || user.getUserId() == null) {
            throw new BusinessException(401, "未登录或登录已失效");
        }
    }

    private void validateAgentId(Long agentId) {
        if (agentId == null || agentId <= 0) {
            throw new BusinessException(400, "agentId格式无效");
        }
    }

    private void audit(
            AuthenticatedUser user,
            Agent agent,
            AgentDeleteMode mode,
            String result) {
        log.info("Agent delete operatorId={}, agentId={}, agentType={}, mode={}, result={}",
                user.getUserId(), agent.getId(), agent.getAgentType(), mode, result);
    }
}
