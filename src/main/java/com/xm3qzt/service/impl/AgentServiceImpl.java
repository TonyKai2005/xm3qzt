package com.xm3qzt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xm3qzt.common.BusinessException;
import com.xm3qzt.dto.CreateAgentRequest;
import com.xm3qzt.entity.Agent;
import com.xm3qzt.entity.PresetAgent;
import com.xm3qzt.repository.AgentMapper;
import com.xm3qzt.repository.PresetAgentMapper;
import com.xm3qzt.service.AgentService;
import com.xm3qzt.vo.AgentVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Agent 服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentServiceImpl implements AgentService {

    private static final int MAX_AGENT_COUNT = 10;

    private final AgentMapper agentMapper;
    private final PresetAgentMapper presetAgentMapper;

    @Override
    @Transactional
    public AgentVO create(CreateAgentRequest request) {
        String name = request.getName().trim();
        String prompt = request.getPrompt().trim();

        // 1. 上限校验
        long currentCount = agentMapper.selectCount(null);
        if (currentCount >= MAX_AGENT_COUNT) {
            throw new BusinessException("创建Agent数量已达上限（" + MAX_AGENT_COUNT + "个），请先删除不再使用的Agent");
        }

        // 2. 名称重复校验
        LambdaQueryWrapper<Agent> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Agent::getName, name);
        if (agentMapper.selectCount(wrapper) > 0) {
            throw new BusinessException("该Agent名称已存在，保存失败，请重新输入");
        }

        // 3. 匹配预设Agent（关键词相似度匹配）
        List<PresetAgent> presets = presetAgentMapper.selectList(null);
        String[] bestMatch = matchPreset(prompt, presets);

        // 4. 保存
        Agent agent = new Agent();
        agent.setName(name);
        agent.setPrompt(prompt);
        agent.setCategory(bestMatch[0]);
        agent.setPresetAgentId(bestMatch[1] != null ? Long.parseLong(bestMatch[1]) : null);
        agentMapper.insert(agent);

        log.info("Agent创建成功: name={}, category={}, presetId={}", name, bestMatch[0], bestMatch[1]);

        return toVO(agent, bestMatch[0]);
    }

    @Override
    public List<AgentVO> list() {
        List<Agent> agents = agentMapper.selectList(null);
        return agents.stream()
                .map(a -> toVO(a, a.getCategory()))
                .collect(Collectors.toList());
    }

    @Override
    public List<AgentVO> listPresets() {
        return presetAgentMapper.selectList(null).stream()
                .map(p -> AgentVO.builder()
                        .id(p.getId())
                        .name(p.getName())
                        .prompt(p.getPromptTemplate())
                        .category(p.getName())
                        .presetAgentName(p.getName())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public int count() {
        return (int) agentMapper.selectCount(null);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        agentMapper.deleteById(id);
    }

    /**
     * 关键词匹配预设Agent
     * 将用户提示词与每个预设Agent的关键词做匹配，返回得分最高的预设
     *
     * @return [categoryName, presetAgentId]
     */
    private String[] matchPreset(String prompt, List<PresetAgent> presets) {
        if (presets.isEmpty()) {
            return new String[]{null, null};
        }

        String promptLower = prompt.toLowerCase();
        PresetAgent best = null;
        int bestScore = 0;

        for (PresetAgent preset : presets) {
            int score = 0;
            String[] keywords = preset.getKeywords().split(",");
            for (String kw : keywords) {
                String kwTrimmed = kw.trim().toLowerCase();
                if (!kwTrimmed.isEmpty() && promptLower.contains(kwTrimmed)) {
                    score++;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = preset;
            }
        }

        // 至少命中一个关键词才算匹配成功
        if (best != null && bestScore > 0) {
            return new String[]{best.getName(), String.valueOf(best.getId())};
        }
        return new String[]{"通用助手", null};
    }

    private AgentVO toVO(Agent agent, String presetName) {
        return AgentVO.builder()
                .id(agent.getId())
                .name(agent.getName())
                .prompt(agent.getPrompt())
                .category(agent.getCategory())
                .presetAgentName(presetName)
                .createTime(agent.getCreateTime())
                .build();
    }
}
