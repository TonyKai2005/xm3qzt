package com.xm3qzt.service.auth;

import com.xm3qzt.common.BusinessException;
import com.xm3qzt.entity.User;
import com.xm3qzt.service.SmsCodeService;
import com.xm3qzt.service.UserService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;

@Component
public class SmsLoginStrategy implements LoginStrategy {

    private final UserService userService;
    private final SmsCodeService smsCodeService;

    public SmsLoginStrategy(UserService userService, SmsCodeService smsCodeService) {
        this.userService = userService;
        this.smsCodeService = smsCodeService;
    }

    @Override
    public String getType() {
        return "smsLogin";
    }

    @Override
    public User authenticate(Map<String, Object> params) {
        String phone = readString(params, "phone_number", "phone", "mobile");
        String code = readString(params, "sms", "smsCode", "sms_code");
        if (!smsCodeService.isValidPhone(phone)
                || !StringUtils.hasText(code)
                || !code.matches("\\d{6}")) {
            throw new BusinessException(401, "手机号或验证码错误");
        }
        if (!smsCodeService.consumeCode(phone, code)) {
            throw new BusinessException(401, "手机号或验证码错误");
        }
        User user = userService.findByPhone(phone);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!user.isActive()) {
            throw new BusinessException(403, "账号已停用，请联系管理员");
        }
        return user;
    }

    private String readString(Map<String, Object> params, String... keys) {
        for (String key : keys) {
            Object value = params.get(key);
            if (value instanceof String && StringUtils.hasText((String) value)) {
                return ((String) value).trim();
            }
        }
        return null;
    }
}
