package com.clearpath.service;

import com.clearpath.dto.AdminDtos.*;
import com.clearpath.entity.RequestStatus;
import com.clearpath.entity.Role;
import com.clearpath.entity.RoleName;
import com.clearpath.entity.StudentType;
import com.clearpath.entity.User;
import com.clearpath.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {
    @Mock UserRepository users;
    @Mock RoleRepository roles;
    @Mock DepartmentRepository departments;
    @Mock ClearanceRequestRepository requests;
    @Mock ApprovalStepRepository steps;
    @Mock RemarkRepository remarks;
    @Mock AuthService auth;
    @InjectMocks AdminUserService service;

    @Test
    void createsStudentWithEncodedPassword() {
        when(roles.findByName(RoleName.STUDENT)).thenReturn(Optional.of(role(RoleName.STUDENT)));
        when(auth.encodePassword("new-password")).thenReturn("encoded");
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        var view = service.create(new CreateUser(" Student ", "STUDENT@example.test", "new-password", true,
                RoleName.STUDENT, "R12", StudentType.NON_RESIDENT, null));
        assertThat(view.roles()).containsExactly(RoleName.STUDENT);
        assertThat(view.email()).isEqualTo("student@example.test");
        verify(users).save(argThat(user -> "encoded".equals(user.getPasswordHash())));
    }

    @Test
    void creationOfOfficerRequiresDepartment() {
        when(roles.findByName(RoleName.OFFICER)).thenReturn(Optional.of(role(RoleName.OFFICER)));
        assertThatThrownBy(() -> service.create(new CreateUser("Officer", "officer@example.test", "new-password",
                true, RoleName.OFFICER, null, null, null))).hasMessageContaining("require a department");
        verify(users, never()).save(any());
    }

    @Test
    void refusesToDisableLastAdmin() {
        User user = lockUser(RoleName.ADMIN);
        when(users.countByEnabledTrueAndRoles_Name(RoleName.ADMIN)).thenReturn(1L);
        assertThatThrownBy(() -> service.update(2L,
                new UpdateUser("Admin", user.getEmail(), null, false, null, null, null)))
                .hasMessageContaining("Keep at least one enabled administrator");
        assertThat(user.isEnabled()).isTrue();
    }

    @Test
    void updatesRoleWithoutAccumulatingOldRole() {
        lockUser(RoleName.STUDENT);
        when(roles.findByName(RoleName.ADMIN)).thenReturn(Optional.of(role(RoleName.ADMIN)));
        assertThat(service.changeRole(2L, new ChangeRole(RoleName.ADMIN, null, null, null)).roles())
                .containsExactly(RoleName.ADMIN);
    }

    @Test
    void preservesUsersReferencedByRequests() {
        lockUser(RoleName.STUDENT);
        when(requests.existsByStudent_Id(2L)).thenReturn(true);
        assertThatThrownBy(() -> service.delete(2L)).hasMessageContaining("clearance history");
        verify(users, never()).delete(any());
    }

    @Test
    void statisticsIncludeZeroCountStatuses() {
        when(requests.countByStatus(any(RequestStatus.class))).thenAnswer(call -> {
            RequestStatus status = call.getArgument(0);
            return switch (status) {
                case APPROVED -> 3L;
                case REJECTED -> 2L;
                default -> 0L;
            };
        });
        var stats = service.stats();
        assertThat(stats.requests()).isEqualTo(5);
        assertThat(stats.requestsByStatus()).containsEntry(RequestStatus.CANCELLED, 0L);
    }

    private User lockUser(RoleName name) {
        User user = new User();
        user.setId(2L);
        user.setEmail("person@example.test");
        user.setEnabled(true);
        user.getRoles().add(role(name));
        when(roles.lockByName(RoleName.ADMIN)).thenReturn(Optional.of(role(RoleName.ADMIN)));
        when(users.lockById(2L)).thenReturn(Optional.of(user));
        return user;
    }

    private Role role(RoleName name) {
        Role role = new Role();
        role.setName(name);
        return role;
    }
}
