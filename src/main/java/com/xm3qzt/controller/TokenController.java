package com.xm3qzt.controller;

import com.xm3qzt.common.R;
import com.xm3qzt.security.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/token")
public class TokenController {

    @GetMapping("/check")
    public R<Boolean> check() {
        SecurityUtils.currentUser();
        return R.ok(Boolean.TRUE);
    }
}
