package com.clearpath.pattern.state;

import com.clearpath.entity.RequestStatus;

public class InReviewState implements RequestState {
    @Override
    public RequestStatus status() {
        return RequestStatus.IN_REVIEW;
    }

    @Override
    public RequestStatus approveStep(boolean last) {
        return last ? RequestStatus.APPROVED : RequestStatus.IN_REVIEW;
    }

    @Override
    public RequestStatus rejectStep() {
        return RequestStatus.REJECTED;
    }
}
