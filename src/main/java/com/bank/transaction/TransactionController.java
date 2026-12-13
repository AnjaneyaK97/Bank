package com.bank.transaction;

import com.bank.security.AccountOwnershipGuard;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TransactionController {
    private final TransactionService service;
    private final AccountOwnershipGuard ownership;

    public TransactionController(TransactionService service, AccountOwnershipGuard ownership) {
        this.service = service;
        this.ownership = ownership;
    }

    @PostMapping("/transactions/deposit")
    public BankTransactionResponse deposit(@Valid @RequestBody TransactionAmountRequest request) {
        ownership.requireAccountAccess(request.accountId());
        return service.deposit(request.accountId(), request.amount());
    }

    @PostMapping("/transactions/withdraw")
    public BankTransactionResponse withdraw(@Valid @RequestBody TransactionAmountRequest request) {
        ownership.requireAccountAccess(request.accountId());
        return service.withdraw(request.accountId(), request.amount());
    }

    @PostMapping("/transactions/transfer")
    public TransferResponse transfer(@Valid @RequestBody TransferRequest request) {
        ownership.requireAccountAccess(request.fromAccountId());
        ownership.requireAccountAccess(request.toAccountId());
        return service.transfer(request.fromAccountId(), request.toAccountId(), request.amount());
    }

    @GetMapping("/accounts/{id}/transactions")
    public Page<BankTransactionResponse> statement(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) TransactionType type,
            Pageable pageable) {
        ownership.requireAccountAccess(id);
        return service.statement(id, from, to, type, pageable);
    }
}
