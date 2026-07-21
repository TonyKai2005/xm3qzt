package com.xm3qzt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xm3qzt.common.BusinessException;
import com.xm3qzt.dto.conversation.AgentInvokeRequest;
import com.xm3qzt.dto.conversation.AgentInvokeResponse;
import com.xm3qzt.dto.conversation.ConversationMessageVO;
import com.xm3qzt.dto.conversation.ConversationSummary;
import com.xm3qzt.entity.Agent;
import com.xm3qzt.entity.AgentInvocationLog;
import com.xm3qzt.entity.Conversation;
import com.xm3qzt.entity.ConversationMessage;
import com.xm3qzt.repository.AgentInvocationLogMapper;
import com.xm3qzt.repository.ConversationMapper;
import com.xm3qzt.repository.ConversationMessageMapper;
import com.xm3qzt.security.AuthenticatedUser;
import com.xm3qzt.service.AgentService;
import com.xm3qzt.service.ConversationService;
import com.xm3qzt.service.model.AgentModelProvider;
import com.xm3qzt.service.model.AgentModelRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ConversationServiceImpl implements ConversationService {

    private static final int CONTEXT_MESSAGE_LIMIT = 20;

    private final AgentService agentService;
    private final ConversationMapper conversationMapper;
    private final ConversationMessageMapper messageMapper;
    private final AgentInvocationLogMapper invocationLogMapper;
    private final AgentModelProvider modelProvider;

    public ConversationServiceImpl(
            AgentService agentService,
            ConversationMapper conversationMapper,
            ConversationMessageMapper messageMapper,
            AgentInvocationLogMapper invocationLogMapper,
            AgentModelProvider modelProvider) {
        this.agentService = agentService;
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
        this.invocationLogMapper = invocationLogMapper;
        this.modelProvider = modelProvider;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationSummary> list(AuthenticatedUser user) {
        requireUser(user);
        return conversationMapper.selectForUser(user.getUserId()).stream()
                .map(item -> new ConversationSummary(
                        item.getId(), item.getTitle(), item.getUpdateTime()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationMessageVO> messages(AuthenticatedUser user, Long conversationId) {
        Conversation conversation = requireOwnedConversation(user, conversationId);
        return messageMapper.selectList(new LambdaQueryWrapper<ConversationMessage>()
                        .eq(ConversationMessage::getConversationId, conversation.getId())
                        .orderByAsc(ConversationMessage::getId))
                .stream()
                .map(message -> new ConversationMessageVO(
                        message.getId(),
                        message.getRole(),
                        message.getContent(),
                        message.getAgentId(),
                        message.getCreateTime()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(noRollbackFor = BusinessException.class)
    public AgentInvokeResponse invokeAgent(AuthenticatedUser user, AgentInvokeRequest request) {
        requireUser(user);
        Agent agent = agentService.requireInvokableAgent(user, request.getAgentId());
        Conversation conversation = request.getConversationId() == null
                ? createConversation(user, request.getMessage())
                : requireOwnedConversation(user, request.getConversationId());
        List<ConversationMessage> history = messageMapper.selectRecentMessages(
                conversation.getId(), CONTEXT_MESSAGE_LIMIT);

        ConversationMessage userMessage = new ConversationMessage();
        userMessage.setConversationId(conversation.getId());
        userMessage.setRole(ConversationMessage.ROLE_USER);
        userMessage.setContent(request.getMessage().trim());
        messageMapper.insert(userMessage);

        LocalDateTime invokedAt = LocalDateTime.now();
        AgentInvocationLog invocationLog = new AgentInvocationLog();
        invocationLog.setUserId(user.getUserId());
        invocationLog.setAgentId(agent.getId());
        invocationLog.setConversationId(conversation.getId());
        invocationLog.setInvokedAt(invokedAt);
        invocationLog.setResult(AgentInvocationLog.RESULT_PENDING);
        invocationLogMapper.insert(invocationLog);

        String answer;
        try {
            answer = modelProvider.generate(new AgentModelRequest(
                    buildSystemPrompt(agent), request.getMessage().trim(), history));
            invocationLog.setResult(AgentInvocationLog.RESULT_SUCCESS);
            invocationLogMapper.updateById(invocationLog);
        } catch (RuntimeException exception) {
            invocationLog.setResult(AgentInvocationLog.RESULT_FAILURE);
            invocationLog.setFailureReason(failureReason(exception));
            invocationLogMapper.updateById(invocationLog);
            log.warn("Agent invoke failed userId={}, agentId={}, conversationId={}, reason={}",
                    user.getUserId(), agent.getId(), conversation.getId(), exception.getMessage());
            if (exception instanceof BusinessException) {
                throw exception;
            }
            throw new BusinessException(502, "Agent调用失败，请稍后重试");
        }

        ConversationMessage assistantMessage = new ConversationMessage();
        assistantMessage.setConversationId(conversation.getId());
        assistantMessage.setRole(ConversationMessage.ROLE_ASSISTANT);
        assistantMessage.setContent(answer);
        assistantMessage.setAgentId(agent.getId());
        messageMapper.insert(assistantMessage);
        log.info("Agent invoke success userId={}, agentId={}, conversationId={}",
                user.getUserId(), agent.getId(), conversation.getId());

        return new AgentInvokeResponse(
                conversation.getId(),
                assistantMessage.getId(),
                agent.getId(),
                agent.getName(),
                answer,
                invokedAt);
    }

    private Conversation createConversation(AuthenticatedUser user, String message) {
        Conversation conversation = new Conversation();
        conversation.setUserId(user.getUserId());
        conversation.setTitle(autoTitle(message));
        conversationMapper.insert(conversation);
        return conversation;
    }

    private Conversation requireOwnedConversation(AuthenticatedUser user, Long conversationId) {
        requireUser(user);
        if (conversationId == null || conversationId <= 0) {
            throw new BusinessException(400, "conversationId格式无效");
        }
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(404, "对话不存在");
        }
        if (!user.getUserId().equals(conversation.getUserId())) {
            throw new BusinessException(403, "无权访问该对话");
        }
        return conversation;
    }

    private String buildSystemPrompt(Agent agent) {
        return "你正在以Agent「" + agent.getName() + "」身份协助用户。\n"
                + "请严格遵循以下预设提示词，包含其中的格式、编号和输出要求：\n"
                + agent.getPrompt();
    }

    private String autoTitle(String message) {
        String value = message == null ? "新建对话" : message.trim().replaceAll("\\s+", " ");
        if (value.isEmpty()) {
            return "新建对话";
        }
        return value.length() <= 30 ? value : value.substring(0, 30);
    }

    private String failureReason(RuntimeException exception) {
        String reason = exception.getMessage();
        if (reason == null || reason.trim().isEmpty()) {
            reason = exception.getClass().getSimpleName();
        }
        return reason.length() <= 500 ? reason : reason.substring(0, 500);
    }

    private void requireUser(AuthenticatedUser user) {
        if (user == null || user.getUserId() == null) {
            throw new BusinessException(401, "未登录或登录已失效");
        }
    }
}
