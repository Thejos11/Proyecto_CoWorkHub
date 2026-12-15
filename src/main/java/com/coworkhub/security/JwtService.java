package com.coworkhub.security;

import com.coworkhub.config.JwtProperties;
import com.coworkhub.domain.UserAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationSeconds;
    private final Clock clock;

    public JwtService(JwtProperties properties, Clock clock) {
        if (properties.getSecret() == null || properties.getSecret().length() < 32) {
            throw new IllegalStateException("app.jwt.secret debe tener al menos 32 caracteres");
        }
        this.key = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
        this.expirationSeconds = properties.getExpirationMinutes() * 60;
        this.clock = clock;
    }

    public String generateToken(UserAccount account) {
        Instant now = Instant.now(clock);
        JwtBuilder builder = Jwts.builder()
                .subject(account.getUsername())
                .claim("role", account.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(expirationSeconds)));
        if (account.getMember() != null) {
            builder.claim("memberId", account.getMember().getId());
        }
        return builder.signWith(key).compact();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractUsername(String token) {
        return parse(token).getSubject();
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }
}
