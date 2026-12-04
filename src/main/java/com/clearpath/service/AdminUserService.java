package com.clearpath.service;

import com.clearpath.dto.AdminDtos.*;
import com.clearpath.entity.RequestStatus;
import com.clearpath.entity.RoleName;
import com.clearpath.entity.StudentType;
import com.clearpath.entity.User;
import com.clearpath.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminUserService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final DepartmentRepository departments;
    private final ClearanceRequestRepository requests;
    private final ApprovalStepRepository steps;
    private final RemarkRepository remarks;
    private final AuthService auth;

    public List<UserView> list() {
        return users.findAll(Sort.by("id")).stream().map(this::view).toList();
    }

    public UserView get(Long id) {
        return view(users.findById(id).orElseThrow(this::missing));
    }

    @Transactional
    public UserView create(CreateUser input) {
        var user = new User();
        user.getRoles().add(roles.findByName(input.role()).orElseThrow());
        updateIdentity(user, input.fullName(), input.email(), input.password(), input.enabled());
        updateProfile(user, input.rollNo(), input.studentType(), input.departmentId());
        return view(users.save(user));
    }

    @Transactional
    public UserView update(Long id, UpdateUser input) {
        var user = lockForAdministration(id);
        keepEnabledAdmin(user, input.enabled());
        updateIdentity(user, input.fullName(), input.email(), input.password(), input.enabled());
        updateProfile(user, input.rollNo(), input.studentType(), input.departmentId());
        return view(user);
    }

    @Transactional
    public UserView changeRole(Long id, ChangeRole input) {
        var user = lockForAdministration(id);
        keepEnabledAdmin(user, input.role() == RoleName.ADMIN);
        user.getRoles().clear();
        user.getRoles().add(roles.findByName(input.role()).orElseThrow());
        updateProfile(user, input.rollNo(), input.studentType(), input.departmentId());
        return view(user);
    }

    @Transactional
    public void delete(Long id) {
        var user = lockForAdministration(id);
        keepEnabledAdmin(user, false);
        if (requests.existsByStudent_Id(id) || steps.existsByOfficer_Id(id) || remarks.existsByAuthor_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Account is referenced in clearance history");
        }
        users.delete(user);
    }

    public Stats stats() {
        var counts = new EnumMap<RequestStatus, Long>(RequestStatus.class);
        for (RequestStatus status : RequestStatus.values()) {
            counts.put(status, requests.countByStatus(status));
        }
        return new Stats(users.count(), departments.count(),
                counts.values().stream().mapToLong(Long::longValue).sum(), counts);
    }

    private void updateIdentity(User user, String name, String email, String password, boolean enabled) {
        String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
        if (!normalizedEmail.equals(user.getEmail()) && users.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        user.setFullName(name.strip());
        user.setEmail(normalizedEmail);
        user.setEnabled(enabled);
        if (password != null) {
            user.setPasswordHash(auth.encodePassword(password));
        }
    }

    private void updateProfile(User user, String rollNo, StudentType studentType, Long departmentId) {
        if (hasRole(user, RoleName.STUDENT) && (rollNo == null || rollNo.isBlank() || studentType == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Students require a roll number and student type");
        }
        if (hasRole(user, RoleName.OFFICER) && departmentId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Officers require a department");
        }
        user.setRollNo(rollNo == null || rollNo.isBlank() ? null : rollNo.strip());
        user.setStudentType(studentType);
        user.setDepartment(departmentId == null ? null : departments.findById(departmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found")));
    }

    private User lockForAdministration(Long id) {
        // Serialize checks that could otherwise disable the last administrator concurrently.
        roles.lockByName(RoleName.ADMIN).orElseThrow();
        return users.lockById(id).orElseThrow(this::missing);
    }

    private void keepEnabledAdmin(User user, boolean remainsEnabledAdmin) {
        if (!remainsEnabledAdmin && user.isEnabled() && hasRole(user, RoleName.ADMIN)
                && users.countByEnabledTrueAndRoles_Name(RoleName.ADMIN) == 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Keep at least one enabled administrator");
        }
    }

    private boolean hasRole(User user, RoleName role) {
        return user.getRoles().stream().anyMatch(value -> value.getName() == role);
    }

    private ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
    }

    private UserView view(User user) {
        return new UserView(user.getId(), user.getFullName(), user.getEmail(), user.isEnabled(),
                user.getRoles().stream().map(role -> role.getName()).collect(Collectors.toUnmodifiableSet()),
                user.getRollNo(), user.getStudentType(), user.getDepartment() == null ? null : user.getDepartment().getId());
    }
}
