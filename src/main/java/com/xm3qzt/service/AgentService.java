package com.xm3qzt.service;

import com.xm3qzt.dto.CreateAgentRequest;
import com.xm3qzt.vo.AgentVO;

import java.util.List;

/**
 * Agent 服务接口
 */
public interface AgentService {

    /**
     * 创建Agent
     */
    AgentVO create(CreateAgentRequest request);

    /**
     * 获取所有用户Agent列表
     */
    List<AgentVO> list();

    /**
     * 获取所有预设Agent
     */
    List<AgentVO> listPresets();

    /**
     * 获取当前Agent总数
     */
    int count();

    /**
     * 删除Agent
     */
    void delete(Long id);
}
