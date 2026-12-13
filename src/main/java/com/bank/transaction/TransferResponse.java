package com.bank.transaction;

public record TransferResponse(
        BankTransactionResponse debit,
        BankTransactionResponse credit) {
}
