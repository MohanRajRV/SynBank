package com.mohan.synbank.controller;

import com.mohan.synbank.dto.AccountResponse;
import com.mohan.synbank.dto.BalanceResponse;
import com.mohan.synbank.dto.CreateAccountRequest;
import com.mohan.synbank.dto.PagedResponse;
import com.mohan.synbank.dto.TransactionResponse;
import com.mohan.synbank.entity.Transaction;
import com.mohan.synbank.exception.RateLimitExceededException;
import com.mohan.synbank.repository.TransactionRepository;
import com.mohan.synbank.service.AccountService;
import com.mohan.synbank.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService accountService;
    private final TransactionRepository transactionRepository;
    private final RateLimitService rateLimitService;

    private static final int MAX_READS = 100;
    private static final Duration WINDOW = Duration.ofHours(1);
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    public AccountController(AccountService accountService,
                            TransactionRepository transactionRepository,
                            RateLimitService rateLimitService) {
        this.accountService = accountService;
        this.transactionRepository = transactionRepository;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> create(@Valid @RequestBody CreateAccountRequest request,
                                                   Authentication auth) {
        UUID userId = (UUID) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(accountService.createAccount(request, userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> get(@PathVariable UUID id,
                                               Authentication auth,
                                               HttpServletRequest http) {
        enforceReadLimit(http);
        UUID userId = (UUID) auth.getPrincipal();
        return ResponseEntity.ok(accountService.getAccount(id, userId));
    }

    @GetMapping("/{id}/balance")
    public ResponseEntity<BalanceResponse> balance(@PathVariable UUID id,
                                                   Authentication auth,
                                                   HttpServletRequest http) {
        enforceReadLimit(http);
        UUID userId = (UUID) auth.getPrincipal();
        return ResponseEntity.ok(accountService.getBalance(id, userId));
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<PagedResponse<TransactionResponse>> history(
            @PathVariable UUID id,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int limit,
            Authentication auth,
            HttpServletRequest http) {

        enforceReadLimit(http);
        // Ownership is checked implicitly: the account must belong to this user.
        UUID userId = (UUID) auth.getPrincipal();
        accountService.getAccount(id, userId); // throws if not owned

        int pageSize = limit;
        if (pageSize < 1) pageSize = DEFAULT_PAGE_SIZE;
        if (pageSize > MAX_PAGE_SIZE) pageSize = MAX_PAGE_SIZE;

        Limit fetch = Limit.of(pageSize + 1);

        List<Transaction> rows;
        if (cursor == null || cursor.isBlank()) {
            rows = transactionRepository.findFirstPage(id, fetch);
        } else {
            rows = transactionRepository.findNextPage(id, Instant.parse(cursor), fetch);
        }

        String nextCursor = null;
        if (rows.size() > pageSize) {
            rows = rows.subList(0, pageSize);
            nextCursor = rows.get(rows.size() - 1).getCreatedAt().toString();
        }

        List<TransactionResponse> items = rows.stream()
                .map(TransactionResponse::from)
                .toList();

        return ResponseEntity.ok(PagedResponse.of(items, nextCursor));
    }

    private void enforceReadLimit(HttpServletRequest http) {
        String key = "rate-limit:read:" + clientIp(http);
        if (!rateLimitService.isAllowed(key, MAX_READS, WINDOW)) {
            throw new RateLimitExceededException(
                    "Rate limit exceeded: max " + MAX_READS + " read requests per hour per IP");
        }
    }

    private String clientIp(HttpServletRequest http) {
        String forwarded = http.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return http.getRemoteAddr();
    }
}
