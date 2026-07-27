package com.mohan.synbank.repository;

import com.mohan.synbank.entity.Transaction;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {


    @Query("SELECT t FROM Transaction t " +
           "WHERE t.fromAccountId = :accountId OR t.toAccountId = :accountId " +
           "ORDER BY t.createdAt DESC")
    List<Transaction> findByAccountId(@Param("accountId") UUID accountId);


    @Query("SELECT t FROM Transaction t " +
           "WHERE t.fromAccountId = :accountId OR t.toAccountId = :accountId " +
           "ORDER BY t.createdAt DESC")
    List<Transaction> findFirstPage(@Param("accountId") UUID accountId, Limit limit);


    @Query("SELECT t FROM Transaction t " +
           "WHERE (t.fromAccountId = :accountId OR t.toAccountId = :accountId) " +
           "AND t.createdAt < :cursor " +
           "ORDER BY t.createdAt DESC")
    List<Transaction> findNextPage(@Param("accountId") UUID accountId,
                                   @Param("cursor") Instant cursor,
                                   Limit limit);
}
