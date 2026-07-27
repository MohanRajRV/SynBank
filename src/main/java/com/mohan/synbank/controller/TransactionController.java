package com.mohan.synbank.controller;

import com.mohan.synbank.dto.DepositRequest;
import com.mohan.synbank.dto.TransferRequest;
import com.mohan.synbank.dto.TransferResponse;
import com.mohan.synbank.dto.WithdrawRequest;
import com.mohan.synbank.exception.RateLimitExceededException;
import com.mohan.synbank.service.RateLimitService;
import com.mohan.synbank.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransferService transferService;
    private final RateLimitService rateLimitService;

    private static final int MAX_WRITES = 10;
    private static final Duration WINDOW = Duration.ofHours(1);

    public TransactionController(TransferService transferService,
                                 RateLimitService rateLimitService) {
        this.transferService = transferService;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransferResponse> transfer(@Valid @RequestBody TransferRequest request,
                                                      Authentication auth) {
        UUID userId = (UUID) auth.getPrincipal();
        enforceAccountLimit("transfer", request.fromAccountNumber());
        return ResponseEntity.ok(transferService.transfer(request, userId));
    }

    @PostMapping("/deposit")
    public ResponseEntity<TransferResponse> deposit(@Valid @RequestBody DepositRequest request,
                                                     Authentication auth) {
        UUID userId = (UUID) auth.getPrincipal();
        enforceAccountLimit("deposit", request.accountNumber());
        return ResponseEntity.ok(transferService.deposit(request, userId));
    }

    @PostMapping("/withdraw")
    public ResponseEntity<TransferResponse> withdraw(@Valid @RequestBody WithdrawRequest request,
                                                      Authentication auth) {
        UUID userId = (UUID) auth.getPrincipal();
        enforceAccountLimit("withdraw", request.accountNumber());
        return ResponseEntity.ok(transferService.withdraw(request, userId));
    }

    private void enforceAccountLimit(String operation, String accountNumber) {
        String key = "rate-limit:" + operation + ":" + accountNumber;
        if (!rateLimitService.isAllowed(key, MAX_WRITES, WINDOW)) {
            throw new RateLimitExceededException(
                    "Rate limit exceeded: max " + MAX_WRITES + " " + operation
                    + " operations per hour for account " + accountNumber);
        }
    }
}
