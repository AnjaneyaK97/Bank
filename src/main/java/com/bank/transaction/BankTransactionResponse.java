package com.bank.transaction;

import java.math.BigDecimal;
import java.time.Instant;

public record BankTransactionResponse(
        Long id,
        Long accountId,
        Long relatedAccountId,
        TransactionType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        Instant createdAt) {
}
