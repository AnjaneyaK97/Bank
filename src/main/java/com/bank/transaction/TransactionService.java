package com.bank.transaction;

import com.bank.account.Account;
import com.bank.account.AccountRepository;
import com.bank.account.AccountStatus;
import com.bank.account.AccountType;
import com.bank.exception.AccountNotFoundException;
import com.bank.exception.InsufficientFundsException;
import com.bank.exception.InvalidTransactionException;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionService {
    private static final BigDecimal SAVINGS_MINIMUM = new BigDecimal("500.00");

    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final TransactionMapper mapper;

    public TransactionService(
            AccountRepository accounts,
            TransactionRepository transactions,
            TransactionMapper mapper) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.mapper = mapper;
    }

    @Transactional
    public BankTransactionResponse deposit(Long accountId, BigDecimal amount) {
        validateAmount(amount);
        Account account = lockAccount(accountId);
        requireActive(account);
        BigDecimal updatedBalance = account.getBalance().add(amount);
        account.setBalance(updatedBalance);
        accounts.save(account);
        return mapper.toResponse(transactions.save(
                record(account, null, TransactionType.DEPOSIT, amount, updatedBalance)));
    }

    @Transactional
    public BankTransactionResponse withdraw(Long accountId, BigDecimal amount) {
        validateAmount(amount);
        Account account = lockAccount(accountId);
        requireActive(account);
        BigDecimal updatedBalance = account.getBalance().subtract(amount);
        requirePermittedDebit(account, updatedBalance);
        account.setBalance(updatedBalance);
        accounts.save(account);
        return mapper.toResponse(transactions.save(
                record(account, null, TransactionType.WITHDRAW, amount, updatedBalance)));
    }

    @Transactional
    public TransferResponse transfer(Long fromId, Long toId, BigDecimal amount) {
        validateAmount(amount);
        if (fromId.equals(toId)) {
            throw new InvalidTransactionException("An account cannot transfer to itself");
        }

        Long firstId = Math.min(fromId, toId);
        Long secondId = Math.max(fromId, toId);
        Account first = lockAccount(firstId);
        Account second = lockAccount(secondId);
        Account source = firstId.equals(fromId) ? first : second;
        Account destination = firstId.equals(toId) ? first : second;
        requireActive(source);
        requireActive(destination);

        BigDecimal sourceBalance = source.getBalance().subtract(amount);
        requirePermittedDebit(source, sourceBalance);
        BigDecimal destinationBalance = destination.getBalance().add(amount);

        source.setBalance(sourceBalance);
        destination.setBalance(destinationBalance);
        accounts.save(source);
        accounts.save(destination);

        BankTransaction debit = record(
                source, destination, TransactionType.TRANSFER_OUT, amount, sourceBalance);
        BankTransaction credit = record(
                destination, source, TransactionType.TRANSFER_IN, amount, destinationBalance);
        BankTransaction savedDebit = transactions.save(debit);
        BankTransaction savedCredit = transactions.save(credit);
        return new TransferResponse(mapper.toResponse(savedDebit), mapper.toResponse(savedCredit));
    }

    @Transactional(readOnly = true)
    public Page<BankTransactionResponse> statement(
            Long accountId, Instant from, Instant to, TransactionType type, Pageable pageable) {
        if (!accounts.existsById(accountId)) {
            throw new AccountNotFoundException(accountId);
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidTransactionException("'from' must be earlier than or equal to 'to'");
        }
        return transactions.findStatement(accountId, from, to, type, pageable).map(mapper::toResponse);
    }

    private Account lockAccount(Long id) {
        return accounts.findByIdForUpdate(id).orElseThrow(() -> new AccountNotFoundException(id));
    }

    private void requireActive(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidTransactionException("Account " + account.getId() + " is not active");
        }
    }

    private void requirePermittedDebit(Account account, BigDecimal updatedBalance) {
        if (updatedBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }
        if (account.getAccountType() == AccountType.SAVINGS
                && updatedBalance.compareTo(SAVINGS_MINIMUM) < 0) {
            throw new InsufficientFundsException(
                    "Savings accounts must retain a minimum balance of " + SAVINGS_MINIMUM);
        }
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.stripTrailingZeros().scale() > 2) {
            throw new InvalidTransactionException("Amount must be positive with at most two decimal places");
        }
    }

    private BankTransaction record(
            Account account, Account relatedAccount, TransactionType type,
            BigDecimal amount, BigDecimal balanceAfter) {
        BankTransaction transaction = new BankTransaction();
        transaction.setAccount(account);
        transaction.setRelatedAccount(relatedAccount);
        transaction.setTransactionType(type);
        transaction.setAmount(amount);
        transaction.setBalanceAfter(balanceAfter);
        return transaction;
    }
}
