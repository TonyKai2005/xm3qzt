package com.xm3qzt;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 企智通 - 企业AI助手 启动类
 */
@SpringBootApplication
@MapperScan("com.xm3qzt.repository")
public class Xm3qztApplication {

    public static void main(String[] args) {
        SpringApplication.run(Xm3qztApplication.class, args);
    }
}
