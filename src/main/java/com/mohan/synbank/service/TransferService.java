package com.mohan.synbank.service;

import com.mohan.synbank.dto.*;
import com.mohan.synbank.entity.Account;
import com.mohan.synbank.entity.LedgerEntry;
import com.mohan.synbank.entity.Transaction;
import com.mohan.synbank.repository.AccountRepository;
import com.mohan.synbank.repository.LedgerEntryRepository;
import com.mohan.synbank.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final TransactionRepository transactionRepository;
    private final BalanceCacheService balanceCache;

    public TransferService(AccountRepository accountRepository,
                           LedgerEntryRepository ledgerEntryRepository,
                           TransactionRepository transactionRepository,
                           BalanceCacheService balanceCache) {
        this.accountRepository = accountRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.transactionRepository = transactionRepository;
        this.balanceCache = balanceCache;
    }

    @Transactional
    public TransferResponse transfer(TransferRequest request, UUID userId) {

        if (request.fromAccountNumber().equals(request.toAccountNumber())) {
            throw new RuntimeException("Cannot transfer to the same account");
        }

        BigDecimal amount = request.amount();

        Account from = accountRepository.findByAccountNumberForUpdate(request.fromAccountNumber())
                .orElseThrow(() -> new RuntimeException("From account not found"));
        Account to = accountRepository.findByAccountNumberForUpdate(request.toAccountNumber())
                .orElseThrow(() -> new RuntimeException("To account not found"));

        // Only the sender needs to be the logged-in user.
        checkOwnership(from, userId);

        if (!"ACTIVE".equals(from.getStatus()) || !"ACTIVE".equals(to.getStatus())) {
            throw new RuntimeException("Both accounts must be ACTIVE");
        }

        BigDecimal available = from.getBalance().add(from.getOverdraftLimit());
        if (available.compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient funds");
        }

        Transaction txn = transactionRepository.save(Transaction.builder()
                .fromAccountId(from.getId())
                .toAccountId(to.getId())
                .amount(amount)
                .type("TRANSFER")
                .status("COMPLETED")
                .remarks(request.remarks())
                .build());

        ledgerEntryRepository.save(LedgerEntry.builder()
                .transactionId(txn.getId())
                .accountId(from.getId())
                .debit(amount)
                .credit(BigDecimal.ZERO)
                .entryType("DEBIT")
                .description("Transfer to " + to.getAccountNumber())
                .build());

        ledgerEntryRepository.save(LedgerEntry.builder()
                .transactionId(txn.getId())
                .accountId(to.getId())
                .debit(BigDecimal.ZERO)
                .credit(amount)
                .entryType("CREDIT")
                .description("Transfer from " + from.getAccountNumber())
                .build());

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));
        accountRepository.save(from);
        accountRepository.save(to);

        balanceCache.invalidate(from.getId());
        balanceCache.invalidate(to.getId());

        return new TransferResponse(
                txn.getId(), txn.getStatus(),
                from.getId(), from.getBalance(),
                to.getId(), to.getBalance()
        );
    }

    @Transactional
    public TransferResponse deposit(DepositRequest request, UUID userId) {
        BigDecimal amount = request.amount();

        Account account = accountRepository.findByAccountNumberForUpdate(request.accountNumber())
                .orElseThrow(() -> new RuntimeException("Account not found"));
        checkOwnership(account, userId);

        if (!"ACTIVE".equals(account.getStatus())) {
            throw new RuntimeException("Account must be ACTIVE");
        }

        Transaction txn = transactionRepository.save(Transaction.builder()
                .toAccountId(account.getId())
                .amount(amount)
                .type("DEPOSIT")
                .status("COMPLETED")
                .remarks(request.remarks())
                .build());

        ledgerEntryRepository.save(LedgerEntry.builder()
                .transactionId(txn.getId())
                .accountId(account.getId())
                .debit(BigDecimal.ZERO)
                .credit(amount)
                .entryType("CREDIT")
                .description("Deposit")
                .build());

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);
        balanceCache.invalidate(account.getId());

        return new TransferResponse(
                txn.getId(), txn.getStatus(),
                null, null,
                account.getId(), account.getBalance()
        );
    }

    @Transactional
    public TransferResponse withdraw(WithdrawRequest request, UUID userId) {
        BigDecimal amount = request.amount();

        Account account = accountRepository.findByAccountNumberForUpdate(request.accountNumber())
                .orElseThrow(() -> new RuntimeException("Account not found"));
        checkOwnership(account, userId);

        if (!"ACTIVE".equals(account.getStatus())) {
            throw new RuntimeException("Account must be ACTIVE");
        }

        BigDecimal available = account.getBalance().add(account.getOverdraftLimit());
        if (available.compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient funds");
        }

        Transaction txn = transactionRepository.save(Transaction.builder()
                .fromAccountId(account.getId())
                .amount(amount)
                .type("WITHDRAWAL")
                .status("COMPLETED")
                .remarks(request.remarks())
                .build());

        ledgerEntryRepository.save(LedgerEntry.builder()
                .transactionId(txn.getId())
                .accountId(account.getId())
                .debit(amount)
                .credit(BigDecimal.ZERO)
                .entryType("DEBIT")
                .description("Withdrawal")
                .build());

        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);
        balanceCache.invalidate(account.getId());

        return new TransferResponse(
                txn.getId(), txn.getStatus(),
                account.getId(), account.getBalance(),
                null, null
        );
    }

    private void checkOwnership(Account account, UUID userId) {
        if (!userId.equals(account.getUserId())) {
            throw new RuntimeException("Access denied: you don't own this account");
        }
    }
}
