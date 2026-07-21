package com.xm3qzt.dto.conversation;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;

@Data
public class AgentInvokeRequest {
    private Long conversationId;

    @NotNull(message = "agentId不能为空")
    @Positive(message = "agentId格式无效")
    private Long agentId;

    @NotBlank(message = "消息内容不能为空")
    @Size(max = 10000, message = "消息内容不能超过10000个字符")
    private String message;
}
