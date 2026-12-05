package com.clearpath.pattern.state;

import com.clearpath.entity.RequestStatus;
import com.clearpath.exception.InvalidStateTransitionException;

public interface RequestState {
    RequestStatus status();

    default void checkEditable() {
        throw new InvalidStateTransitionException(status(), "edit");
    }

    default RequestStatus cancel() {
        throw new InvalidStateTransitionException(status(), "cancel");
    }

    default RequestStatus approveStep(boolean last) {
        throw new InvalidStateTransitionException(status(), "approve");
    }

    default RequestStatus rejectStep() {
        throw new InvalidStateTransitionException(status(), "reject");
    }

    static RequestState of(RequestStatus status) {
        return switch (status) {
            case SUBMITTED -> new SubmittedState();
            case IN_REVIEW -> new InReviewState();
            case APPROVED -> new ApprovedState();
            case REJECTED -> new RejectedState();
            case CANCELLED -> new CancelledState();
        };
    }
}
