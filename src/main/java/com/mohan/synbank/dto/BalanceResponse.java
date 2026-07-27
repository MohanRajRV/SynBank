package com.mohan.synbank.dto;

import java.math.BigDecimal;
import java.util.UUID;


public record BalanceResponse(
        UUID accountId,
        BigDecimal storedBalance,
        BigDecimal ledgerBalance,
        boolean matches
) {}
