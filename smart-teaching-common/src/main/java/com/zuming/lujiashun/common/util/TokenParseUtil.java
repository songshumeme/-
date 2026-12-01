package com.zuming.lujiashun.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/**
 * JWT 工具类 — 生成与解析 Token
 */
@Slf4j
public class TokenParseUtil {

    /** 默认过期时间：24 小时 */
    private static final long DEFAULT_EXPIRE = 24 * 60 * 60 * 1000L;

    /**
     * 生成 JWT Token
     *
     * @param secret    签名密钥（至少 256bit）
     * @param subject   主题（通常为用户ID）
     * @param claims    自定义声明
     * @param expireMs  过期毫秒数（null 则默认 24h）
     * @return JWT 字符串
     */
    public static String generate(String secret, String subject, Map<String, Object> claims, Long expireMs) {
        long expire = (expireMs != null && expireMs > 0) ? expireMs : DEFAULT_EXPIRE;
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));

        return Jwts.builder()
                .subject(subject)
                .claims(claims)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expire))
                .signWith(key)
                .compact();
    }

    /**
     * 生成 JWT Token（使用默认过期时间 24h）
     */
    public static String generate(String secret, String subject, Map<String, Object> claims) {
        return generate(secret, subject, claims, null);
    }

    /**
     * 解析 JWT Token
     *
     * @param secret 签名密钥
     * @param token  JWT 字符串
     * @return Claims（解析失败返回 null）
     */
    public static Claims parse(String secret, String token) {
        try {
            SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            return Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            log.warn("JWT 解析失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 判断 Token 是否已过期
     */
    public static boolean isExpired(String secret, String token) {
        Claims claims = parse(secret, token);
        if (claims == null) return true;
        return claims.getExpiration().before(new Date());
    }

    /**
     * 从 Token 中获取用户ID（subject）
     */
    public static String getUserId(String secret, String token) {
        Claims claims = parse(secret, token);
        return claims != null ? claims.getSubject() : null;
    }
}
