package com.mohan.synbank.dto;

import com.mohan.synbank.entity.Account;

import java.math.BigDecimal;
import java.util.UUID;

// Outgoing shape for an account. We never return the JPA entity directly —
// that couples the DB schema to the API and can leak fields you didn't intend.
public record AccountResponse(
        UUID id,
        String accountNumber,
        String ownerName,
        String accountType,
        BigDecimal balance,
        String status
) {
    // Convenience mapper: entity -> response
    public static AccountResponse from(Account a) {
        return new AccountResponse(
                a.getId(),
                a.getAccountNumber(),
                a.getOwnerName(),
                a.getAccountType(),
                a.getBalance(),
                a.getStatus()
        );
    }
}
