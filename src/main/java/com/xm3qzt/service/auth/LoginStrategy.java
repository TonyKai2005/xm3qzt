package com.xm3qzt.service.auth;

import com.xm3qzt.entity.User;

import java.util.Map;

public interface LoginStrategy {
    String getType();

    User authenticate(Map<String, Object> params);
}
