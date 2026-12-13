package com.bank.customer;

import com.bank.account.AccountRepository;
import com.bank.exception.CustomerNotFoundException;
import com.bank.exception.ResourceConflictException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {
    private final CustomerRepository customers;
    private final AccountRepository accountRepository;
    private final CustomerMapper mapper;

    public CustomerService(
            CustomerRepository customers,
            AccountRepository accountRepository,
            CustomerMapper mapper) {
        this.customers = customers;
        this.accountRepository = accountRepository;
        this.mapper = mapper;
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (customers.existsByEmail(request.email())) {
            throw new ResourceConflictException("Email is already registered");
        }
        return mapper.toResponse(customers.save(mapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponse> list(Pageable pageable) {
        return customers.findAll(pageable).map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(Long id) {
        return mapper.toResponse(findCustomer(id));
    }

    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = findCustomer(id);
        if (customers.existsByEmailAndIdNot(request.email(), id)) {
            throw new ResourceConflictException("Email is already registered");
        }
        mapper.apply(request, customer);
        return mapper.toResponse(customer);
    }

    @Transactional
    public void delete(Long id) {
        Customer customer = findCustomer(id);
        if (accountRepository.existsByCustomer_Id(id)) {
            throw new ResourceConflictException("Customer still has accounts");
        }
        customers.delete(customer);
    }

    private Customer findCustomer(Long id) {
        return customers.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }
}
