package com.ecommerce.security.audit;

import com.ecommerce.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Aspect
@Component
@RequiredArgsConstructor
public class SecurityAuditAspect {

    private final AuditService auditService;

    @Before("execution(* com.ecommerce.service..*(..))")
    public void logServiceCalls(JoinPoint joinPoint) {

        String username = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        String action = joinPoint.getSignature().getName();
        String endpoint = joinPoint.getSignature().toShortString();

        SecurityEvent event = new SecurityEvent(
                username,
                "tenant1",
                action,
                endpoint,
                LocalDateTime.now()
        );

        auditService.log(event);
    }
}