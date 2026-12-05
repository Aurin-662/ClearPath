package com.clearpath.service;

import com.clearpath.dto.AuthDtos.Registration;
import com.clearpath.entity.Role;
import com.clearpath.entity.RoleName;
import com.clearpath.entity.StudentType;
import com.clearpath.entity.User;
import com.clearpath.repository.RoleRepository;
import com.clearpath.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock UserRepository users;
    @Mock RoleRepository roles;
    @Mock PasswordEncoder passwords;
    @InjectMocks AuthService service;

    @Test
    void normalizesEmailAndGrantsOnlyStudentRole() {
        Role role = new Role();
        role.setName(RoleName.STUDENT);
        when(roles.findByName(RoleName.STUDENT)).thenReturn(Optional.of(role));
        when(passwords.encode("test-password")).thenReturn("encoded");
        var view = service.register(new Registration(" Student ", "A@Example.Test", " R1 ",
                "test-password", StudentType.RESIDENT));
        var captured = ArgumentCaptor.forClass(User.class);
        verify(users).save(captured.capture());
        assertThat(captured.getValue().getRoles()).containsExactly(role);
        assertThat(captured.getValue().isEnabled()).isTrue();
        assertThat(captured.getValue().getPasswordHash()).isEqualTo("encoded");
        assertThat(view.email()).isEqualTo("a@example.test");
        assertThat(view.rollNo()).isEqualTo("R1");
    }

    @Test
    void duplicateEmailConflictsBeforeEncoding() {
        when(users.existsByEmail("a@example.test")).thenReturn(true);
        assertThatThrownBy(() -> service.register(new Registration("Student", "A@Example.Test", "R1",
                "test-password", StudentType.RESIDENT)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verifyNoInteractions(passwords);
    }

    @Test
    void rejectsPasswordsOverBcryptByteLimit() {
        assertThatThrownBy(() -> service.encodePassword("é".repeat(37)))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("72 UTF-8 bytes");
        verifyNoInteractions(passwords);
    }

    @Test
    void acceptsExactlySeventyTwoUtf8Bytes() {
        String password = "é".repeat(36);
        when(passwords.encode(password)).thenReturn("encoded");
        assertThat(service.encodePassword(password)).isEqualTo("encoded");
    }

    @Test
    void rejectsAnAllWhitespacePassword() {
        assertThatThrownBy(() -> service.encodePassword(" ".repeat(8)))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("must not be blank");
    }
}
