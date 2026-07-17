package com.xm3qzt.controller;

import com.xm3qzt.common.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 健康检查 / 系统信息
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public R<Map<String, Object>> health() {
        Map<String, Object> info = new HashMap<>();
        info.put("app", "xm3qzt");
        info.put("description", "企智通 - 企业AI助手");
        info.put("time", LocalDateTime.now());
        info.put("status", "UP");
        return R.ok(info);
    }

}
