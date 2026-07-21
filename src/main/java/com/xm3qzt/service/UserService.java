package com.xm3qzt.service;

import com.xm3qzt.entity.User;

public interface UserService {
    User findById(Long userId);

    User findByPhone(String phone);

    User findByEmail(String email);
}
