package com.clearpath.dto;

import com.clearpath.entity.RequestStatus;
import com.clearpath.entity.RoleName;
import com.clearpath.entity.StudentType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.Set;

public final class AdminDtos {
    private AdminDtos() {}

    public record CreateUser(@NotBlank @Size(max = 255) String fullName,
                             @NotBlank @Email @Size(max = 255) String email,
                             @NotBlank @Size(min = 8, max = 72) String password,
                             @NotNull Boolean enabled, @NotNull RoleName role,
                             @Size(max = 255) String rollNo, StudentType studentType,
                             @Positive Long departmentId) {}

    public record UpdateUser(@NotBlank @Size(max = 255) String fullName,
                             @NotBlank @Email @Size(max = 255) String email,
                             @Size(min = 8, max = 72) String password,
                             @NotNull Boolean enabled, @Size(max = 255) String rollNo,
                             StudentType studentType, @Positive Long departmentId) {}

    public record ChangeRole(@NotNull RoleName role, @Size(max = 255) String rollNo,
                             StudentType studentType, @Positive Long departmentId) {}

    public record UserView(Long id, String fullName, String email, boolean enabled, Set<RoleName> roles,
                           String rollNo, StudentType studentType, Long departmentId) {}

    public record Stats(long users, long departments, long requests, Map<RequestStatus, Long> requestsByStatus) {}
}
