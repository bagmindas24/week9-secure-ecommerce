package com.ecommerce.service;

import com.ecommerce.security.audit.SecurityEvent;
import com.ecommerce.security.multitenancy.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
public class AuditService {

    public void log(SecurityEvent event) {
        log.info(
                "AUDIT | User: {} | Tenant: {} | Action: {} | Endpoint: {} | Time: {}",
                event.getUsername(),
                event.getTenantId(),
                event.getAction(),
                event.getEndpoint(),
                event.getTimestamp()
        );
    }

    public void log(String action, String user, String tenant, String endpoint) {
        log.info(
                "AUDIT | User: {} | Tenant: {} | Action: {} | Endpoint: {} | Time: {}",
                user,
                tenant,
                action,
                endpoint,
                LocalDateTime.now()
        );
    }

    public void log(String action) {

        String username = "SYSTEM";
        String tenant = "UNKNOWN";

        try {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null) {
                username = auth.getName();
            }
        } catch (Exception ignored) {}

        try {
            tenant = TenantContext.getCurrentTenant();
        } catch (Exception ignored) {}

        log.info(
                "AUDIT | User: {} | Tenant: {} | Action: {} | Time: {}",
                username,
                tenant,
                action,
                LocalDateTime.now()
        );
    }
}