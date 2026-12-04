package com.clearpath.service;

import com.clearpath.dto.ClearanceDtos.Input;
import com.clearpath.entity.*;
import com.clearpath.exception.InvalidStateTransitionException;
import com.clearpath.pattern.factory.ApprovalChainFactory;
import com.clearpath.pattern.observer.RequestSubject;
import com.clearpath.repository.ClearanceRequestRepository;
import com.clearpath.repository.DepartmentRepository;
import com.clearpath.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static com.clearpath.service.ClearanceRequestService.ACTIVE_STATUSES;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClearanceRequestServiceTest {
    private static final String EMAIL = "student@example.test";
    private static final Input INPUT = new Input(" Finished the semester ");

    @Mock ClearanceRequestRepository requests;
    @Mock UserRepository users;
    @Mock DepartmentRepository departments;
    @Mock RequestSubject subject;

    private ClearanceRequestService service;
    private User student;

    @BeforeEach
    void setUp() {
        service = new ClearanceRequestService(requests, users, departments, new ApprovalChainFactory(), subject);
        student = new User();
        student.setId(5L);
        student.setEmail(EMAIL);
        student.setEnabled(true);
        student.setStudentType(StudentType.RESIDENT);
        Role role = new Role();
        role.setName(RoleName.STUDENT);
        student.getRoles().add(role);
    }

    @Test
    void buildsResidentRouteAndPublishesSubmittedStatus() {
        when(users.lockByEmail(EMAIL)).thenReturn(Optional.of(student));
        for (String code : new String[]{"DEPT", "LIB", "ACC", "HALL"}) {
            Department department = new Department();
            department.setCode(code);
            department.setActive(true);
            when(departments.findByCode(code)).thenReturn(Optional.of(department));
        }
        when(requests.save(any(ClearanceRequest.class))).thenAnswer(call -> {
            ClearanceRequest request = call.getArgument(0);
            request.setId(10L);
            return request;
        });
        var view = service.create(EMAIL, INPUT);
        assertThat(view.reason()).isEqualTo("Finished the semester");
        assertThat(view.steps()).extracting(step -> step.departmentCode()).containsExactly("DEPT", "LIB", "ACC", "HALL");
        verify(subject).publish(10L, EMAIL, RequestStatus.SUBMITTED);
    }

    @Test
    void duplicateActiveRequestConflicts() {
        when(users.lockByEmail(EMAIL)).thenReturn(Optional.of(student));
        when(requests.existsByStudent_IdAndStatusIn(5L, ACTIVE_STATUSES)).thenReturn(true);
        assertThatThrownBy(() -> service.create(EMAIL, INPUT))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("already exists");
        verifyNoInteractions(departments, subject);
    }

    @Test
    void unavailableWorkflowDepartmentAbortsCreation() {
        when(users.lockByEmail(EMAIL)).thenReturn(Optional.of(student));
        assertThatThrownBy(() -> service.create(EMAIL, INPUT)).hasMessageContaining("unavailable: DEPT");
        verify(requests, never()).save(any());
        verifyNoInteractions(subject);
    }

    @Test
    void inactiveSelectedDepartmentAbortsCreation() {
        when(users.lockByEmail(EMAIL)).thenReturn(Optional.of(student));
        Department inactiveDepartment = new Department();
        inactiveDepartment.setActive(false);
        when(departments.findById(25L)).thenReturn(Optional.of(inactiveDepartment));

        assertThatThrownBy(() -> service.create(EMAIL, new Input("Request", 25L)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Selected department is unavailable");
        verify(requests, never()).save(any());
        verifyNoInteractions(subject);
    }

    @Test
    void onlyOwnerMayReadRequest() {
        var request = request(RequestStatus.SUBMITTED);
        User other = new User();
        other.setId(6L);
        request.setStudent(other);
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(student));
        when(requests.findById(10L)).thenReturn(Optional.of(request));
        assertThatThrownBy(() -> service.get(10L, EMAIL)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void submittedReasonCanBeEdited() {
        mockOwned(RequestStatus.SUBMITTED);
        assertThat(service.update(10L, EMAIL, INPUT).reason()).isEqualTo("Finished the semester");
        verifyNoInteractions(subject);
    }

    @Test
    void cancelsSubmittedRequestAndSetsCompletionTime() {
        var request = mockOwned(RequestStatus.SUBMITTED);
        service.cancel(10L, EMAIL);
        assertThat(request.getStatus()).isEqualTo(RequestStatus.CANCELLED);
        assertThat(request.getCompletedAt()).isNotNull();
        verify(subject).publish(10L, EMAIL, RequestStatus.CANCELLED);
    }

    @Test
    void reviewedRequestCannotBeCancelled() {
        mockOwned(RequestStatus.IN_REVIEW);
        assertThatThrownBy(() -> service.cancel(10L, EMAIL)).isInstanceOf(InvalidStateTransitionException.class);
        verifyNoInteractions(subject);
    }

    @Test
    void approvedRequestCannotBeEdited() {
        mockOwned(RequestStatus.APPROVED);
        assertThatThrownBy(() -> service.update(10L, EMAIL, INPUT)).isInstanceOf(InvalidStateTransitionException.class);
    }

    private ClearanceRequest request(RequestStatus status) {
        ClearanceRequest request = new ClearanceRequest();
        request.setId(10L);
        request.setStudent(student);
        request.setReason("Original reason");
        request.setStatus(status);
        return request;
    }

    private ClearanceRequest mockOwned(RequestStatus status) {
        var request = request(status);
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(student));
        when(requests.lockById(10L)).thenReturn(Optional.of(request));
        return request;
    }
}
