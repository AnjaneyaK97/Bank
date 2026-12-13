package com.bank.account;

import jakarta.validation.constraints.NotNull;

public record AccountCreateRequest(
        @NotNull Long customerId,
        @NotNull AccountType accountType) {
}
