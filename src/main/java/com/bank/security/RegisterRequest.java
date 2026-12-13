package com.bank.security;

import com.bank.customer.CustomerRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(min = 3, max = 80) String username,
        @NotBlank @Size(min = 12, max = 72) String password,
        @NotNull @Valid CustomerRequest customer) {
}
