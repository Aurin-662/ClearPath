package com.clearpath.pattern.factory;

import com.clearpath.entity.ApprovalStep;
import com.clearpath.entity.ClearanceRequest;
import com.clearpath.entity.Department;
import com.clearpath.entity.StudentType;
import com.clearpath.pattern.chain.*;
import org.springframework.stereotype.Component;

@Component
public class ApprovalChainFactory {
    public ApprovalHandler create(StudentType type) {
        ApprovalHandler end = switch (type) {
            case RESIDENT -> new HallHandler(null);
            case NON_RESIDENT -> null;
        };
        return new DepartmentHandler(new LibraryHandler(new AccountsHandler(end)));
    }

    public void buildForDepartment(ClearanceRequest request, Department department) {
        ApprovalStep step = new ApprovalStep();
        step.setRequest(request);
        step.setDepartment(department);
        step.setStepOrder(request.getSteps().size() + 1);
        request.getSteps().add(step);
    }
}
