package com.xm3qzt.service.auth;

import com.xm3qzt.common.BusinessException;
import com.xm3qzt.entity.User;
import com.xm3qzt.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordLoginStrategyTest {

    @Mock
    private UserService userService;

    private BCryptPasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
    }

    @Test
    void mobileLoginReportsMissingUser() {
        MobilePasswordLoginStrategy strategy =
                new MobilePasswordLoginStrategy(userService, passwordEncoder);
        when(userService.findByPhone("13800138000")).thenReturn(null);

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> strategy.authenticate(params("phone_number", "13800138000", "password", "secret")));

        assertEquals(404, error.getCode());
        assertEquals("用户不存在", error.getMessage());
    }

    @Test
    void mobileLoginReportsWrongPassword() {
        MobilePasswordLoginStrategy strategy =
                new MobilePasswordLoginStrategy(userService, passwordEncoder);
        User user = activeUser(passwordEncoder.encode("correct"));
        when(userService.findByPhone("13800138000")).thenReturn(user);

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> strategy.authenticate(params("phone_number", "13800138000", "password", "wrong")));

        assertEquals(401, error.getCode());
        assertEquals("账号或密码错误", error.getMessage());
    }

    @Test
    void emailLoginAcceptsMatchingBcryptPassword() {
        EmailPasswordLoginStrategy strategy =
                new EmailPasswordLoginStrategy(userService, passwordEncoder);
        User user = activeUser(passwordEncoder.encode("correct"));
        when(userService.findByEmail("user@example.com")).thenReturn(user);

        User result = strategy.authenticate(
                params("email", "user@example.com", "password", "correct"));

        assertSame(user, result);
    }

    private User activeUser(String password) {
        User user = new User();
        user.setStatus(User.STATUS_ACTIVE);
        user.setPassword(password);
        return user;
    }

    private Map<String, Object> params(String key1, String value1, String key2, String value2) {
        Map<String, Object> values = new HashMap<>();
        values.put(key1, value1);
        values.put(key2, value2);
        return values;
    }
}
