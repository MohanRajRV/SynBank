package com.mohan.synbank.repository;

import com.mohan.synbank.entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {

    @Query("SELECT COALESCE(SUM(l.credit), 0) - COALESCE(SUM(l.debit), 0) " +
           "FROM LedgerEntry l WHERE l.accountId = :accountId")
    BigDecimal computeBalance(@Param("accountId") UUID accountId);
}
