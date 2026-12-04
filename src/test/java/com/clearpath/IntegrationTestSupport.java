package com.clearpath;

import com.clearpath.entity.RoleName;
import com.clearpath.entity.StudentType;
import com.clearpath.entity.User;
import com.clearpath.repository.DepartmentRepository;
import com.clearpath.repository.RoleRepository;
import com.clearpath.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestSupport {
    protected static final String PASSWORD = "test-user-password";
    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected UserRepository users;
    @Autowired protected DepartmentRepository departments;
    @Autowired private RoleRepository roles;
    @Autowired private PasswordEncoder passwords;

    protected User student(StudentType type) {
        return account(RoleName.STUDENT, type, null);
    }

    protected User officer(String code) {
        return account(RoleName.OFFICER, null, code);
    }

    protected String uniqueEmail() {
        return UUID.randomUUID() + "@example.test";
    }

    protected JsonNode body(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsByteArray());
    }

    protected MockHttpSession login(String email, String password) throws Exception {
        var result = mvc.perform(post("/login").with(csrf()).param("email", email).param("password", password))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/")).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private User account(RoleName role, StudentType type, String code) {
        User user = new User();
        user.setFullName(role.name() + " Test");
        user.setEmail(uniqueEmail());
        user.setRollNo(type == null ? null : "TEST-001");
        user.setStudentType(type);
        user.setEnabled(true);
        user.setPasswordHash(passwords.encode(PASSWORD));
        user.getRoles().add(roles.findByName(role).orElseThrow());
        if (code != null) {
            user.setDepartment(departments.findByCode(code).orElseThrow());
        }
        return users.save(user);
    }
}
