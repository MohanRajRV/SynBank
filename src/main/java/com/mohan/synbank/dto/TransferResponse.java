package com.mohan.synbank.dto;

import java.math.BigDecimal;
import java.util.UUID;

// Outgoing shape after a successful transfer.
// Returning both balances makes the result easy to verify in Postman.
public record TransferResponse(
        UUID transactionId,
        String status,
        UUID fromAccountId,
        BigDecimal fromBalance,
        UUID toAccountId,
        BigDecimal toBalance
) {}
