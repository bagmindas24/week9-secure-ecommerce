package com.ecommerce.controller;

import com.ecommerce.model.dto.JwtResponse;
import com.ecommerce.model.dto.LoginRequest;
import com.ecommerce.model.entity.User;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.security.jwt.JwtTokenProvider;
import com.ecommerce.security.jwt.TokenBlacklistService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final StringRedisTemplate redisTemplate;
    private final TokenBlacklistService tokenBlacklistService;

    // LOGIN (Access + Refresh)
    @PostMapping("/login")
    public JwtResponse login(@Valid @RequestBody LoginRequest request) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<String> roles = authentication.getAuthorities()
                .stream()
                .map(auth -> auth.getAuthority())
                .toList();

        String accessToken = jwtTokenProvider.createAccessToken(
                authentication,
                user.getTenantId()
        );

        String refreshToken = jwtTokenProvider.createRefreshToken(
                authentication,
                user.getTenantId()
        );

        // Store refresh token in Redis
        redisTemplate.opsForValue().set(
                refreshToken,
                authentication.getName(),
                Duration.ofDays(7)
        );

        return new JwtResponse(accessToken, refreshToken, "Bearer");
    }

    // REFRESH TOKEN (ROTATION)
    @PostMapping("/refresh")
    public JwtResponse refresh(@RequestBody String refreshToken) {

        if (!Boolean.TRUE.equals(redisTemplate.hasKey(refreshToken))) {
            throw new RuntimeException("Invalid refresh token");
        }

        String username = jwtTokenProvider.getUsername(refreshToken);
        String tenantId = jwtTokenProvider.getTenantId(refreshToken);

        Authentication authentication = jwtTokenProvider.getAuthentication(refreshToken);

        // Delete old refresh token (rotation)
        redisTemplate.delete(refreshToken);

        String newAccess = jwtTokenProvider.createAccessToken(authentication, tenantId);
        String newRefresh = jwtTokenProvider.createRefreshToken(authentication, tenantId);

        redisTemplate.opsForValue().set(
                newRefresh,
                username,
                Duration.ofDays(7)
        );

        return new JwtResponse(newAccess, newRefresh, "Bearer");
    }

    // LOGOUT (Blacklist access token)
    @PostMapping("/logout")
    public void logout(HttpServletRequest request) {

        String token = request.getHeader("Authorization").substring(7);

        long expiry = jwtTokenProvider.getExpirationDate(token).getTime()
                - System.currentTimeMillis();

        tokenBlacklistService.blacklistToken(token, expiry);
    }
}