package com.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bank.account.Account;
import com.bank.account.AccountRepository;
import com.bank.account.AccountStatus;
import com.bank.account.AccountType;
import com.bank.customer.Customer;
import com.bank.customer.CustomerRepository;
import com.bank.security.BankPrincipal;
import com.bank.security.JwtService;
import com.bank.security.Role;
import com.bank.security.User;
import com.bank.security.UserRepository;
import com.bank.transaction.BankTransaction;
import com.bank.transaction.TransactionRepository;
import com.bank.transaction.TransactionService;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bank-api-tests;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never",
        "app.jwt.secret=integration-test-signing-secret-32-bytes-minimum"
})
@AutoConfigureMockMvc
class BankApiIntegrationTest {
    @Autowired
    private AccountRepository accounts;

    @Autowired
    private CustomerRepository customers;

    @Autowired
    private UserRepository users;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TransactionRepository transactions;

    @Test
    void failedTransferRollsBackBothPersistedBalances() {
        Customer owner = customer();
        Account source = account(owner, "500.00");
        Account destination = account(owner, "200.00");
        doThrow(new IllegalStateException("ledger storage failed"))
                .when(transactions).save(any(BankTransaction.class));

        assertThrows(IllegalStateException.class,
                () -> transactionService.transfer(source.getId(), destination.getId(),
                        new BigDecimal("100.00")));

        assertEquals(new BigDecimal("500.00"),
                accounts.findById(source.getId()).orElseThrow().getBalance());
        assertEquals(new BigDecimal("200.00"),
                accounts.findById(destination.getId()).orElseThrow().getBalance());
    }

    @Test
    void customerCannotReadAnotherCustomersAccount() throws Exception {
        Customer signedInCustomer = customer();
        Customer otherCustomer = customer();
        Account otherAccount = account(otherCustomer, "1000.00");
        User user = new User();
        user.setCustomer(signedInCustomer);
        user.setUsername("user-" + UUID.randomUUID());
        user.setPasswordHash(passwordEncoder.encode("test-password"));
        user.setRole(Role.CUSTOMER);
        user = users.save(user);
        String token = jwtService.createToken(new BankPrincipal(
                user.getId(), signedInCustomer.getId(), user.getUsername(),
                user.getPasswordHash(), user.getRole()));

        mockMvc.perform(get("/api/accounts/{id}", otherAccount.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    private Customer customer() {
        String id = UUID.randomUUID().toString();
        Customer customer = new Customer();
        customer.setFullName("Test Customer");
        customer.setEmail(id + "@example.test");
        return customers.save(customer);
    }

    private Account account(Customer customer, String balance) {
        Account account = new Account();
        account.setCustomer(customer);
        account.setAccountNumber("BA" + UUID.randomUUID().toString().replace("-", ""));
        account.setAccountType(AccountType.CURRENT);
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(new BigDecimal(balance));
        return accounts.save(account);
    }
}
