package com.mohan.synbank.service;

import com.mohan.synbank.dto.AccountResponse;
import com.mohan.synbank.dto.BalanceResponse;
import com.mohan.synbank.dto.CreateAccountRequest;
import com.mohan.synbank.entity.Account;
import com.mohan.synbank.repository.AccountRepository;
import com.mohan.synbank.repository.LedgerEntryRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final BalanceCacheService balanceCache;

    public AccountService(AccountRepository accountRepository,
                          LedgerEntryRepository ledgerEntryRepository,
                          BalanceCacheService balanceCache) {
        this.accountRepository = accountRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.balanceCache = balanceCache;
    }

    public AccountResponse createAccount(CreateAccountRequest request, UUID userId) {
        Account account = Account.builder()
                .userId(userId)
                .accountNumber(generateAccountNumber())
                .ownerName(request.ownerName())
                .accountType(request.accountType())
                .balance(BigDecimal.ZERO)
                .status("ACTIVE")
                .overdraftLimit(BigDecimal.ZERO)
                .build();

        return AccountResponse.from(accountRepository.save(account));
    }

    public AccountResponse getAccount(UUID id, UUID userId) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found: " + id));
        checkOwnership(account, userId);
        return AccountResponse.from(account);
    }

    public BalanceResponse getBalance(UUID id, UUID userId) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found: " + id));
        checkOwnership(account, userId);

        BigDecimal stored = account.getBalance();

        BigDecimal ledger = balanceCache.getCachedLedgerBalance(id);
        if (ledger == null) {
            ledger = ledgerEntryRepository.computeBalance(id);
            balanceCache.cacheLedgerBalance(id, ledger);
        }

        boolean matches = stored.compareTo(ledger) == 0;
        return new BalanceResponse(id, stored, ledger, matches);
    }

    private void checkOwnership(Account account, UUID userId) {
        if (!userId.equals(account.getUserId())) {
            throw new RuntimeException("Access denied: you don't own this account");
        }
    }

    private String generateAccountNumber() {
        long n = ThreadLocalRandom.current().nextLong(100_000_000_000L, 999_999_999_999L);
        return "ACC-" + n;
    }
}
