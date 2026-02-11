package com.ecommerce.security.ratelimit;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.jsonwebtoken.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiterRegistry rateLimiterRegistry;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException, java.io.IOException {
        
        String path = request.getRequestURI();

        if (path.startsWith("/api/auth")
                || path.startsWith("/api/users/register")
                || path.startsWith("/api/users/verify")
                || path.startsWith("/oauth2")) {
            filterChain.doFilter(request, response);
            return;
        }

        RateLimiter limiter;

        if (path.contains("/api/auth/login")) {
            String ip = request.getRemoteAddr();
            limiter = rateLimiterRegistry.rateLimiter("loginLimiter", ip);
        } else {
            String user = request.getHeader("Authorization");
            limiter = rateLimiterRegistry.rateLimiter("apiLimiter", user);
        }

        if (!limiter.acquirePermission()) {
            response.setStatus(429);
            response.getWriter().write("Rate limit exceeded");
            return;
        }

        response.setHeader("X-Rate-Limit-Remaining",
                String.valueOf(limiter.getMetrics().getAvailablePermissions()));

        filterChain.doFilter(request, response);
    }
}