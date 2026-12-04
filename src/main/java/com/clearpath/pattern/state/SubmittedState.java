package com.clearpath.pattern.state;

import com.clearpath.entity.RequestStatus;

public class SubmittedState implements RequestState {
    @Override
    public RequestStatus status() {
        return RequestStatus.SUBMITTED;
    }

    @Override
    public void checkEditable() {
        // No officer has acted on a submitted request yet.
    }

    @Override
    public RequestStatus cancel() {
        return RequestStatus.CANCELLED;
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
