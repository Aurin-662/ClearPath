package com.clearpath.pattern.state;

import com.clearpath.entity.RequestStatus;

public class RejectedState implements RequestState {
    @Override
    public RequestStatus status() {
        return RequestStatus.REJECTED;
    }
}
