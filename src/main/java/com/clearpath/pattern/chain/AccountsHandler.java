package com.clearpath.pattern.chain;

public class AccountsHandler extends ApprovalHandler {
    public AccountsHandler(ApprovalHandler next) {
        super(next);
    }

    @Override
    protected String departmentCode() {
        return "ACC";
    }
}
