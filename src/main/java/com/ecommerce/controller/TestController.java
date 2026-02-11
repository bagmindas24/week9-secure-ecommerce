package com.ecommerce.controller;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {

    @GetMapping("/api/test/hello")
    public String hello() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return "Auth: " + auth;
    }
}