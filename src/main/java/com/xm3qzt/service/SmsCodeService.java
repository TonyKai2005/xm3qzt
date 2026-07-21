package com.xm3qzt.service;

public interface SmsCodeService {
    void sendCode(String phone);

    boolean consumeCode(String phone, String code);

    boolean isValidPhone(String phone);
}
