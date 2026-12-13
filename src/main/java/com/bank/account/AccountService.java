package com.bank.account;

import com.bank.customer.Customer;
import com.bank.customer.CustomerRepository;
import com.bank.exception.AccountNotFoundException;
import com.bank.exception.CustomerNotFoundException;
import com.bank.exception.ResourceConflictException;
import com.bank.transaction.TransactionRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    private final AccountRepository accounts;
    private final CustomerRepository customers;
    private final TransactionRepository transactions;
    private final AccountMapper mapper;

    public AccountService(
            AccountRepository accounts,
            CustomerRepository customers,
            TransactionRepository transactions,
            AccountMapper mapper) {
        this.accounts = accounts;
        this.customers = customers;
        this.transactions = transactions;
        this.mapper = mapper;
    }

    @Transactional
    public AccountResponse create(AccountCreateRequest request) {
        Customer customer = customers.findById(request.customerId())
                .orElseThrow(() -> new CustomerNotFoundException(request.customerId()));
        String number = "BA" + UUID.randomUUID().toString().replace("-", "");
        return mapper.toResponse(accounts.save(mapper.toEntity(request, customer, number)));
    }

    @Transactional(readOnly = true)
    public AccountResponse get(Long id) {
        return mapper.toResponse(findAccount(id));
    }

    @Transactional
    public AccountResponse update(Long id, AccountUpdateRequest request) {
        Account account = findAccount(id);
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new ResourceConflictException("Closed accounts cannot be updated");
        }
        if (transactions.existsByAccount_Id(id)) {
            throw new ResourceConflictException("Account type cannot change after transactions");
        }
        account.setAccountType(request.accountType());
        return mapper.toResponse(account);
    }

    @Transactional
    public void delete(Long id) {
        Account account = findAccount(id);
        if (transactions.existsByAccount_Id(id)) {
            account.setStatus(AccountStatus.CLOSED);
            return;
        }
        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new ResourceConflictException("Account with a non-zero balance cannot be deleted");
        }
        accounts.delete(account);
    }

    private Account findAccount(Long id) {
        return accounts.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }
}
