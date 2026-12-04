package com.clearpath.pattern.chain;

public class DepartmentHandler extends ApprovalHandler {
    public DepartmentHandler(ApprovalHandler next) {
        super(next);
    }

    @Override
    protected String departmentCode() {
        return "DEPT";
    }
}
