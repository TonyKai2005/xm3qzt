package com.xm3qzt.service.auth;

import com.xm3qzt.common.BusinessException;
import com.xm3qzt.entity.User;
import com.xm3qzt.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;

@Component
public class EmailPasswordLoginStrategy implements LoginStrategy {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public EmailPasswordLoginStrategy(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public String getType() {
        return "EMAIL_PWD";
    }

    @Override
    public User authenticate(Map<String, Object> params) {
        String email = readString(params, "email");
        String password = readString(params, "password");
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            throw new BusinessException(400, "请输入邮箱和密码");
        }
        User user = userService.findByEmail(email);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!user.isActive()) {
            throw new BusinessException(403, "账号已停用，请联系管理员");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(401, "账号或密码错误");
        }
        return user;
    }

    private String readString(Map<String, Object> params, String key) {
        Object value = params.get(key);
        return value instanceof String && StringUtils.hasText((String) value)
                ? ((String) value).trim()
                : null;
    }
}
