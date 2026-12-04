package com.clearpath.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class DepartmentDtos {
    private DepartmentDtos() {}

    public record Input(@NotBlank @Size(max = 255) String name,
                        @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,16}") String code,
                        @NotNull @Positive Integer stepOrder, @NotNull Boolean active) {}

    public record View(Long id, String name, String code, int stepOrder, boolean active) {}
}
