package com.kqm.publishing.common.security;

import com.kqm.publishing.common.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class JwtService {
    private final SecretKey signingKey;
    private final long accessTtlSeconds;

    public JwtService(AppProperties properties) {
        byte[] secretBytes = properties.security().jwtSecret().getBytes(StandardCharsets.UTF_8);
        this.signingKey = Keys.hmacShaKeyFor(secretBytes);
        this.accessTtlSeconds = properties.security().accessTokenTtlSeconds();
    }

    public String issueCustomerAccessToken(String userId, String email, String deviceId) {
        Instant now = Instant.now();
        return Jwts.builder()
            .subject(userId)
            .claim("realm", "CUSTOMER")
            .claim("email", email)
            .claim("deviceId", deviceId == null ? "" : deviceId)
            .claim("authorities", List.of("ROLE_CUSTOMER"))
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(accessTtlSeconds)))
            .signWith(signingKey)
            .compact();
    }

    public String issueAdminAccessToken(String adminId, String email, Collection<String> authorities) {
        Instant now = Instant.now();
        return Jwts.builder()
            .subject(adminId)
            .claim("realm", "ADMIN")
            .claim("email", email)
            .claim("authorities", authorities)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(accessTtlSeconds)))
            .signWith(signingKey)
            .compact();
    }

    public String issueAdminMfaChallengeToken(String adminId, String email) {
        Instant now = Instant.now();
        return Jwts.builder()
            .subject(adminId)
            .claims(Map.of("realm", "ADMIN_MFA_PENDING", "email", email))
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(300)))
            .signWith(signingKey)
            .compact();
    }

    public Claims parseAndVerify(String token) {
        return Jwts.parser()
            .verifyWith(signingKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }
}
