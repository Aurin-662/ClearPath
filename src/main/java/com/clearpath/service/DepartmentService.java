package com.clearpath.service;

import com.clearpath.dto.DepartmentDtos.Input;
import com.clearpath.dto.DepartmentDtos.View;
import com.clearpath.entity.Department;
import com.clearpath.repository.ApprovalStepRepository;
import com.clearpath.repository.DepartmentRepository;
import com.clearpath.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepartmentService {
    private static final Set<String> WORKFLOW_CODES = Set.of("DEPT", "LIB", "ACC", "HALL");

    private final DepartmentRepository departments;
    private final UserRepository users;
    private final ApprovalStepRepository steps;

    public List<View> list() {
        return departments.findAllByOrderByStepOrderAscIdAsc().stream().map(this::view).toList();
    }

    public List<View> activeList() {
        return departments.findAllByOrderByStepOrderAscIdAsc().stream()
                .filter(Department::isActive).map(this::view).toList();
    }

    public View get(Long id) {
        return view(find(id));
    }

    @Transactional
    public View create(Input input) {
        return save(new Department(), input);
    }

    @Transactional
    public View update(Long id, Input input) {
        var department = find(id);
        if (WORKFLOW_CODES.contains(department.getCode()) && !department.getCode().equalsIgnoreCase(input.code())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Workflow department codes cannot be changed");
        }
        return save(department, input);
    }

    @Transactional
    public void delete(Long id) {
        var department = find(id);
        if (WORKFLOW_CODES.contains(department.getCode()) || users.existsByDepartment_Id(id)
                || steps.existsByDepartment_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Department is required by the workflow or in use");
        }
        departments.delete(department);
    }

    private Department find(Long id) {
        return departments.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
    }

    private View save(Department department, Input input) {
        String code = input.code().toUpperCase(Locale.ROOT);
        departments.findByCode(code).filter(existing -> !existing.getId().equals(department.getId()))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Department code already exists");
                });
        department.setName(input.name().strip());
        department.setCode(code);
        department.setStepOrder(input.stepOrder());
        department.setActive(input.active());
        return view(departments.save(department));
    }

    private View view(Department department) {
        return new View(department.getId(), department.getName(), department.getCode(),
                department.getStepOrder(), department.isActive());
    }
}
