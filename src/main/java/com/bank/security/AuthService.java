package com.bank.security;

import com.bank.customer.Customer;
import com.bank.customer.CustomerMapper;
import com.bank.customer.CustomerRepository;
import com.bank.exception.ResourceConflictException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final CustomerRepository customers;
    private final CustomerMapper customerMapper;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            CustomerRepository customers,
            CustomerMapper customerMapper,
            UserRepository users,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService) {
        this.customers = customers;
        this.customerMapper = customerMapper;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (users.existsByUsername(request.username())) {
            throw new ResourceConflictException("Username is already registered");
        }
        if (customers.existsByEmail(request.customer().email())) {
            throw new ResourceConflictException("Email is already registered");
        }

        Customer customer = customers.save(customerMapper.toEntity(request.customer()));
        User user = new User();
        user.setCustomer(customer);
        user.setUsername(request.username());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.CUSTOMER);
        user = users.save(user);

        BankPrincipal principal = new BankPrincipal(
                user.getId(), customer.getId(), user.getUsername(), user.getPasswordHash(), user.getRole());
        return response(principal);
    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        request.username(), request.password()));
        if (!(authentication.getPrincipal() instanceof BankPrincipal principal)) {
            throw new IllegalStateException("Authentication returned an unexpected principal");
        }
        return response(principal);
    }

    private AuthResponse response(BankPrincipal principal) {
        return new AuthResponse(
                jwtService.createToken(principal),
                "Bearer",
                3600,
                principal.username(),
                principal.customerId(),
                principal.role());
    }
}
