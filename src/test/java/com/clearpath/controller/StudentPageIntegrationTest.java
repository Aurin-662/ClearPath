package com.clearpath.controller;

import com.clearpath.IntegrationTestSupport;
import com.clearpath.entity.StudentType;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StudentPageIntegrationTest extends IntegrationTestSupport {
    @Test
    void studentPageRendersProgressAndCancellationForSubmittedRequest() throws Exception {
        var account = student(StudentType.RESIDENT);
        mvc.perform(post("/api/requests").with(user(account.getEmail()).roles("STUDENT")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"reason":"Campus checkout"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(get("/student").session(login(account.getEmail(), PASSWORD))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Campus checkout")))
                .andExpect(content().string(containsString("Residence Hall")))
                .andExpect(content().string(containsString("All departments (full clearance)")))
                .andExpect(content().string(containsString("Library")))
                .andExpect(content().string(containsString("Cancel request")));
    }
}
