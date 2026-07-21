package com.xm3qzt.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Agent 视图对象
 */
@Data
@Builder
public class AgentVO {

    private Long id;
    private String name;
    private String prompt;
    private String category;
    private String presetAgentName;
    private LocalDateTime createTime;
}
