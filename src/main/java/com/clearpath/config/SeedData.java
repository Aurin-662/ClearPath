package com.clearpath.config;

import com.clearpath.entity.Department;
import com.clearpath.entity.Role;
import com.clearpath.entity.RoleName;
import com.clearpath.entity.User;
import com.clearpath.repository.DepartmentRepository;
import com.clearpath.repository.RoleRepository;
import com.clearpath.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class SeedData implements ApplicationRunner {
    private final RoleRepository roles;
    private final DepartmentRepository departments;
    private final UserRepository users;
    private final PasswordEncoder passwords;

    @Value("${clearpath.admin.email}")
    private String adminEmail;

    @Value("${clearpath.admin.password}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (RoleName name : RoleName.values()) {
            if (roles.findByName(name).isEmpty()) {
                Role role = new Role();
                role.setName(name);
                roles.save(role);
            }
        }
        department("DEPT", "Academic Department", 1);
        department("LIB", "Library", 2);
        department("ACC", "Accounts", 3);
        department("HALL", "Residence Hall", 4);

        if (users.countByRoles_Name(RoleName.ADMIN) == 0) {
            String email = adminEmail.strip().toLowerCase(Locale.ROOT);
            if (email.isBlank() || adminPassword.isBlank()
                    || adminPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalStateException("Set ADMIN_EMAIL and an ADMIN_PASSWORD of 1–72 UTF-8 bytes");
            }
            if (users.existsByEmail(email)) {
                throw new IllegalStateException("ADMIN_EMAIL is already assigned to another account");
            }
            User admin = new User();
            admin.setFullName("ClearPath Administrator");
            admin.setEmail(email);
            admin.setPasswordHash(passwords.encode(adminPassword));
            admin.setEnabled(true);
            admin.getRoles().add(roles.findByName(RoleName.ADMIN).orElseThrow());
            users.save(admin);
        }
    }

    private void department(String code, String name, int order) {
        if (departments.findByCode(code).isEmpty()) {
            Department department = new Department();
            department.setCode(code);
            department.setName(name);
            department.setStepOrder(order);
            department.setActive(true);
            departments.save(department);
        }
    }
}
