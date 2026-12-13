package com.bank.transaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bank.account.Account;
import com.bank.account.AccountRepository;
import com.bank.account.AccountStatus;
import com.bank.account.AccountType;
import com.bank.exception.InsufficientFundsException;
import com.bank.exception.InvalidTransactionException;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {
    @Mock
    private AccountRepository accounts;

    @Mock
    private TransactionRepository transactions;

    @Mock
    private TransactionMapper mapper;

    @InjectMocks
    private TransactionService service;

    private Account source;
    private Account destination;

    @BeforeEach
    void setUp() {
        source = account(1L, "800.00");
        destination = account(2L, "100.00");
    }

    @Test
    void transfersBetweenBothAccountsAndWritesTwoLedgerRows() {
        stubLockedAccounts();
        when(transactions.save(any(BankTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.transfer(1L, 2L, new BigDecimal("300.00"));

        assertEquals(new BigDecimal("500.00"), source.getBalance());
        assertEquals(new BigDecimal("400.00"), destination.getBalance());
        verify(accounts).save(source);
        verify(accounts).save(destination);
        verify(transactions, org.mockito.Mockito.times(2)).save(any(BankTransaction.class));
    }

    @Test
    void insufficientTransferLeavesBothBalancesUnchanged() {
        source.setBalance(new BigDecimal("50.00"));
        stubLockedAccounts();

        assertThrows(InsufficientFundsException.class,
                () -> service.transfer(1L, 2L, new BigDecimal("51.00")));

        assertEquals(new BigDecimal("50.00"), source.getBalance());
        assertEquals(new BigDecimal("100.00"), destination.getBalance());
        verify(accounts, never()).save(any(Account.class));
        verify(transactions, never()).save(any(BankTransaction.class));
    }

    @Test
    void rejectsNonPositiveAmountBeforeLockingAccounts() {
        assertThrows(InvalidTransactionException.class,
                () -> service.transfer(1L, 2L, BigDecimal.ZERO));

        verify(accounts, never()).findByIdForUpdate(1L);
    }

    @Test
    void rejectsTransferToSameAccountBeforeLocking() {
        assertThrows(InvalidTransactionException.class,
                () -> service.transfer(1L, 1L, BigDecimal.ONE));

        verify(accounts, never()).findByIdForUpdate(any());
    }

    private void stubLockedAccounts() {
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(source));
        when(accounts.findByIdForUpdate(2L)).thenReturn(Optional.of(destination));
    }

    private Account account(Long id, String balance) {
        Account account = new Account();
        account.setId(id);
        account.setAccountType(AccountType.CURRENT);
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(new BigDecimal(balance));
        return account;
    }
}
