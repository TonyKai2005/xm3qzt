package com.xm3qzt.controller;

import com.xm3qzt.common.R;
import com.xm3qzt.dto.auth.LoginRequest;
import com.xm3qzt.dto.auth.LoginResponse;
import com.xm3qzt.entity.User;
import com.xm3qzt.security.JwtTokenProvider;
import com.xm3qzt.service.SmsCodeService;
import com.xm3qzt.service.auth.LoginStrategy;
import com.xm3qzt.service.auth.LoginStrategyFactory;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth/portal")
public class AuthController {

    private final LoginStrategyFactory strategyFactory;
    private final SmsCodeService smsCodeService;
    private final JwtTokenProvider tokenProvider;

    public AuthController(
            LoginStrategyFactory strategyFactory,
            SmsCodeService smsCodeService,
            JwtTokenProvider tokenProvider) {
        this.strategyFactory = strategyFactory;
        this.smsCodeService = smsCodeService;
        this.tokenProvider = tokenProvider;
    }

    @PostMapping("/login")
    public R<LoginResponse> login(@RequestBody(required = false) LoginRequest request) {
        String loginType = request == null ? null : request.getLoginType();
        Map<String, Object> params = request == null
                ? Collections.<String, Object>emptyMap()
                : request.effectiveParams();
        LoginStrategy strategy = strategyFactory.getStrategy(loginType);
        User user = strategy.authenticate(params);
        return R.ok("登录成功", new LoginResponse(
                user.getId(), tokenProvider.generate(user), user.getRole()));
    }

    @PostMapping({"/sendcode", "/send_code"})
    public R<Void> sendCode(@RequestBody(required = false) Map<String, String> payload) {
        String phone = payload == null ? null : payload.get("phone");
        smsCodeService.sendCode(phone);
        return R.ok("验证码已发送", null);
    }

    @DeleteMapping("/logout")
    public R<Void> logout() {
        return R.ok("退出登录成功", null);
    }
}
