package com.clearpath.dto;

import com.clearpath.entity.StudentType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record Registration(@NotBlank @Size(max = 255) String fullName,
                               @NotBlank @Email @Size(max = 255) String email,
                               @NotBlank @Size(max = 255) String rollNo,
                               @NotBlank @Size(min = 8, max = 72) String password,
                               @NotNull StudentType studentType) {}

    public record RegisteredStudent(Long id, String fullName, String email, String rollNo, StudentType studentType) {}
}
