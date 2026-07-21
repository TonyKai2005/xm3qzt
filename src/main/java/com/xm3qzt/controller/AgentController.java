package com.xm3qzt.controller;

import com.xm3qzt.common.R;
import com.xm3qzt.dto.CreateAgentRequest;
import com.xm3qzt.dto.agent.AgentDeleteCheck;
import com.xm3qzt.dto.agent.AgentDeleteResult;
import com.xm3qzt.dto.agent.AgentLibraryResult;
import com.xm3qzt.dto.agent.AgentSummary;
import com.xm3qzt.security.AuthenticatedUser;
import com.xm3qzt.security.SecurityUtils;
import com.xm3qzt.service.AgentService;
import com.xm3qzt.vo.AgentVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/agents", "/api/agents"})
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping
    public R<AgentVO> create(@Valid @RequestBody CreateAgentRequest request) {
        return R.ok("创建成功", agentService.create(currentUser(), request));
    }

    @GetMapping
    public R<List<AgentSummary>> list(
            @RequestParam(value = "q", required = false) String keyword) {
        return R.ok(agentService.listVisible(currentUser(), keyword));
    }

    @GetMapping("/mine")
    public R<List<AgentVO>> listPersonal() {
        return R.ok(agentService.listPersonal(currentUser()));
    }

    @GetMapping("/catalog")
    public R<List<AgentSummary>> catalog(
            @RequestParam(value = "q", required = false) String keyword) {
        return R.ok(agentService.listCatalog(currentUser(), keyword));
    }

    @GetMapping("/presets")
    public R<List<AgentVO>> listPresets() {
        return R.ok(agentService.listPresets());
    }

    @GetMapping("/count")
    public R<Map<String, Object>> count() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", agentService.count(currentUser()));
        result.put("maxLimit", 10);
        return R.ok(result);
    }

    @PostMapping("/{agentId}/library")
    public R<AgentLibraryResult> addToLibrary(@PathVariable Long agentId) {
        AgentLibraryResult result = agentService.addSystemAgent(currentUser(), agentId);
        return R.ok(result.isAlreadyAdded() ? "Agent已在用户库中" : "Agent添加成功", result);
    }

    @GetMapping({"/{agentId}/delete-check", "/{agentId}/delete-confirmation"})
    public R<AgentDeleteCheck> deleteCheck(@PathVariable Long agentId) {
        return R.ok(agentService.getDeleteCheck(currentUser(), agentId));
    }

    @DeleteMapping("/{agentId}")
    public R<AgentDeleteResult> delete(@PathVariable Long agentId) {
        AgentDeleteResult result = agentService.deleteAgent(currentUser(), agentId);
        return R.ok(result.isAlreadyDeleted() ? "Agent已删除或移除" : "删除成功", result);
    }

    private AuthenticatedUser currentUser() {
        return SecurityUtils.currentUser();
    }
}
