package com.colegio.util;

import com.colegio.model.AuthUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

/** Genera y valida los tokens JWT de sesión. */
public final class JwtUtil {

    private static final Key KEY = Keys.hmacShaKeyFor(
            Config.get("jwt.secret", "colegio-secreto-jwt-cambiar-en-produccion-2026")
                    .getBytes(StandardCharsets.UTF_8));

    private JwtUtil() {
    }

    public static String create(long userId, String username, String rol) {
        long ahora = System.currentTimeMillis();
        long duracion = Config.getInt("jwt.horas", 8) * 3600L * 1000L;
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("username", username)
                .claim("rol", rol)
                .setIssuedAt(new Date(ahora))
                .setExpiration(new Date(ahora + duracion))
                .signWith(KEY, SignatureAlgorithm.HS256)
                .compact();
    }

    /** Lanza JwtException si el token es inválido o expiró. */
    public static AuthUser parse(String token) throws JwtException {
        Claims claims = Jwts.parserBuilder().setSigningKey(KEY).build()
                .parseClaimsJws(token).getBody();
        return new AuthUser(Long.parseLong(claims.getSubject()),
                claims.get("username", String.class),
                claims.get("rol", String.class));
    }
}
