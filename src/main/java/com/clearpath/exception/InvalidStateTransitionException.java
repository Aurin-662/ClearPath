package com.clearpath.exception;

import com.clearpath.entity.RequestStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class InvalidStateTransitionException extends ResponseStatusException {
    public InvalidStateTransitionException(RequestStatus current, String action) {
        super(HttpStatus.CONFLICT, "Cannot " + action + " a request in " + current + " state");
    }
}
