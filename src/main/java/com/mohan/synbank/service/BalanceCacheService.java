package com.mohan.synbank.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

// Caches the computed ledger balance in Redis so we don't re-sum the ledger
// on every read. Stored balance and the matches flag are handled elsewhere.
@Service
public class BalanceCacheService {

    private final RedisTemplate<String, String> redisTemplate;
    private static final Duration TTL = Duration.ofMinutes(5);

    public BalanceCacheService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private String key(UUID accountId) {
        return "balance:" + accountId;
    }

    // Returns the cached balance, or null on a miss.
    public BigDecimal getCachedLedgerBalance(UUID accountId) {
        String value = redisTemplate.opsForValue().get(key(accountId));
        return value == null ? null : new BigDecimal(value);
    }

    public void cacheLedgerBalance(UUID accountId, BigDecimal ledgerBalance) {
        redisTemplate.opsForValue().set(key(accountId), ledgerBalance.toPlainString(), TTL);
    }

    // Called after any operation that changes this account's balance.
    public void invalidate(UUID accountId) {
        redisTemplate.delete(key(accountId));
    }
}
