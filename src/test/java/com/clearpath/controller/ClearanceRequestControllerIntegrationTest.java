package com.clearpath.controller;

import com.clearpath.IntegrationTestSupport;
import com.clearpath.entity.StudentType;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ClearanceRequestControllerIntegrationTest extends IntegrationTestSupport {
    private static final String INPUT = """
            {"reason":"Finished the semester"}
            """;

    @Test
    void residentGetsFourStepsAndOnlyOneActiveRequest() throws Exception {
        var student = user(student(StudentType.RESIDENT).getEmail()).roles("STUDENT");
        mvc.perform(post("/api/requests").with(student).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(INPUT))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.steps.length()").value(4))
                .andExpect(jsonPath("$.steps[0].departmentCode").value("DEPT"))
                .andExpect(jsonPath("$.steps[3].departmentCode").value("HALL"));
        mvc.perform(post("/api/requests").with(student).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(INPUT))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/requests/my").with(student)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void studentCanSendMessageToOneSelectedDepartment() throws Exception {
        var student = user(student(StudentType.NON_RESIDENT).getEmail()).roles("STUDENT");
        long libraryId = departments.findByCode("LIB").orElseThrow().getId();

        var result = mvc.perform(post("/api/requests").with(student).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"reason":"Please confirm my library dues are cleared.","departmentId":%d}
                                """.formatted(libraryId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reason").value("Please confirm my library dues are cleared."))
                .andExpect(jsonPath("$.steps.length()").value(1))
                .andExpect(jsonPath("$.steps[0].departmentCode").value("LIB"))
                .andExpect(jsonPath("$.steps[0].stepOrder").value(1))
                .andReturn();

        var officer = officer("LIB");
        long stepId = body(result).path("steps").get(0).path("id").asLong();
        mvc.perform(get("/api/approvals/pending").with(user(officer.getEmail()).roles("OFFICER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reason").value("Please confirm my library dues are cleared."));
        mvc.perform(post("/api/approvals/{stepId}/approve", stepId)
                        .with(user(officer.getEmail()).roles("OFFICER")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestStatus").value("APPROVED"));
    }

    @Test
    void studentCannotTargetUnknownDepartment() throws Exception {
        var student = user(student(StudentType.NON_RESIDENT).getEmail()).roles("STUDENT");

        mvc.perform(post("/api/requests").with(student).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"reason":"Please review my request.","departmentId":999999}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Selected department is unavailable"));
    }

    @Test
    void studentCanEditAndCancelSubmittedRequestAndThenSubmitAgain() throws Exception {
        var student = user(student(StudentType.NON_RESIDENT).getEmail()).roles("STUDENT");
        long id = create(student);
        mvc.perform(put("/api/requests/{id}", id).with(student).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"reason":"Updated reason"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reason").value("Updated reason"));
        mvc.perform(delete("/api/requests/{id}", id).with(student).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/requests/{id}", id).with(student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.completedAt").exists());
        mvc.perform(delete("/api/requests/{id}", id).with(student).with(csrf())).andExpect(status().isConflict());
        assertThat(create(student)).isNotEqualTo(id);
    }

    @Test
    void anotherStudentCannotReadOrChangeRequest() throws Exception {
        var owner = user(student(StudentType.NON_RESIDENT).getEmail()).roles("STUDENT");
        var other = user(student(StudentType.RESIDENT).getEmail()).roles("STUDENT");
        long id = create(owner);
        mvc.perform(get("/api/requests/{id}", id).with(other)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/requests/{id}", id).with(other).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/api/requests/my").with(other)).andExpect(content().json("[]"));
    }

    @Test
    void simultaneousSubmissionsLeaveExactlyOneActiveRequest() throws Exception {
        String email = student(StudentType.NON_RESIDENT).getEmail();
        var start = new CountDownLatch(1);
        Callable<Integer> submit = () -> {
            start.await();
            return mvc.perform(post("/api/requests").with(user(email).roles("STUDENT")).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(INPUT)).andReturn().getResponse().getStatus();
        };
        var pool = Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(submit);
            var second = pool.submit(submit);
            start.countDown();
            assertThat(new Integer[]{first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)})
                    .containsExactlyInAnyOrder(201, 409);
        } finally {
            pool.shutdownNow();
        }
    }

    private long create(UserRequestPostProcessor student) throws Exception {
        var result = mvc.perform(post("/api/requests").with(student).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(INPUT))
                .andExpect(status().isCreated()).andReturn();
        return body(result).get("id").asLong();
    }
}
