package com.kqm.publishing.module.auth.service;

import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.HmacUtil;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RefreshTokenStoreService {
    public record StoredRefreshSession(
        String userId,
        String email,
        String realm,
        String deviceId,
        String familyId,
        Instant expiresAt
    ) {}

    private final StringRedisTemplate redis;
    private final AppProperties properties;
    private final Map<String, StoredRefreshSession> localTokens = new ConcurrentHashMap<>();
    private final Map<String, String> revokedFamilies = new ConcurrentHashMap<>();

    public RefreshTokenStoreService(ObjectProvider<StringRedisTemplate> redisProvider, AppProperties properties) {
        this.redis = redisProvider.getIfAvailable();
        this.properties = properties;
    }

    public String issueRefreshToken(String userId, String email, String realm, String deviceId, String familyId) {
        String rawToken = UUID.randomUUID() + "." + UUID.randomUUID();
        String tokenHash = HmacUtil.sha256Hex(rawToken);
        long ttl = properties.security().refreshTokenTtlSeconds();
        String effectiveFamily = (familyId == null || familyId.isBlank()) ? UUID.randomUUID().toString() : familyId;

        if (redis != null) {
            try {
                String value = String.join("|", userId, email, realm, deviceId == null ? "" : deviceId, effectiveFamily);
                redis.opsForValue().set("rt:" + tokenHash, value, Duration.ofSeconds(ttl));
                redis.opsForSet().add("rtfam:" + effectiveFamily, tokenHash);
                redis.expire("rtfam:" + effectiveFamily, Duration.ofSeconds(ttl));
                return rawToken;
            } catch (Exception ignored) {}
        }

        localTokens.put(tokenHash, new StoredRefreshSession(
            userId, email, realm, deviceId, effectiveFamily, Instant.now().plusSeconds(ttl)
        ));
        return rawToken;
    }

    public StoredRefreshSession rotateAndConsume(String rawToken) {
        String tokenHash = HmacUtil.sha256Hex(rawToken);

        if (redis != null) {
            try {
                String val = redis.opsForValue().getAndDelete("rt:" + tokenHash);
                if (val == null) {
                    throw AppException.unauthorized("INVALID_REFRESH_TOKEN", "Refresh session expired or revoked.");
                }
                String[] parts = val.split("\\|", -1);
                String familyId = parts[4];
                if (Boolean.TRUE.equals(redis.hasKey("rtrevoked:" + familyId))) {
                    throw AppException.unauthorized("SESSION_REVOKED", "Device or session has been revoked.");
                }
                return new StoredRefreshSession(
                    parts[0], parts[1], parts[2], parts[3], familyId,
                    Instant.now().plusSeconds(properties.security().refreshTokenTtlSeconds())
                );
            } catch (AppException ex) {
                throw ex;
            } catch (Exception ignored) {}
        }

        StoredRefreshSession session = localTokens.remove(tokenHash);
        if (session == null || session.expiresAt().isBefore(Instant.now())) {
            throw AppException.unauthorized("INVALID_REFRESH_TOKEN", "Refresh session expired or revoked.");
        }
        if (revokedFamilies.containsKey(session.familyId())) {
            throw AppException.unauthorized("SESSION_REVOKED", "Device or session has been revoked.");
        }
        return session;
    }

    public void revokeFamily(String familyId) {
        if (familyId == null || familyId.isBlank()) return;
        if (redis != null) {
            try {
                var hashes = redis.opsForSet().members("rtfam:" + familyId);
                if (hashes != null) {
                    for (String h : hashes) {
                        redis.delete("rt:" + h);
                    }
                }
                redis.delete("rtfam:" + familyId);
                redis.opsForValue().set("rtrevoked:" + familyId, "1",
                    Duration.ofSeconds(properties.security().refreshTokenTtlSeconds()));
                return;
            } catch (Exception ignored) {}
        }
        revokedFamilies.put(familyId, "1");
        localTokens.entrySet().removeIf(e -> familyId.equals(e.getValue().familyId()));
    }
}
