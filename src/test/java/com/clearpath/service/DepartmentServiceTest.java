package com.clearpath.service;

import com.clearpath.dto.DepartmentDtos.Input;
import com.clearpath.entity.Department;
import com.clearpath.repository.ApprovalStepRepository;
import com.clearpath.repository.DepartmentRepository;
import com.clearpath.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {
    @Mock DepartmentRepository departments;
    @Mock ApprovalStepRepository steps;
    @Mock UserRepository users;
    @InjectMocks DepartmentService service;

    @Test
    void listMapsDepartmentWithoutExposingEntity() {
        when(departments.findAllByOrderByStepOrderAscIdAsc()).thenReturn(List.of(department("DEPT")));
        assertThat(service.list()).singleElement().satisfies(view -> assertThat(view.code()).isEqualTo("DEPT"));
    }

    @Test
    void createsWithNormalizedCode() {
        when(departments.save(any(Department.class))).thenAnswer(call -> call.getArgument(0));
        assertThat(service.create(new Input(" Art ", "art", 5, true)).code()).isEqualTo("ART");
    }

    @Test
    void duplicateCodeConflicts() {
        when(departments.findByCode("ART")).thenReturn(Optional.of(department("ART")));
        assertThatThrownBy(() -> service.create(new Input("Art", "art", 5, true)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(departments, never()).save(any());
    }

    @Test
    void missingDepartmentReturnsNotFound() {
        assertThatThrownBy(() -> service.get(999L)).isInstanceOfSatisfying(ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void deletesUnusedDepartment() {
        Department department = department("ART");
        when(departments.findById(5L)).thenReturn(Optional.of(department));
        service.delete(5L);
        verify(departments).delete(department);
    }

    @Test
    void refusesToDeleteDepartmentWithApprovalHistory() {
        when(departments.findById(5L)).thenReturn(Optional.of(department("ART")));
        when(steps.existsByDepartment_Id(5L)).thenReturn(true);
        assertThatThrownBy(() -> service.delete(5L)).hasMessageContaining("in use");
    }

    @Test
    void preservesCoreWorkflowCodeOnUpdate() {
        when(departments.findById(5L)).thenReturn(Optional.of(department("DEPT")));
        assertThatThrownBy(() -> service.update(5L, new Input("Department", "ART", 1, true)))
                .hasMessageContaining("cannot be changed");
    }

    private Department department(String code) {
        Department department = new Department();
        department.setId(5L);
        department.setCode(code);
        return department;
    }
}
