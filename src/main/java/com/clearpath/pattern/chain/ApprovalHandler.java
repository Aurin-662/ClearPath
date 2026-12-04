package com.clearpath.pattern.chain;

import com.clearpath.entity.ApprovalStep;
import com.clearpath.entity.ClearanceRequest;
import com.clearpath.repository.DepartmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public abstract class ApprovalHandler {
    private final ApprovalHandler next;

    protected ApprovalHandler(ApprovalHandler next) {
        this.next = next;
    }

    protected abstract String departmentCode();

    public final void build(ClearanceRequest request, DepartmentRepository departments) {
        String code = departmentCode();
        var department = departments.findByCode(code).filter(value -> value.isActive())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Required department is unavailable: " + code));
        ApprovalStep step = new ApprovalStep();
        step.setRequest(request);
        step.setDepartment(department);
        step.setStepOrder(request.getSteps().size() + 1);
        request.getSteps().add(step);
        // Each link creates its own step and delegates the rest of the route.
        if (next != null) {
            next.build(request, departments);
        }
    }
}
