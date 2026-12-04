package com.clearpath.pattern.state;

import com.clearpath.entity.RequestStatus;

public class ApprovedState implements RequestState {
    @Override
    public RequestStatus status() {
        return RequestStatus.APPROVED;
    }
}
