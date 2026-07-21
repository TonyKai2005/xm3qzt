package com.xm3qzt.service.impl;

import com.xm3qzt.common.BusinessException;
import com.xm3qzt.service.SmsCodeService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.regex.Pattern;

@Service
public class SmsCodeServiceImpl implements SmsCodeService {

    private static final String CODE_PREFIX = "auth:sms:code:";
    private static final String COOLDOWN_PREFIX = "auth:sms:cooldown:";
    private static final String HOURLY_PREFIX = "auth:sms:hourly:";
    private static final String ATTEMPTS_PREFIX = "auth:sms:attempts:";
    private static final Pattern MOBILE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final DefaultRedisScript<Long> STORE_CODE = new DefaultRedisScript<>(
            "if redis.call('exists', KEYS[1]) == 1 then return 0 end "
                    + "local sent = tonumber(redis.call('get', KEYS[2]) or '0') "
                    + "if sent >= tonumber(ARGV[1]) then return -1 end "
                    + "redis.call('psetex', KEYS[3], ARGV[2], ARGV[3]) "
                    + "redis.call('psetex', KEYS[1], ARGV[4], '1') "
                    + "if sent == 0 then redis.call('psetex', KEYS[2], ARGV[5], '1') "
                    + "else redis.call('incr', KEYS[2]) end "
                    + "redis.call('del', KEYS[4]) return 1",
            Long.class);

    private static final DefaultRedisScript<Long> CONSUME_CODE = new DefaultRedisScript<>(
            "local actual = redis.call('get', KEYS[1]) "
                    + "if not actual then redis.call('del', KEYS[2]) return -1 end "
                    + "if actual == ARGV[1] then redis.call('del', KEYS[1]) redis.call('del', KEYS[2]) return 1 end "
                    + "local attempts = redis.call('incr', KEYS[2]) "
                    + "if attempts == 1 then local ttl = redis.call('pttl', KEYS[1]) "
                    + "if ttl > 0 then redis.call('pexpire', KEYS[2], ttl) end end "
                    + "if attempts >= tonumber(ARGV[2]) then redis.call('del', KEYS[1]) redis.call('del', KEYS[2]) return -2 end "
                    + "return 0",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    public SmsCodeServiceImpl(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void sendCode(String phone) {
        String normalized = normalizePhone(phone);
        String code = randomCode();
        String slot = "{" + normalized + "}";
        Long result = redisTemplate.execute(
                STORE_CODE,
                Arrays.asList(COOLDOWN_PREFIX + slot, HOURLY_PREFIX + slot,
                        CODE_PREFIX + slot, ATTEMPTS_PREFIX + slot),
                "5",
                String.valueOf(Duration.ofMinutes(5).toMillis()),
                code,
                String.valueOf(Duration.ofSeconds(60).toMillis()),
                String.valueOf(Duration.ofHours(1).toMillis()));
        if (Long.valueOf(0L).equals(result)) {
            throw new BusinessException(429, "请稍后再获取验证码");
        }
        if (Long.valueOf(-1L).equals(result)) {
            throw new BusinessException(429, "获取验证码次数过多，请稍后再试");
        }
        if (!Long.valueOf(1L).equals(result)) {
            throw new BusinessException(503, "验证码服务暂时不可用，请稍后重试");
        }
    }

    @Override
    public boolean consumeCode(String phone, String code) {
        if (!isValidPhone(phone) || code == null || !code.matches("\\d{6}")) {
            return false;
        }
        String slot = "{" + phone.trim() + "}";
        Long result = redisTemplate.execute(
                CONSUME_CODE,
                Arrays.asList(CODE_PREFIX + slot, ATTEMPTS_PREFIX + slot),
                code,
                "5");
        return Long.valueOf(1L).equals(result);
    }

    @Override
    public boolean isValidPhone(String phone) {
        return phone != null && MOBILE_PATTERN.matcher(phone.trim()).matches();
    }

    private String normalizePhone(String phone) {
        if (!isValidPhone(phone)) {
            throw new BusinessException(400, "手机号格式不正确");
        }
        return phone.trim();
    }

    private String randomCode() {
        StringBuilder value = new StringBuilder(6);
        for (int index = 0; index < 6; index++) {
            value.append(RANDOM.nextInt(10));
        }
        return value.toString();
    }
}
