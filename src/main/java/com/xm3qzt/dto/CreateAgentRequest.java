package com.xm3qzt.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import lombok.Data;

/**
 * 创建Agent请求
 */
@Data
public class CreateAgentRequest {

    @NotBlank(message = "Agent名称不能为空")
    @Size(max = 20, message = "Agent名称长度不能超过20个字符")
    @Pattern(regexp = "^[\\u4e00-\\u9fa5a-zA-Z0-9_\\-]+$", message = "不得使用特殊字符")
    private String name;

    @NotBlank(message = "提示词不能为空")
    private String prompt;
}
