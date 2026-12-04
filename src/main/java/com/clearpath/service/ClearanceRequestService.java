package com.clearpath.service;

import com.clearpath.dto.ClearanceDtos.*;
import com.clearpath.entity.ClearanceRequest;
import com.clearpath.entity.RequestStatus;
import com.clearpath.entity.RoleName;
import com.clearpath.entity.User;
import com.clearpath.pattern.factory.ApprovalChainFactory;
import com.clearpath.pattern.observer.RequestSubject;
import com.clearpath.pattern.state.RequestState;
import com.clearpath.repository.ClearanceRequestRepository;
import com.clearpath.repository.DepartmentRepository;
import com.clearpath.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClearanceRequestService {
    static final Set<RequestStatus> ACTIVE_STATUSES = Set.of(RequestStatus.SUBMITTED, RequestStatus.IN_REVIEW);

    private final ClearanceRequestRepository requests;
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final ApprovalChainFactory chains;
    private final RequestSubject subject;

    @Transactional
    public View create(String email, Input input) {
        // Lock the student before the active-request check so simultaneous submissions cannot both pass.
        User student = users.lockByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Account unavailable"));
        if (!student.isEnabled() || student.getStudentType() == null || !hasRole(student, RoleName.STUDENT)) {
            throw new AccessDeniedException("Student account required");
        }
        if (requests.existsByStudent_IdAndStatusIn(student.getId(), ACTIVE_STATUSES)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An active clearance request already exists");
        }
        var request = new ClearanceRequest();
        request.setStudent(student);
        request.setStatus(RequestStatus.SUBMITTED);
        request.setReason(input.reason().strip());
        request.setSubmittedAt(Instant.now());
        if (input.departmentId() == null) {
            chains.create(student.getStudentType()).build(request, departments);
        } else {
            var department = departments.findById(input.departmentId())
                    .filter(value -> value.isActive())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Selected department is unavailable"));
            chains.buildForDepartment(request, department);
        }
        requests.save(request);
        publish(request);
        return view(request);
    }

    public List<View> mine(String email) {
        return requests.findByStudent_IdOrderBySubmittedAtDescIdDesc(account(email).getId())
                .stream().map(this::view).toList();
    }

    public View get(Long id, String email) {
        User viewer = account(email);
        var request = requests.findById(id).orElseThrow(this::missing);
        if (!canRead(viewer, request)) {
            throw new AccessDeniedException("Request is outside your scope");
        }
        return view(request);
    }

    @Transactional
    public View update(Long id, String email, Input input) {
        var request = lockOwned(id, email);
        RequestState.of(request.getStatus()).checkEditable();
        request.setReason(input.reason().strip());
        return view(request);
    }

    @Transactional
    public void cancel(Long id, String email) {
        var request = lockOwned(id, email);
        request.setStatus(RequestState.of(request.getStatus()).cancel());
        request.setCompletedAt(Instant.now());
        publish(request);
    }

    private ClearanceRequest lockOwned(Long id, String email) {
        var request = requests.lockById(id).orElseThrow(this::missing);
        User viewer = account(email);
        if (!hasRole(viewer, RoleName.STUDENT) || !request.getStudent().getId().equals(viewer.getId())) {
            throw new AccessDeniedException("Request is outside your scope");
        }
        return request;
    }

    private boolean canRead(User viewer, ClearanceRequest request) {
        if (hasRole(viewer, RoleName.ADMIN) || request.getStudent().getId().equals(viewer.getId())) {
            return true;
        }
        return hasRole(viewer, RoleName.OFFICER) && viewer.getDepartment() != null
                && request.getSteps().stream().anyMatch(step ->
                        step.getDepartment().getId().equals(viewer.getDepartment().getId()));
    }

    private boolean hasRole(User user, RoleName role) {
        return user.getRoles().stream().anyMatch(value -> value.getName() == role);
    }

    private User account(String email) {
        return users.findByEmail(email).filter(User::isEnabled)
                .orElseThrow(() -> new AccessDeniedException("Account unavailable"));
    }

    private ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found");
    }

    private void publish(ClearanceRequest request) {
        subject.publish(request.getId(), request.getStudent().getEmail(), request.getStatus());
    }

    private View view(ClearanceRequest request) {
        var steps = request.getSteps().stream().map(step -> new StepView(step.getId(),
                step.getDepartment().getCode(), step.getDepartment().getName(), step.getStepOrder(),
                step.getStatus(), step.getOfficer() == null ? null : step.getOfficer().getId(), step.getActedAt(),
                step.getRemarks().stream().map(remark -> new RemarkView(remark.getAuthor().getId(),
                        remark.getMessage(), remark.getCreatedAt())).toList())).toList();
        return new View(request.getId(), request.getStudent().getId(), request.getStatus(), request.getReason(),
                request.getSubmittedAt(), request.getCompletedAt(), steps);
    }
}
