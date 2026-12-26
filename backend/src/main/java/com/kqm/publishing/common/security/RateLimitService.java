package com.kqm.publishing.common.security;

import com.kqm.publishing.common.exception.AppException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class RateLimitService {
    private final StringRedisTemplate redisTemplate;
    private final Map<String, LocalWindow> localWindows = new ConcurrentHashMap<>();
    private volatile long redisCooldownUntilMs = 0L;

    private record LocalWindow(AtomicInteger count, long expiresAtMs) {}

    public RateLimitService(ObjectProvider<StringRedisTemplate> redisProvider) {
        this.redisTemplate = redisProvider.getIfAvailable();
    }

    public void checkLimit(String key, int maxRequests, Duration window) {
        long now = System.currentTimeMillis();
        if (redisTemplate != null && now >= redisCooldownUntilMs) {
            try {
                String redisKey = "rl:" + key;
                Long count = redisTemplate.opsForValue().increment(redisKey);
                if (count != null && count == 1L) {
                    redisTemplate.expire(redisKey, window);
                }
                if (count != null && count > maxRequests) {
                    throw AppException.tooManyRequests("Too many requests. Please wait before retrying.");
                }
                return;
            } catch (AppException ex) {
                throw ex;
            } catch (Exception ignored) {
                // Cooldown Redis retries for 10 minutes when Redis is not provisioned so requests stay fast
                redisCooldownUntilMs = now + 600_000L;
            }
        }

        localWindows.compute(key, (k, existing) -> {
            if (existing == null || existing.expiresAtMs() < now) {
                return new LocalWindow(new AtomicInteger(1), now + window.toMillis());
            }
            existing.count().incrementAndGet();
            return existing;
        });

        LocalWindow current = localWindows.get(key);
        if (current != null && current.count().get() > maxRequests) {
            throw AppException.tooManyRequests("Too many requests. Please wait before retrying.");
        }
    }
}
