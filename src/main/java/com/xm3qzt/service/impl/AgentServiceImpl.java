package com.xm3qzt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xm3qzt.common.BusinessException;
import com.xm3qzt.dto.CreateAgentRequest;
import com.xm3qzt.dto.agent.AgentDeleteCheck;
import com.xm3qzt.dto.agent.AgentDeleteMode;
import com.xm3qzt.dto.agent.AgentDeleteResult;
import com.xm3qzt.dto.agent.AgentLibraryResult;
import com.xm3qzt.dto.agent.AgentSummary;
import com.xm3qzt.dto.agent.ReferencedConversation;
import com.xm3qzt.entity.Agent;
import com.xm3qzt.entity.PresetAgent;
import com.xm3qzt.repository.AgentMapper;
import com.xm3qzt.repository.ConversationMessageMapper;
import com.xm3qzt.repository.PresetAgentMapper;
import com.xm3qzt.repository.UserAgentLibraryMapper;
import com.xm3qzt.security.AuthenticatedUser;
import com.xm3qzt.service.AgentService;
import com.xm3qzt.vo.AgentVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AgentServiceImpl implements AgentService {

    private static final int MAX_AGENT_COUNT = 10;

    private final AgentMapper agentMapper;
    private final PresetAgentMapper presetAgentMapper;
    private final UserAgentLibraryMapper libraryMapper;
    private final ConversationMessageMapper conversationMessageMapper;

    public AgentServiceImpl(
            AgentMapper agentMapper,
            PresetAgentMapper presetAgentMapper,
            UserAgentLibraryMapper libraryMapper,
            ConversationMessageMapper conversationMessageMapper) {
        this.agentMapper = agentMapper;
        this.presetAgentMapper = presetAgentMapper;
        this.libraryMapper = libraryMapper;
        this.conversationMessageMapper = conversationMessageMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentVO create(AuthenticatedUser user, CreateAgentRequest request) {
        requireUser(user);
        String name = request.getName().trim();
        String prompt = request.getPrompt().trim();

        LambdaQueryWrapper<Agent> owned = new LambdaQueryWrapper<Agent>()
                .eq(Agent::getCreatedBy, user.getUserId());
        if (agentMapper.selectCount(owned) >= MAX_AGENT_COUNT) {
            throw new BusinessException(409,
                    "创建Agent数量已达上限（" + MAX_AGENT_COUNT + "个），请先删除不再使用的Agent");
        }

        LambdaQueryWrapper<Agent> duplicate = new LambdaQueryWrapper<Agent>()
                .eq(Agent::getCreatedBy, user.getUserId())
                .eq(Agent::getName, name);
        if (agentMapper.selectCount(duplicate) > 0) {
            throw new BusinessException(409, "该Agent名称已存在，保存失败，请重新输入");
        }

        List<PresetAgent> presets = presetAgentMapper.selectList(null);
        PresetAgent bestMatch = matchPreset(prompt, presets);
        Agent agent = new Agent();
        agent.setName(name);
        agent.setPrompt(prompt);
        agent.setCreatedBy(user.getUserId());
        agent.setCategory(bestMatch == null ? "通用助手" : bestMatch.getName());
        agent.setPresetAgentId(bestMatch == null ? null : bestMatch.getId());
        agentMapper.insert(agent);
        log.info("Agent create operatorId={}, agentId={}, category={}",
                user.getUserId(), agent.getId(), agent.getCategory());
        return toVO(agent, agent.getCategory());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AgentVO> listPersonal(AuthenticatedUser user) {
        requireUser(user);
        return agentMapper.selectList(new LambdaQueryWrapper<Agent>()
                        .eq(Agent::getCreatedBy, user.getUserId())
                        .orderByAsc(Agent::getName))
                .stream()
                .map(agent -> toVO(agent, agent.getCategory()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AgentVO> listPresets() {
        return presetAgentMapper.selectList(null).stream()
                .map(preset -> AgentVO.builder()
                        .id(preset.getId())
                        .name(preset.getName())
                        .prompt(preset.getPromptTemplate())
                        .category(preset.getName())
                        .presetAgentName(preset.getName())
                        .createTime(preset.getCreateTime())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public int count(AuthenticatedUser user) {
        requireUser(user);
        return agentMapper.selectCount(new LambdaQueryWrapper<Agent>()
                .eq(Agent::getCreatedBy, user.getUserId())).intValue();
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
        return new AgentLibraryResult(agentId, agent.getName(), !alreadyAdded, alreadyAdded);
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
                agent.getName(),
                mode.name(),
                canDelete,
                canDelete ? null : "AGENT_IN_USE",
                canDelete ? null : referenceReason(references),
                references,
                "确定要删除 " + agent.getName() + " 吗？");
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
            return new AgentDeleteResult(agentId, agent.getName(), mode.name(), true, true);
        }
        if (mode != AgentDeleteMode.REMOVE_FROM_USER_LIBRARY && !agent.isActive()) {
            audit(user, agent, mode, "ALREADY_DELETED");
            return new AgentDeleteResult(agentId, agent.getName(), mode.name(), true, true);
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
            if (agentMapper.markDeleted(agentId) == 0) {
                audit(user, agent, mode, "ALREADY_DELETED");
                return new AgentDeleteResult(agentId, agent.getName(), mode.name(), true, true);
            }
        }
        audit(user, agent, mode, "SUCCESS");
        return new AgentDeleteResult(agentId, agent.getName(), mode.name(), true, false);
    }

    @Override
    @Transactional(readOnly = true)
    public Agent requireInvokableAgent(AuthenticatedUser user, Long agentId) {
        requireUser(user);
        validateAgentId(agentId);
        Agent agent = agentMapper.selectById(agentId);
        if (agent == null || !agent.isActive()) {
            throw new BusinessException(404, "Agent不存在或已删除");
        }
        if (user.isAdmin()) {
            return agent;
        }
        if (agent.isSystemPreset()) {
            if (!isLinked(user.getUserId(), agentId)) {
                throw new BusinessException(403, "请先将该Agent加入我的Agent");
            }
            return agent;
        }
        if (!agent.isOwnedBy(user.getUserId())) {
            throw new BusinessException(403, "无权调用其他用户创建的Agent");
        }
        return agent;
    }

    private AgentDeleteMode resolveDeleteMode(AuthenticatedUser user, Agent agent) {
        if (user.isAdmin()) {
            return AgentDeleteMode.ADMIN_GLOBAL_DELETE;
        }
        if (agent.isSystemPreset()) {
            return AgentDeleteMode.REMOVE_FROM_USER_LIBRARY;
        }
        if (agent.isOwnedBy(user.getUserId())) {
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
        return "该Agent在【" + references.get(0).getTitle() + "】对话中被引用";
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
                    || (!agent.isSystemPreset() && agent.isOwnedBy(user.getUserId()))
                    || (agent.isSystemPreset() && linked);
            String mode = deletable ? resolveDeleteMode(user, agent).name() : null;
            summaries.add(new AgentSummary(
                    agent.getId(),
                    agent.getName(),
                    agent.getAgentType(),
                    mode,
                    deletable,
                    linked || (!agent.isSystemPreset() && visibleList)));
        }
        return summaries;
    }

    private PresetAgent matchPreset(String prompt, List<PresetAgent> presets) {
        if (presets == null || presets.isEmpty()) {
            return null;
        }
        String promptLower = prompt.toLowerCase();
        PresetAgent best = null;
        int bestScore = 0;
        for (PresetAgent preset : presets) {
            int score = 0;
            String[] keywords = preset.getKeywords().split(",");
            for (String keyword : keywords) {
                String normalized = keyword.trim().toLowerCase();
                if (!normalized.isEmpty() && promptLower.contains(normalized)) {
                    score++;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = preset;
            }
        }
        return bestScore > 0 ? best : null;
    }

    private AgentVO toVO(Agent agent, String presetName) {
        return AgentVO.builder()
                .id(agent.getId())
                .name(agent.getName())
                .prompt(agent.getPrompt())
                .category(agent.getCategory())
                .presetAgentName(presetName)
                .createTime(agent.getCreateTime())
                .build();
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
