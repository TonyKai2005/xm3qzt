package com.xm3qzt.service.impl;

import com.xm3qzt.common.BusinessException;
import com.xm3qzt.dto.agent.AgentDeleteCheck;
import com.xm3qzt.dto.agent.AgentDeleteMode;
import com.xm3qzt.dto.agent.AgentDeleteResult;
import com.xm3qzt.dto.agent.ReferencedConversation;
import com.xm3qzt.entity.Agent;
import com.xm3qzt.repository.AgentMapper;
import com.xm3qzt.repository.ConversationMessageMapper;
import com.xm3qzt.repository.UserAgentLibraryMapper;
import com.xm3qzt.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentServiceImplTest {

    @Mock
    private AgentMapper agentMapper;
    @Mock
    private UserAgentLibraryMapper libraryMapper;
    @Mock
    private ConversationMessageMapper conversationMessageMapper;

    private AgentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AgentServiceImpl(agentMapper, libraryMapper, conversationMessageMapper);
    }

    @Test
    void normalUserOnlyRemovesPresetFromOwnLibrary() {
        Agent agent = presetAgent();
        AuthenticatedUser user = normalUser();
        when(agentMapper.selectByIdForUpdate(10L)).thenReturn(agent);
        when(libraryMapper.countLink(1L, 10L)).thenReturn(1L);
        when(conversationMessageMapper.selectReferencesForUser(10L, 1L))
                .thenReturn(Collections.<ReferencedConversation>emptyList());

        AgentDeleteResult result = service.deleteAgent(user, 10L);

        assertEquals(AgentDeleteMode.REMOVE_FROM_USER_LIBRARY.name(), result.getDeleteMode());
        assertFalse(result.isAlreadyDeleted());
        verify(libraryMapper).removeForUser(1L, 10L);
        verify(libraryMapper, never()).removeForAllUsers(10L);
        verify(agentMapper, never()).markDeleted(10L);
    }

    @Test
    void administratorDeletesAgentGlobally() {
        Agent agent = presetAgent();
        AuthenticatedUser admin = new AuthenticatedUser(99L, "admin", "", true);
        when(agentMapper.selectByIdForUpdate(10L)).thenReturn(agent);
        when(conversationMessageMapper.selectReferences(10L))
                .thenReturn(Collections.<ReferencedConversation>emptyList());
        when(agentMapper.markDeleted(10L)).thenReturn(1);

        AgentDeleteResult result = service.deleteAgent(admin, 10L);

        assertEquals(AgentDeleteMode.ADMIN_GLOBAL_DELETE.name(), result.getDeleteMode());
        verify(libraryMapper).removeForAllUsers(10L);
        verify(agentMapper).markDeleted(10L);
        verify(libraryMapper, never()).removeForUser(99L, 10L);
    }

    @Test
    void normalUserDeletesOwnCreatedAgentGlobally() {
        Agent agent = userCreatedAgent(1L);
        AuthenticatedUser user = normalUser();
        when(agentMapper.selectByIdForUpdate(11L)).thenReturn(agent);
        when(conversationMessageMapper.selectReferences(11L))
                .thenReturn(Collections.<ReferencedConversation>emptyList());
        when(agentMapper.markDeleted(11L)).thenReturn(1);

        AgentDeleteResult result = service.deleteAgent(user, 11L);

        assertEquals(AgentDeleteMode.DELETE_USER_AGENT.name(), result.getDeleteMode());
        verify(libraryMapper).removeForAllUsers(11L);
        verify(agentMapper).markDeleted(11L);
    }

    @Test
    void normalUserCannotDeleteAnotherUsersCreatedAgent() {
        Agent agent = userCreatedAgent(2L);
        AuthenticatedUser user = normalUser();
        when(agentMapper.selectByIdForUpdate(11L)).thenReturn(agent);

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.deleteAgent(user, 11L));

        assertEquals(403, error.getCode());
        verify(libraryMapper, never()).removeForAllUsers(11L);
        verify(agentMapper, never()).markDeleted(11L);
    }

    @Test
    void referencedAgentReturnsRealConversationTitleAndDisablesDelete() {
        Agent agent = presetAgent();
        AuthenticatedUser user = normalUser();
        when(agentMapper.selectById(10L)).thenReturn(agent);
        when(libraryMapper.countLink(1L, 10L)).thenReturn(1L);
        when(conversationMessageMapper.selectReferencesForUser(10L, 1L))
                .thenReturn(Collections.singletonList(new ReferencedConversation(7L, "采购审批")));

        AgentDeleteCheck check = service.getDeleteCheck(user, 10L);

        assertFalse(check.isCanDelete());
        assertEquals("该Agent在【采购审批】对话中被引用", check.getReasonMessage());
        assertEquals("确定要删除 合同助手 吗？", check.getConfirmationMessage());
    }

    @Test
    void repeatedPresetRemovalIsIdempotent() {
        Agent agent = presetAgent();
        AuthenticatedUser user = normalUser();
        when(agentMapper.selectByIdForUpdate(10L)).thenReturn(agent);
        when(libraryMapper.countLink(1L, 10L)).thenReturn(0L);

        AgentDeleteResult result = service.deleteAgent(user, 10L);

        assertTrue(result.isDeleted());
        assertTrue(result.isAlreadyDeleted());
        verify(conversationMessageMapper, never()).selectReferencesForUser(10L, 1L);
        verify(libraryMapper, never()).removeForUser(1L, 10L);
    }

    @Test
    void referencedAgentCannotBeDeleted() {
        Agent agent = presetAgent();
        AuthenticatedUser user = normalUser();
        when(agentMapper.selectByIdForUpdate(10L)).thenReturn(agent);
        when(libraryMapper.countLink(1L, 10L)).thenReturn(1L);
        when(conversationMessageMapper.selectReferencesForUser(10L, 1L))
                .thenReturn(Collections.singletonList(new ReferencedConversation(7L, "采购审批")));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.deleteAgent(user, 10L));

        assertEquals(409, error.getCode());
        assertEquals("该Agent在【采购审批】对话中被引用", error.getMessage());
        verify(libraryMapper, never()).removeForUser(1L, 10L);
    }

    private AuthenticatedUser normalUser() {
        return new AuthenticatedUser(1L, "user", "", false);
    }

    private Agent presetAgent() {
        Agent agent = new Agent();
        agent.setId(10L);
        agent.setAgentName("合同助手");
        agent.setAgentType(Agent.TYPE_SYSTEM_PRESET);
        agent.setCreatedBy(99L);
        agent.setStatus(Agent.STATUS_ACTIVE);
        agent.setAvailable(Boolean.TRUE);
        return agent;
    }

    private Agent userCreatedAgent(Long ownerId) {
        Agent agent = new Agent();
        agent.setId(11L);
        agent.setAgentName("个人助手");
        agent.setAgentType(Agent.TYPE_USER_CREATED);
        agent.setCreatedBy(ownerId);
        agent.setStatus(Agent.STATUS_ACTIVE);
        agent.setAvailable(Boolean.TRUE);
        return agent;
    }
}
