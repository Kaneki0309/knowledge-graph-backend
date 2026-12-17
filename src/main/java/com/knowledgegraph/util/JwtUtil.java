package com.knowledgegraph.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {
    @Value("${jwt.secret}")
    private String secret;
    @Value("${jwt.expiration}")
    private long expiration;   // 单位毫秒，yml 里配 86400000

    // 1. 生成 token（把 username 放进 subject）
    public String generateToken(String username,Long userId){
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        Date now=new Date();
        return Jwts.builder().subject(username).claim("userId", userId).issuedAt(now).expiration(new Date(now.getTime() +expiration)).signWith(key).compact();
    }

    // 2. 从 token 取出 username（解析失败返回 null，由调用方判空）
    public String getUsernameFromToken(String token){
        try {
            SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            Jws<Claims> jws = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token);
            return jws.getPayload().getSubject();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    // 3. 校验 token 是否有效（没过期、签名对）
    public boolean validateToken(String token){
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        try{
            Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token);
            return true;
        }catch (Exception e){
            return false;
        }

    }
    public Long getUserIdFromToken(String token){
        try {
            SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            Jws<Claims> jws = Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
            Number n = jws.getPayload().get("userId", Number.class);
            return n == null ? null : n.longValue();   // 统一转 Long
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

}
