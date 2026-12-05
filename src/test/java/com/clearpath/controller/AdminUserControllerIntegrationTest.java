package com.clearpath.controller;

import com.clearpath.IntegrationTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdminUserControllerIntegrationTest extends IntegrationTestSupport {
    @Test
    void studentCannotReadAdminUsers() throws Exception {
        mvc.perform(get("/api/admin/users").with(user("student").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateReadUpdateChangeRoleAndDeleteAccount() throws Exception {
        var admin = user("admin").roles("ADMIN");
        String email = uniqueEmail();
        long department = departments.findByCode("DEPT").orElseThrow().getId();
        var created = mvc.perform(post("/api/admin/users").with(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"New Officer","email":"%s","password":"%s","enabled":true,
                                 "role":"OFFICER","departmentId":%d}
                                """.formatted(email, PASSWORD, department)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.roles[0]").value("OFFICER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist()).andReturn();
        long id = body(created).get("id").asLong();
        mvc.perform(get("/api/admin/users/{id}", id).with(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
        mvc.perform(put("/api/admin/users/{id}", id).with(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Updated Officer","email":"%s","enabled":true,"departmentId":%d}
                                """.formatted(email, department)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Updated Officer"));
        var session = login(email, PASSWORD);
        mvc.perform(get("/api/approvals/pending").session(session)).andExpect(status().isOk());
        mvc.perform(patch("/api/admin/users/{id}/role", id).with(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"STUDENT","rollNo":"R123","studentType":"NON_RESIDENT"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.roles[0]").value("STUDENT"));
        mvc.perform(get("/api/approvals/pending").session(session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/requests/my").session(session)).andExpect(status().isOk());
        mvc.perform(delete("/api/admin/users/{id}", id).with(admin).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/requests/my").session(session)).andExpect(status().isUnauthorized());
    }
}
