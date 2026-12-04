package com.clearpath.pattern.chain;

public class LibraryHandler extends ApprovalHandler {
    public LibraryHandler(ApprovalHandler next) {
        super(next);
    }

    @Override
    protected String departmentCode() {
        return "LIB";
    }
}
