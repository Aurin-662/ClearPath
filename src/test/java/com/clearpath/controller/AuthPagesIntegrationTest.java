package com.clearpath.controller;

import com.clearpath.IntegrationTestSupport;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthPagesIntegrationTest extends IntegrationTestSupport {
    @Test
    void loginAndRegistrationShareLayoutWithCsrfAndGuestNavigation() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("name=\"csrf-header\"")))
                .andExpect(content().string(not(containsString("Pending approvals"))));
        mvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Register as a student")));
    }
}
