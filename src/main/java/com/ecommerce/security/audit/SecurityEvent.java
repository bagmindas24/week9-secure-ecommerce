package com.ecommerce.security.audit;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class SecurityEvent {

    private String username;
    private String tenantId;
    private String action;
    private String endpoint;
    private LocalDateTime timestamp;
}