package com.ecommerce.controller;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/debug")
public class DebugController {

    private final PasswordEncoder encoder;

    public DebugController(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    @GetMapping("/encode/{raw}")
    public String encode(@PathVariable String raw) {
        return encoder.encode(raw);
    }
}
