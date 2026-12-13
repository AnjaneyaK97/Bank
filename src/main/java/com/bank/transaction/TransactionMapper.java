package com.bank.transaction;

import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {
    public BankTransactionResponse toResponse(BankTransaction transaction) {
        return new BankTransactionResponse(
                transaction.getId(),
                transaction.getAccount().getId(),
                transaction.getRelatedAccount() == null
                        ? null : transaction.getRelatedAccount().getId(),
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getBalanceAfter(),
                transaction.getCreatedAt());
    }
}
