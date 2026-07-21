package com.xm3qzt.service.model;

import com.xm3qzt.common.BusinessException;
import com.xm3qzt.entity.ConversationMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容的模型 Provider。通过配置即可替换服务地址和模型。
 */
@Component
public class OpenAiCompatibleAgentModelProvider implements AgentModelProvider {

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String apiKey;
    private final String model;

    public OpenAiCompatibleAgentModelProvider(
            RestTemplateBuilder builder,
            @Value("${agent.model.base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${agent.model.api-key:}") String apiKey,
            @Value("${agent.model.name:gpt-4o-mini}") String model,
            @Value("${agent.model.timeout-seconds:60}") long timeoutSeconds) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(Math.min(timeoutSeconds, 15)))
                .setReadTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public String generate(AgentModelRequest request) {
        if (!StringUtils.hasText(apiKey)) {
            throw new BusinessException(503, "模型服务未配置，请设置 AGENT_MODEL_API_KEY");
        }

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(message("system", request.getSystemPrompt()));
        if (request.getHistory() != null) {
            for (ConversationMessage history : request.getHistory()) {
                String role = ConversationMessage.ROLE_ASSISTANT.equals(history.getRole())
                        ? "assistant" : "user";
                messages.add(message(role, history.getContent()));
            }
        }
        messages.add(message("user", request.getUserMessage()));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("messages", messages);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    baseUrl + "/chat/completions",
                    new HttpEntity<Map<String, Object>>(payload, headers),
                    Map.class);
            String content = extractContent(response.getBody());
            if (!StringUtils.hasText(content)) {
                throw new BusinessException(502, "模型服务返回了空响应");
            }
            return content.trim();
        } catch (RestClientResponseException exception) {
            throw new BusinessException(502,
                    "模型调用失败，服务返回状态码 " + exception.getRawStatusCode());
        } catch (ResourceAccessException exception) {
            throw new BusinessException(504, "模型调用超时或网络不可达");
        }
    }

    private Map<String, String> message(String role, String content) {
        Map<String, String> message = new LinkedHashMap<>();
        message.put("role", role);
        message.put("content", content);
        return message;
    }

    @SuppressWarnings("unchecked")
    private String extractContent(Map<?, ?> body) {
        if (body == null || !(body.get("choices") instanceof List)) {
            return null;
        }
        List<?> choices = (List<?>) body.get("choices");
        if (choices.isEmpty() || !(choices.get(0) instanceof Map)) {
            return null;
        }
        Object message = ((Map<?, ?>) choices.get(0)).get("message");
        if (!(message instanceof Map)) {
            return null;
        }
        Object content = ((Map<?, ?>) message).get("content");
        return content instanceof String ? (String) content : null;
    }
}
