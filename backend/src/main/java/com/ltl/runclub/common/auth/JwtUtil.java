package com.ltl.runclub.common.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/**
 * JWT 工具（轻量方案：自定义拦截器 + 权限注解，未引入完整 Spring Security 认证）
 */
@Slf4j
@Component
public class JwtUtil {

    @Value("${runclub.jwt.secret}")
    private String secret;

    @Value("${runclub.jwt.expire-seconds:7200}")
    private long expireSeconds;

    private SecretKey key;

    @PostConstruct
    public void init() {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** 生成令牌，claims 里放 userId / username / roles / tokenVersion */
    public String generateToken(Long userId, String username, Map<String, Object> extra) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + expireSeconds * 1000);
        var builder = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .issuedAt(now)
                .expiration(exp);
        if (extra != null) {
            extra.forEach(builder::claim);
        }
        return builder.signWith(key).compact();
    }

    /** 解析令牌，失败抛异常 */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }
}
