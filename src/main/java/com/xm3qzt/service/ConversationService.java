package com.xm3qzt.service;

import com.xm3qzt.dto.conversation.AgentInvokeRequest;
import com.xm3qzt.dto.conversation.AgentInvokeResponse;
import com.xm3qzt.dto.conversation.ConversationMessageVO;
import com.xm3qzt.dto.conversation.ConversationSummary;
import com.xm3qzt.security.AuthenticatedUser;

import java.util.List;

public interface ConversationService {
    List<ConversationSummary> list(AuthenticatedUser user);

    List<ConversationMessageVO> messages(AuthenticatedUser user, Long conversationId);

    AgentInvokeResponse invokeAgent(AuthenticatedUser user, AgentInvokeRequest request);
}
