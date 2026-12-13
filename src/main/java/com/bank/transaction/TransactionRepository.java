package com.bank.transaction;

import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<BankTransaction, Long> {
    boolean existsByAccount_Id(Long accountId);

    @Query("""
            select t from BankTransaction t
            where t.account.id = :accountId
              and (:from is null or t.createdAt >= :from)
              and (:to is null or t.createdAt <= :to)
              and (:type is null or t.transactionType = :type)
            """)
    Page<BankTransaction> findStatement(
            @Param("accountId") Long accountId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("type") TransactionType type,
            Pageable pageable);
}
