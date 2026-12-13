package com.bank.security;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        String username,
        Long customerId,
        Role role) {
}
