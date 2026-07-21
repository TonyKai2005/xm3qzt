package com.xm3qzt.controller;

import com.xm3qzt.common.R;
import com.xm3qzt.dto.CreateAgentRequest;
import com.xm3qzt.service.AgentService;
import com.xm3qzt.vo.AgentVO;
import lombok.RequiredArgsConstructor;

import javax.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Agent 控制器
 */
@RestController
@RequestMapping("/api/agents")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    /**
     * 创建Agent
     */
    @PostMapping
    public R<AgentVO> create(@Valid @RequestBody CreateAgentRequest request) {
        AgentVO vo = agentService.create(request);
        return R.ok("创建成功", vo);
    }

    /**
     * 获取所有Agent列表
     */
    @GetMapping
    public R<List<AgentVO>> list() {
        return R.ok(agentService.list());
    }

    /**
     * 获取预设Agent列表
     */
    @GetMapping("/presets")
    public R<List<AgentVO>> listPresets() {
        return R.ok(agentService.listPresets());
    }

    /**
     * 获取Agent总数及上限
     */
    @GetMapping("/count")
    public R<Map<String, Object>> count() {
        int count = agentService.count();
        return R.ok(Map.of("count", count, "maxLimit", 10));
    }

    /**
     * 删除Agent
     */
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        agentService.delete(id);
        return R.ok("删除成功", null);
    }
}
