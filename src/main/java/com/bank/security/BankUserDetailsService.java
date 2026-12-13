package com.bank.security;

import com.bank.customer.Customer;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BankUserDetailsService implements UserDetailsService {
    private final UserRepository users;

    public BankUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = users.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid username or password"));
        Customer customer = user.getCustomer();
        return new BankPrincipal(
                user.getId(),
                customer == null ? null : customer.getId(),
                user.getUsername(),
                user.getPasswordHash(),
                user.getRole());
    }
}
