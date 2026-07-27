package com.mohan.synbank.dto;

import com.mohan.synbank.entity.Transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// Outgoing shape for a transaction in the history list.
public record TransactionResponse(
        UUID id,
        UUID fromAccountId,
        UUID toAccountId,
        BigDecimal amount,
        String type,
        String status,
        String remarks,
        Instant createdAt
) {
    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(
                t.getId(),
                t.getFromAccountId(),
                t.getToAccountId(),
                t.getAmount(),
                t.getType(),
                t.getStatus(),
                t.getRemarks(),
                t.getCreatedAt()
        );
    }
}
