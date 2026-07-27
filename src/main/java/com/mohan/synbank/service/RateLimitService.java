package com.mohan.synbank.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

// Fixed-window rate limiter. Each key counts requests in the current window;
// the first request starts the TTL, and the key clears itself when it expires.
@Service
public class RateLimitService {

    private final RedisTemplate<String, String> redisTemplate;

    public RateLimitService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public boolean isAllowed(String key, int limit, Duration window) {
        // INCR is atomic, so concurrent requests can't miscount.
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, window);
        }
        return count != null && count <= limit;
    }

    public long remaining(String key, int limit) {
        String value = redisTemplate.opsForValue().get(key);
        long used = (value == null) ? 0 : Long.parseLong(value);
        return Math.max(limit - used, 0);
    }
}
