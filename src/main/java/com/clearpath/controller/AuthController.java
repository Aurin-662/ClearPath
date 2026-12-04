package com.clearpath.controller;

import com.clearpath.dto.AuthDtos.RegisteredStudent;
import com.clearpath.dto.AuthDtos.Registration;
import com.clearpath.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @PostMapping("/api/auth/register")
    @ResponseBody
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("permitAll()")
    public RegisteredStudent register(@Valid @RequestBody Registration input) {
        return auth.register(input);
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @GetMapping("/")
    public String home(Authentication authentication) {
        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        if (roles.contains("ROLE_ADMIN")) {
            return "redirect:/admin";
        }
        return roles.contains("ROLE_OFFICER") ? "redirect:/officer" : "redirect:/student";
    }
}
