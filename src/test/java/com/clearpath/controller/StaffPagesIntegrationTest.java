package com.clearpath.controller;

import com.clearpath.IntegrationTestSupport;
import com.clearpath.entity.StudentType;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StaffPagesIntegrationTest extends IntegrationTestSupport {
    @Test
    void officerSeesDecisionFormsForPendingStep() throws Exception {
        var student = student(StudentType.NON_RESIDENT);
        mvc.perform(post("/api/requests").with(user(student.getEmail()).roles("STUDENT")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"reason":"Officer UI test"}
                                """))
                .andExpect(status().isCreated());
        var officer = officer("DEPT");
        mvc.perform(get("/officer").session(login(officer.getEmail(), PASSWORD))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Officer UI test")))
                .andExpect(content().string(containsString("data-requires-remark")))
                .andExpect(content().string(not(containsString(">Administration</a>"))));
    }

    @Test
    void adminPageRendersStatsAndManagementForms() throws Exception {
        mvc.perform(get("/admin").session(login("admin@example.test", "test-only-admin-password")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Statistics")))
                .andExpect(content().string(containsString("Add department")))
                .andExpect(content().string(containsString("Change role")));
    }
}
