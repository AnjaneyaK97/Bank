package com.bank.account;

import jakarta.validation.constraints.NotNull;

public record AccountUpdateRequest(@NotNull AccountType accountType) {
}
