package com.clearpath.controller;

import com.clearpath.IntegrationTestSupport;
import com.clearpath.entity.RoleName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthControllerIntegrationTest extends IntegrationTestSupport {
    @Test
    void registersNormalizedStudentAndSupportsFormLogin() throws Exception {
        String email = uniqueEmail();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"New Student","email":"%s","rollNo":"R123",
                 "password":"%s","studentType":"RESIDENT","role":"ADMIN"}
                """.formatted(email.toUpperCase(java.util.Locale.ROOT), PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        assertThat(users.findByEmail(email).orElseThrow().getRoles()).singleElement()
                .satisfies(role -> assertThat(role.getName()).isEqualTo(RoleName.STUDENT));
        var session = login(email, PASSWORD);
        mvc.perform(get("/").session(session))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/student"));
    }

    @Test
    void invalidRegistrationReturnsStructuredError() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists()).andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists()).andExpect(jsonPath("$.path").value("/api/auth/register"));
    }

    @Test
    void unauthenticatedApiReadAndWriteUseJson401() throws Exception {
        mvc.perform(get("/api/requests/my")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(post("/api/requests")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.path").value("/api/requests"));
    }

    @Test
    void seededAdminCanLogIn() throws Exception {
        var session = login("admin@example.test", "test-only-admin-password");
        mvc.perform(get("/").session(session))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin"));
    }
}
