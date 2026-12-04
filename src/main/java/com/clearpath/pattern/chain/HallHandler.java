package com.clearpath.pattern.chain;

public class HallHandler extends ApprovalHandler {
    public HallHandler(ApprovalHandler next) {
        super(next);
    }

    @Override
    protected String departmentCode() {
        return "HALL";
    }
}
