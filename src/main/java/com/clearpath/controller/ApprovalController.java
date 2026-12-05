package com.clearpath.controller;

import com.clearpath.dto.ApprovalDtos.*;
import com.clearpath.service.ApprovalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('OFFICER')")
public class ApprovalController {
    private final ApprovalService approvals;

    @GetMapping("/api/approvals/pending")
    @ResponseBody
    public List<Pending> pending(Principal principal) {
        return approvals.pending(principal.getName());
    }

    @PostMapping("/api/approvals/{stepId}/approve")
    @ResponseBody
    public Decision approve(@PathVariable Long stepId, @Valid @RequestBody(required = false) Approve input,
                            Principal principal) {
        return approvals.approve(stepId, principal.getName(), input == null ? null : input.remark());
    }

    @PostMapping("/api/approvals/{stepId}/reject")
    @ResponseBody
    public Decision reject(@PathVariable Long stepId, @Valid @RequestBody Reject input, Principal principal) {
        return approvals.reject(stepId, principal.getName(), input.remark());
    }

    @GetMapping("/officer")
    public String page(Principal principal, Model model) {
        model.addAttribute("pending", approvals.pending(principal.getName()));
        return "officer";
    }
}
