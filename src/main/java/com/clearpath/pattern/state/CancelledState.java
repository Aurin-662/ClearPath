package com.clearpath.pattern.state;

import com.clearpath.entity.RequestStatus;

public class CancelledState implements RequestState {
    @Override
    public RequestStatus status() {
        return RequestStatus.CANCELLED;
    }
}
