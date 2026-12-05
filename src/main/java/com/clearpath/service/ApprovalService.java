package com.clearpath.service;

import com.clearpath.dto.ApprovalDtos.Decision;
import com.clearpath.dto.ApprovalDtos.Pending;
import com.clearpath.entity.ApprovalStep;
import com.clearpath.entity.ClearanceRequest;
import com.clearpath.entity.Remark;
import com.clearpath.entity.RequestStatus;
import com.clearpath.entity.RoleName;
import com.clearpath.entity.StepStatus;
import com.clearpath.entity.User;
import com.clearpath.pattern.observer.RequestSubject;
import com.clearpath.pattern.state.RequestState;
import com.clearpath.repository.ApprovalStepRepository;
import com.clearpath.repository.ClearanceRequestRepository;
import com.clearpath.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ApprovalService {
    private final ApprovalStepRepository steps;
    private final ClearanceRequestRepository requests;
    private final UserRepository users;
    private final RequestSubject subject;

    public List<Pending> pending(String email) {
        User officer = officer(users.findByEmail(email));
        return steps.findActionable(officer.getDepartment().getId(), StepStatus.PENDING,
                StepStatus.APPROVED, ClearanceRequestService.ACTIVE_STATUSES)
                .stream().map(this::pendingView).toList();
    }

    @Transactional
    public Decision approve(Long stepId, String email, String remark) {
        return decide(stepId, email, remark, StepStatus.APPROVED);
    }

    @Transactional
    public Decision reject(Long stepId, String email, String remark) {
        if (remark == null || remark.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A rejection requires a remark");
        }
        return decide(stepId, email, remark, StepStatus.REJECTED);
    }

    private Decision decide(Long stepId, String email, String remark, StepStatus decision) {
        User officer = officer(users.lockByEmail(email));
        var request = lockRequest(stepId);
        var step = request.getSteps().stream().filter(value -> value.getId().equals(stepId))
                .findFirst().orElseThrow(this::missing);

        if (!step.getDepartment().getId().equals(officer.getDepartment().getId())) {
            throw new AccessDeniedException("This step belongs to another department");
        }
        var state = RequestState.of(request.getStatus());
        boolean last = step.getStepOrder() == request.getSteps().size();
        var next = decision == StepStatus.APPROVED ? state.approveStep(last) : state.rejectStep();
        checkTurn(request, step);

        Instant now = Instant.now();
        step.setStatus(decision);
        step.setActedAt(now);
        step.setOfficer(officer);
        if (remark != null && !remark.isBlank()) {
            addRemark(step, officer, remark.strip(), now);
        }
        if (next != request.getStatus()) {
            request.setStatus(next);
            if (!ClearanceRequestService.ACTIVE_STATUSES.contains(next)) {
                request.setCompletedAt(now);
            }
            subject.publish(request.getId(), request.getStudent().getEmail(), next);
        }
        return new Decision(stepId, request.getId(), decision, next, now);
    }

    private ClearanceRequest lockRequest(Long stepId) {
        // The same lock is used by cancellation and by every officer acting on this request.
        Long requestId = steps.findRequestId(stepId).orElseThrow(this::missing);
        return requests.lockById(requestId).orElseThrow(this::missing);
    }

    private void checkTurn(ClearanceRequest request, ApprovalStep step) {
        if (step.getStatus() != StepStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This step has already been decided");
        }
        boolean blocked = request.getSteps().stream().anyMatch(earlier ->
                earlier.getStepOrder() < step.getStepOrder() && earlier.getStatus() != StepStatus.APPROVED);
        if (blocked) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Earlier steps must be approved first");
        }
    }

    private User officer(Optional<User> account) {
        return account.filter(user -> user.isEnabled() && user.getDepartment() != null
                && user.getRoles().stream().anyMatch(role -> role.getName() == RoleName.OFFICER))
                .orElseThrow(() -> new AccessDeniedException("An assigned officer account is required"));
    }

    private void addRemark(ApprovalStep step, User officer, String message, Instant now) {
        var remark = new Remark();
        remark.setApprovalStep(step);
        remark.setAuthor(officer);
        remark.setMessage(message);
        remark.setCreatedAt(now);
        step.getRemarks().add(remark);
    }

    private ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Approval step not found");
    }

    private Pending pendingView(ApprovalStep step) {
        var request = step.getRequest();
        return new Pending(step.getId(), request.getId(), request.getStudent().getFullName(),
                request.getStudent().getRollNo(), request.getReason(), step.getDepartment().getCode(),
                step.getStepOrder(), request.getSubmittedAt());
    }
}
