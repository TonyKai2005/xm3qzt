package com.xm3qzt.controller;

import com.xm3qzt.common.R;
import com.xm3qzt.dto.conversation.AgentInvokeRequest;
import com.xm3qzt.dto.conversation.AgentInvokeResponse;
import com.xm3qzt.dto.conversation.ConversationMessageVO;
import com.xm3qzt.dto.conversation.ConversationSummary;
import com.xm3qzt.security.SecurityUtils;
import com.xm3qzt.service.ConversationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping
    public R<List<ConversationSummary>> list() {
        return R.ok(conversationService.list(SecurityUtils.currentUser()));
    }

    @GetMapping("/{conversationId}/messages")
    public R<List<ConversationMessageVO>> messages(@PathVariable Long conversationId) {
        return R.ok(conversationService.messages(SecurityUtils.currentUser(), conversationId));
    }

    @PostMapping("/invoke-agent")
    public R<AgentInvokeResponse> invokeAgent(@Valid @RequestBody AgentInvokeRequest request) {
        return R.ok("Agent调用成功",
                conversationService.invokeAgent(SecurityUtils.currentUser(), request));
    }
}
