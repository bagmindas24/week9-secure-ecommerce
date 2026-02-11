package com.ecommerce.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class JwtTokenProvider {

    @Value("${app.security.jwt.secret}")
    private String secret;

    @Value("${app.security.jwt.access-token-expiration}")
    private long accessTokenValidity;

    @Value("${app.security.jwt.refresh-token-expiration}")
    private long refreshTokenValidity;

    private SecretKey secretKey;

    @PostConstruct
    public void init() {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes());
    }

    // CREATE ACCESS TOKEN
    public String createAccessToken(Authentication authentication, String tenantId) {

        String authorities = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));

        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessTokenValidity);

        return Jwts.builder()
                .subject(authentication.getName())
                .claim("auth", authorities)
                .claim("tenantId", tenantId)
                .claim("type", "access")
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    // CREATE REFRESH TOKEN
    public String createRefreshToken(Authentication authentication, String tenantId) {

        Date now = new Date();
        Date expiry = new Date(now.getTime() + refreshTokenValidity);

        return Jwts.builder()
                .subject(authentication.getName())
                .claim("tenantId", tenantId)
                .claim("type", "refresh")
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    // VALIDATE TOKEN
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    // GET AUTHENTICATION FROM TOKEN
    public Authentication getAuthentication(String token) {

        Claims claims = getClaims(token);

        String roles = claims.get("auth", String.class);

        Collection<SimpleGrantedAuthority> authorities =
                List.of(roles.split(","))
                        .stream()
                        .map(SimpleGrantedAuthority::new)
                        .collect(Collectors.toList());

        return new UsernamePasswordAuthenticationToken(
                claims.getSubject(),
                token,
                authorities
        );
    }

    // GET USERNAME
    public String getUsername(String token) {
        return getClaims(token).getSubject();
    }

    // GET TENANT
    public String getTenantId(String token) {
        return getClaims(token).get("tenantId", String.class);
    }

    // GET EXPIRATION
    public Date getExpirationDate(String token) {
        return getClaims(token).getExpiration();
    }

    // COMMON CLAIM PARSER
    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}