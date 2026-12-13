package com.bank.account;

import com.bank.security.AccountOwnershipGuard;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    private final AccountService service;
    private final AccountOwnershipGuard ownership;

    public AccountController(AccountService service, AccountOwnershipGuard ownership) {
        this.service = service;
        this.ownership = ownership;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> create(@Valid @RequestBody AccountCreateRequest request) {
        ownership.requireCustomerAccess(request.customerId());
        AccountResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/accounts/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public AccountResponse get(@PathVariable Long id) {
        ownership.requireAccountAccess(id);
        return service.get(id);
    }

    @PutMapping("/{id}")
    public AccountResponse update(
            @PathVariable Long id, @Valid @RequestBody AccountUpdateRequest request) {
        ownership.requireAccountAccess(id);
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        ownership.requireAccountAccess(id);
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
