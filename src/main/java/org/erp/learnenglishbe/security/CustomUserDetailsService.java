package org.erp.learnenglishbe.security;

import lombok.AllArgsConstructor;
import org.erp.learnenglishbe.entity.Account;
import org.erp.learnenglishbe.repository.AccountRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class CustomUserDetailsService {

    private final AccountRepository accountRepository;

    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Account acc = accountRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Account not found: " + username));

        if (acc.getRole() == null) {
            throw new UsernameNotFoundException("Account has no role assigned: " + username);
        }

        var authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + acc.getRole().name())
        );

        boolean enabled = acc.getStatus() == null || Boolean.TRUE.equals(acc.getStatus());

        return org.springframework.security.core.userdetails.User
                .withUsername(acc.getUsername())
                .password(acc.getPassword())
                .authorities(authorities)
                .accountExpired(false)
                .accountLocked(false)
                .credentialsExpired(false)
                .disabled(!enabled)
                .build();
    }
}
