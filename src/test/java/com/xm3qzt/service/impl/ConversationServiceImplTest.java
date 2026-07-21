package com.xm3qzt.service.impl;

import com.xm3qzt.common.BusinessException;
import com.xm3qzt.dto.conversation.AgentInvokeRequest;
import com.xm3qzt.dto.conversation.AgentInvokeResponse;
import com.xm3qzt.entity.Agent;
import com.xm3qzt.entity.AgentInvocationLog;
import com.xm3qzt.entity.Conversation;
import com.xm3qzt.entity.ConversationMessage;
import com.xm3qzt.repository.AgentInvocationLogMapper;
import com.xm3qzt.repository.ConversationMapper;
import com.xm3qzt.repository.ConversationMessageMapper;
import com.xm3qzt.security.AuthenticatedUser;
import com.xm3qzt.service.AgentService;
import com.xm3qzt.service.model.AgentModelProvider;
import com.xm3qzt.service.model.AgentModelRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversationServiceImplTest {

    @Mock
    private AgentService agentService;
    @Mock
    private ConversationMapper conversationMapper;
    @Mock
    private ConversationMessageMapper messageMapper;
    @Mock
    private AgentInvocationLogMapper invocationLogMapper;
    @Mock
    private AgentModelProvider modelProvider;

    private ConversationServiceImpl service;
    private AuthenticatedUser user;
    private Agent agent;

    @BeforeEach
    void setUp() {
        service = new ConversationServiceImpl(
                agentService, conversationMapper, messageMapper, invocationLogMapper, modelProvider);
        user = new AuthenticatedUser(1L, "user", "", false);
        agent = new Agent();
        agent.setId(10L);
        agent.setName("报告助手");
        agent.setPrompt("请严格使用 1. 2. 3. 编号输出三项内容");
        agent.setDeleted(0);
    }

    @Test
    void presetPromptIsSentToProviderAndSuccessIsLogged() {
        AgentInvokeRequest request = request();
        when(agentService.requireInvokableAgent(user, 10L)).thenReturn(agent);
        when(messageMapper.selectRecentMessages(7L, 20)).thenReturn(Collections.emptyList());
        when(modelProvider.generate(any(AgentModelRequest.class))).thenReturn("1. 第一项\n2. 第二项\n3. 第三项");
        assignGeneratedIds();

        AgentInvokeResponse response = service.invokeAgent(user, request);

        ArgumentCaptor<AgentModelRequest> providerRequest =
                ArgumentCaptor.forClass(AgentModelRequest.class);
        verify(modelProvider).generate(providerRequest.capture());
        assertTrue(providerRequest.getValue().getSystemPrompt().contains(agent.getPrompt()));
        assertEquals("总结本周工作", providerRequest.getValue().getUserMessage());
        assertEquals(7L, response.getConversationId());
        assertEquals("报告助手", response.getAgentName());

        ArgumentCaptor<AgentInvocationLog> log = ArgumentCaptor.forClass(AgentInvocationLog.class);
        verify(invocationLogMapper).updateById(log.capture());
        assertEquals(AgentInvocationLog.RESULT_SUCCESS, log.getValue().getResult());
    }

    @Test
    void providerFailureIsReturnedClearlyAndRecorded() {
        AgentInvokeRequest request = request();
        when(agentService.requireInvokableAgent(user, 10L)).thenReturn(agent);
        when(messageMapper.selectRecentMessages(7L, 20)).thenReturn(Collections.emptyList());
        when(modelProvider.generate(any(AgentModelRequest.class)))
                .thenThrow(new BusinessException(503, "模型服务未配置"));
        assignGeneratedIds();

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.invokeAgent(user, request));

        assertEquals(503, error.getCode());
        ArgumentCaptor<AgentInvocationLog> log = ArgumentCaptor.forClass(AgentInvocationLog.class);
        verify(invocationLogMapper).updateById(log.capture());
        assertEquals(AgentInvocationLog.RESULT_FAILURE, log.getValue().getResult());
        assertEquals("模型服务未配置", log.getValue().getFailureReason());
    }

    private AgentInvokeRequest request() {
        AgentInvokeRequest request = new AgentInvokeRequest();
        request.setAgentId(10L);
        request.setMessage("总结本周工作");
        return request;
    }

    private void assignGeneratedIds() {
        doAnswer(invocation -> {
            Conversation conversation = invocation.getArgument(0);
            conversation.setId(7L);
            return 1;
        }).when(conversationMapper).insert(any(Conversation.class));
        doAnswer(invocation -> {
            ConversationMessage message = invocation.getArgument(0);
            message.setId(ConversationMessage.ROLE_ASSISTANT.equals(message.getRole()) ? 9L : 8L);
            return 1;
        }).when(messageMapper).insert(any(ConversationMessage.class));
        doAnswer(invocation -> {
            AgentInvocationLog log = invocation.getArgument(0);
            log.setId(11L);
            return 1;
        }).when(invocationLogMapper).insert(any(AgentInvocationLog.class));
    }
}
