package com.clearpath.service;

import com.clearpath.dto.AuthDtos.RegisteredStudent;
import com.clearpath.dto.AuthDtos.Registration;
import com.clearpath.entity.RoleName;
import com.clearpath.entity.User;
import com.clearpath.repository.RoleRepository;
import com.clearpath.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;

    @Transactional
    public RegisteredStudent register(Registration input) {
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        User student = new User();
        student.setEmail(email);
        student.setFullName(input.fullName().strip());
        student.setRollNo(input.rollNo().strip());
        student.setStudentType(input.studentType());
        student.setEnabled(true);
        student.setPasswordHash(encodePassword(input.password()));
        student.getRoles().add(roles.findByName(RoleName.STUDENT).orElseThrow());
        users.save(student);
        return new RegisteredStudent(student.getId(), student.getFullName(), email,
                student.getRollNo(), student.getStudentType());
    }

    public String encodePassword(String password) {
        if (password.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must not be blank");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password exceeds 72 UTF-8 bytes");
        }
        return passwords.encode(password);
    }
}
