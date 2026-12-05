package com.clearpath.controller;

import com.clearpath.dto.DepartmentDtos.Input;
import com.clearpath.dto.DepartmentDtos.View;
import com.clearpath.service.DepartmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class DepartmentController {
    private final DepartmentService departments;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<View> list() {
        return departments.list();
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public View get(@PathVariable Long id) {
        return departments.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public View create(@Valid @RequestBody Input input) {
        return departments.create(input);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public View update(@PathVariable Long id, @Valid @RequestBody Input input) {
        return departments.update(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        departments.delete(id);
    }
}
