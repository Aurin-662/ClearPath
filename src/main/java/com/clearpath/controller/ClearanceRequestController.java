package com.clearpath.controller;

import com.clearpath.dto.ClearanceDtos.Input;
import com.clearpath.dto.ClearanceDtos.View;
import com.clearpath.service.ClearanceRequestService;
import com.clearpath.service.DepartmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class ClearanceRequestController {
    private final ClearanceRequestService requests;
    private final DepartmentService departments;

    @PostMapping("/api/requests")
    @ResponseBody
    @ResponseStatus(HttpStatus.CREATED)
    public View create(@Valid @RequestBody Input input, Principal principal) {
        return requests.create(principal.getName(), input);
    }

    @GetMapping("/api/requests/my")
    @ResponseBody
    public List<View> myRequests(Principal principal) {
        return requests.mine(principal.getName());
    }

    @GetMapping("/api/requests/{id}")
    @ResponseBody
    @PreAuthorize("hasAnyRole('STUDENT', 'OFFICER', 'ADMIN')")
    public View get(@PathVariable Long id, Principal principal) {
        return requests.get(id, principal.getName());
    }

    @PutMapping("/api/requests/{id}")
    @ResponseBody
    public View update(@PathVariable Long id, @Valid @RequestBody Input input, Principal principal) {
        return requests.update(id, principal.getName(), input);
    }

    @DeleteMapping("/api/requests/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ResponseBody
    public void cancel(@PathVariable Long id, Principal principal) {
        requests.cancel(id, principal.getName());
    }

    @GetMapping("/student")
    public String page(Principal principal, Model model) {
        model.addAttribute("requests", requests.mine(principal.getName()));
        model.addAttribute("departments", departments.activeList());
        return "student";
    }
}
