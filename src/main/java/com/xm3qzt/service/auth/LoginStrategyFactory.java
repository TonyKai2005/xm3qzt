package com.xm3qzt.service.auth;

import com.xm3qzt.common.BusinessException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class LoginStrategyFactory {

    private final Map<String, LoginStrategy> strategies = new HashMap<>();

    public LoginStrategyFactory(List<LoginStrategy> loginStrategies) {
        for (LoginStrategy strategy : loginStrategies) {
            strategies.put(strategy.getType(), strategy);
        }
    }

    public LoginStrategy getStrategy(String loginType) {
        if (!StringUtils.hasText(loginType)) {
            throw new BusinessException(400, "请选择登录方式");
        }
        String normalized = loginType.trim();
        if ("MOBILE_CODE".equalsIgnoreCase(normalized)
                || "SMS_LOGIN".equalsIgnoreCase(normalized)) {
            normalized = "smsLogin";
        }
        LoginStrategy strategy = strategies.get(normalized);
        if (strategy == null) {
            throw new BusinessException(400, "不支持的登录方式");
        }
        return strategy;
    }
}
