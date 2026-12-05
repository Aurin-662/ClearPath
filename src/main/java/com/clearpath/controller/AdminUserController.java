package com.clearpath.controller;

import com.clearpath.dto.AdminDtos.*;
import com.clearpath.service.AdminUserService;
import com.clearpath.service.DepartmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {
    private final AdminUserService users;
    private final DepartmentService departments;

    @GetMapping("/api/admin/users")
    @ResponseBody
    public List<UserView> list() {
        return users.list();
    }

    @GetMapping("/api/admin/users/{id}")
    @ResponseBody
    public UserView get(@PathVariable Long id) {
        return users.get(id);
    }

    @PostMapping("/api/admin/users")
    @ResponseBody
    @ResponseStatus(HttpStatus.CREATED)
    public UserView create(@Valid @RequestBody CreateUser input) {
        return users.create(input);
    }

    @PutMapping("/api/admin/users/{id}")
    @ResponseBody
    public UserView update(@PathVariable Long id, @Valid @RequestBody UpdateUser input) {
        return users.update(id, input);
    }

    @PatchMapping("/api/admin/users/{id}/role")
    @ResponseBody
    public UserView changeRole(@PathVariable Long id, @Valid @RequestBody ChangeRole input) {
        return users.changeRole(id, input);
    }

    @DeleteMapping("/api/admin/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        users.delete(id);
    }

    @GetMapping("/api/admin/stats")
    @ResponseBody
    public Stats stats() {
        return users.stats();
    }

    @GetMapping("/admin")
    public String page(Model model) {
        model.addAttribute("departments", departments.list());
        model.addAttribute("users", users.list());
        model.addAttribute("stats", users.stats());
        return "admin";
    }
}
