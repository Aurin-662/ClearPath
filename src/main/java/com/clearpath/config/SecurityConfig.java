package com.clearpath.config;

import com.clearpath.security.DatabaseUserDetailsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import com.clearpath.security.DatabaseUserDetailsService.AccountPrincipal;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.ExceptionTranslationFilter;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, DatabaseUserDetailsService accounts,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) throws Exception {
        var api = PathPatternRequestMatcher.withDefaults().matcher("/api/**");
        var register = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/auth/register");
        var login = new LoginUrlAuthenticationEntryPoint("/login");
        http.authorizeHttpRequests(rules -> rules
                    .requestMatchers("/login", "/register", "/assets/**", "/actuator/health","/actuator/prometheus").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                    .requestMatchers("/student", "/api/requests/my").hasRole("STUDENT")
                    .requestMatchers(HttpMethod.GET, "/api/requests/*").hasAnyRole("STUDENT", "OFFICER", "ADMIN")
                    .requestMatchers("/api/requests", "/api/requests/**").hasRole("STUDENT")
                    .requestMatchers("/officer", "/api/approvals/**").hasRole("OFFICER")
                    .requestMatchers("/admin", "/api/admin/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.GET, "/api/departments", "/api/departments/*").authenticated()
                    .requestMatchers("/api/departments/**", "/api/departments").hasRole("ADMIN")
                    .requestMatchers("/").authenticated()
                    .anyRequest().denyAll())
                .formLogin(form -> form.loginPage("/login").usernameParameter("email")
                        .defaultSuccessUrl("/", true).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login"))
                .csrf(csrf -> csrf.ignoringRequestMatchers(register))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, failure) -> {
                            if (api.matches(request)) {
                                errors.resolveException(request, response, null,
                                        new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required"));
                            } else {
                                login.commence(request, response, failure);
                            }
                        })
                        .accessDeniedHandler((request, response, failure) -> {
                            var authentication = SecurityContextHolder.getContext().getAuthentication();
                            if (api.matches(request) && (authentication == null
                                    || authentication instanceof AnonymousAuthenticationToken)) {
                                errors.resolveException(request, response, null,
                                        new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required"));
                            } else {
                                errors.resolveException(request, response, null, failure);
                            }
                        }))
                .addFilterAfter(refreshAccount(accounts), ExceptionTranslationFilter.class);
        return http.build();
    }

    // Refresh the session's role and enabled flag after an admin changes an account.
    private OncePerRequestFilter refreshAccount(DatabaseUserDetailsService accounts) {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                            FilterChain chain) throws ServletException, IOException {
                var authentication = SecurityContextHolder.getContext().getAuthentication();
                if (authentication != null && authentication.getPrincipal() instanceof AccountPrincipal principal) {
                    var account = reload(principal);
                    if (account == null) {
                        var session = request.getSession(false);
                        if (session != null) {
                            session.invalidate();
                        }
                        SecurityContextHolder.clearContext();
                        throw new InsufficientAuthenticationException("Account unavailable");
                    }
                    var context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                            principal, null, account.getAuthorities()));
                    SecurityContextHolder.setContext(context);
                }
                chain.doFilter(request, response);
            }

            private AccountPrincipal reload(AccountPrincipal principal) {
                try {
                    AccountPrincipal account = accounts.loadUserByUsername(principal.getUsername());
                    return account.isEnabled() && account.getId().equals(principal.getId()) ? account : null;
                } catch (UsernameNotFoundException ignored) {
                    return null;
                }
            }
        };
    }
}
