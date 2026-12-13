package com.bank.account;

import com.bank.customer.Customer;
import org.springframework.stereotype.Component;

@Component
public class AccountMapper {
    public Account toEntity(AccountCreateRequest request, Customer customer, String number) {
        Account account = new Account();
        account.setCustomer(customer);
        account.setAccountNumber(number);
        account.setAccountType(request.accountType());
        return account;
    }

    public AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getCustomer().getId(),
                account.getAccountNumber(),
                account.getAccountType(),
                account.getBalance(),
                account.getStatus(),
                account.getCreatedAt());
    }
}
