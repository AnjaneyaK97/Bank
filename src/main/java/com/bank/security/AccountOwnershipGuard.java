package com.bank.security;

import com.bank.account.AccountRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AccountOwnershipGuard {
    private final AccountRepository accounts;

    public AccountOwnershipGuard(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public void requireCustomerAccess(Long customerId) {
        BankPrincipal principal = principal();
        if (principal.role() != Role.ADMIN
                && (principal.customerId() == null || !principal.customerId().equals(customerId))) {
            throw new AccessDeniedException("Customer resource is outside the authenticated user's scope");
        }
    }

    public void requireAccountAccess(Long accountId) {
        BankPrincipal principal = principal();
        if (principal.role() != Role.ADMIN
                && (principal.customerId() == null
                || !accounts.existsByIdAndCustomer_Id(accountId, principal.customerId()))) {
            throw new AccessDeniedException("Account is outside the authenticated user's scope");
        }
    }

    private BankPrincipal principal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof BankPrincipal principal)) {
            throw new AccessDeniedException("Authenticated account could not be resolved");
        }
        return principal;
    }
}
