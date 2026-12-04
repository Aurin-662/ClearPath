package com.clearpath.security;

import com.clearpath.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.authority.AuthorityUtils;
import lombok.Getter;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class DatabaseUserDetailsService implements UserDetailsService {
    private final UserRepository users;

    @Override
    public AccountPrincipal loadUserByUsername(String email) {
        var account = users.findByEmail(email.strip().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        String[] roles = account.getRoles().stream().map(role -> role.getName().name()).toArray(String[]::new);
        return new AccountPrincipal(account, roles);
    }

    @Getter
    public static class AccountPrincipal extends User {
        private final Long id;

        AccountPrincipal(com.clearpath.entity.User account, String[] roles) {
            super(account.getEmail(), account.getPasswordHash(), account.isEnabled(), true, true, true,
                    AuthorityUtils.createAuthorityList(java.util.Arrays.stream(roles)
                            .map(role -> "ROLE_" + role).toArray(String[]::new)));
            id = account.getId();
        }
    }
}
