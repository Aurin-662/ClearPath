package com.clearpath.service;

import com.clearpath.entity.*;
import com.clearpath.exception.InvalidStateTransitionException;
import com.clearpath.pattern.observer.RequestSubject;
import com.clearpath.repository.ApprovalStepRepository;
import com.clearpath.repository.ClearanceRequestRepository;
import com.clearpath.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApprovalServiceTest {
    private static final String OFFICER = "officer@example.test";
    private static final String STUDENT = "student@example.test";

    @Mock ApprovalStepRepository steps;
    @Mock ClearanceRequestRepository requests;
    @Mock UserRepository users;
    @Mock RequestSubject subject;
    @InjectMocks ApprovalService service;

    private ClearanceRequest request;
    private ApprovalStep first;
    private ApprovalStep second;
    private User officer;

    @BeforeEach
    void setUp() {
        User student = new User();
        student.setEmail(STUDENT);
        request = new ClearanceRequest();
        request.setId(8L);
        request.setStudent(student);
        request.setStatus(RequestStatus.SUBMITTED);
        first = step(11L, 1);
        second = step(12L, 2);

        officer = new User();
        officer.setEnabled(true);
        Role role = new Role();
        role.setName(RoleName.OFFICER);
        officer.getRoles().add(role);
    }

    @Test
    void firstApprovalStartsReview() {
        ready(11L, first.getDepartment());
        var decision = service.approve(11L, OFFICER, null);
        assertThat(decision.requestStatus()).isEqualTo(RequestStatus.IN_REVIEW);
        assertThat(first.getOfficer()).isSameAs(officer);
        assertThat(request.getCompletedAt()).isNull();
        verify(subject).publish(8L, STUDENT, RequestStatus.IN_REVIEW);
    }

    @Test
    void finalApprovalClosesRequest() {
        first.setStatus(StepStatus.APPROVED);
        request.setStatus(RequestStatus.IN_REVIEW);
        ready(12L, second.getDepartment());
        var decision = service.approve(12L, OFFICER, " Cleared ");
        assertThat(decision.requestStatus()).isEqualTo(RequestStatus.APPROVED);
        assertThat(request.getCompletedAt()).isEqualTo(decision.actedAt());
        assertThat(second.getRemarks()).singleElement().satisfies(remark ->
                assertThat(remark.getMessage()).isEqualTo("Cleared"));
        verify(subject).publish(8L, STUDENT, RequestStatus.APPROVED);
    }

    @Test
    void rejectionClosesRequestAndRecordsAuthor() {
        ready(11L, first.getDepartment());
        assertThat(service.reject(11L, OFFICER, "Dues remain").requestStatus()).isEqualTo(RequestStatus.REJECTED);
        assertThat(first.getRemarks()).singleElement().satisfies(remark -> {
            assertThat(remark.getAuthor()).isSameAs(officer);
            assertThat(remark.getApprovalStep()).isSameAs(first);
        });
        verify(subject).publish(8L, STUDENT, RequestStatus.REJECTED);
    }

    @Test
    void blankRejectionRemarkFails() {
        assertThatThrownBy(() -> service.reject(11L, OFFICER, " ")).hasMessageContaining("requires a remark");
        verifyNoInteractions(requests, subject);
    }

    @Test
    void rejectsOutOfOrderStep() {
        ready(12L, second.getDepartment());
        assertThatThrownBy(() -> service.approve(12L, OFFICER, null)).hasMessageContaining("Earlier steps");
        assertThat(second.getStatus()).isEqualTo(StepStatus.PENDING);
    }

    @Test
    void rejectsOfficerFromAnotherDepartment() {
        ready(11L, second.getDepartment());
        assertThatThrownBy(() -> service.approve(11L, OFFICER, null)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void rejectsRepeatedApproval() {
        request.setStatus(RequestStatus.IN_REVIEW);
        first.setStatus(StepStatus.APPROVED);
        ready(11L, first.getDepartment());
        assertThatThrownBy(() -> service.approve(11L, OFFICER, null)).hasMessageContaining("already been decided");
    }

    @Test
    void cancelledRequestCannotBeApproved() {
        request.setStatus(RequestStatus.CANCELLED);
        ready(11L, first.getDepartment());
        assertThatThrownBy(() -> service.approve(11L, OFFICER, null)).isInstanceOf(InvalidStateTransitionException.class);
    }

    private ApprovalStep step(Long id, int order) {
        Department department = new Department();
        department.setId((long) order);
        ApprovalStep step = new ApprovalStep();
        step.setId(id);
        step.setRequest(request);
        step.setStepOrder(order);
        step.setDepartment(department);
        request.getSteps().add(step);
        return step;
    }

    private void ready(Long stepId, Department department) {
        officer.setDepartment(department);
        when(users.lockByEmail(OFFICER)).thenReturn(Optional.of(officer));
        when(steps.findRequestId(stepId)).thenReturn(Optional.of(8L));
        when(requests.lockById(8L)).thenReturn(Optional.of(request));
    }
}
