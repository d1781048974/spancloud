package com.clouddrive.cloudspan.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtUtil {

    // 密钥（实际项目放配置文件里）
    private static final SecretKey KEY = Keys.hmacShaKeyFor(
            "cloudspan-secret-key-must-be-at-least-256-bits-long!!".getBytes()
    );

    // 有效期：7天
    private static final long EXPIRE = 1000L * 60 * 60 * 24 * 7;

    /**
     * 生成 JWT 令牌
     */
    public String generateToken(Long userId, String username) {
        return Jwts.builder()
                .subject(userId.toString()) //属于谁
                .claim("username", username) //jwt令牌里放入username
                .issuedAt(new Date()) //签发时间
                .expiration(new Date(System.currentTimeMillis() + EXPIRE)) //过期时间
                .signWith(KEY) //用key进行签名
                .compact(); //生成密钥
    }

    /**
     * 从令牌中解析出用户ID
     */
    public Long getUserIdFromToken(String token) {
        String subject = Jwts.parser()
                .verifyWith(KEY)
                .build()
                .parseSignedClaims(token) //解析验证token
                .getPayload()
                .getSubject();
        return Long.parseLong(subject);
    }

    /**
     * 验证令牌是否有效
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(KEY).build().parseSignedClaims(token);
            return true;
        } catch (JwtException e) {
            return false;
        }
    }
}