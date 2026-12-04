package com.clearpath.controller;

import com.clearpath.IntegrationTestSupport;
import com.clearpath.entity.StudentType;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApprovalControllerIntegrationTest extends IntegrationTestSupport {
    @Test
    void studentCannotUseOfficerQueue() throws Exception {
        mvc.perform(get("/api/approvals/pending").with(user("student").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void nonResidentRouteBecomesApprovedAfterThreeOrderedDecisions() throws Exception {
        var student = user(student(StudentType.NON_RESIDENT).getEmail()).roles("STUDENT");
        var department = officerUser("DEPT");
        var library = officerUser("LIB");
        var accounts = officerUser("ACC");
        var clearance = create(student);
        long id = clearance.get("id").asLong();
        long first = step(clearance, 0);
        long second = step(clearance, 1);
        long third = step(clearance, 2);

        mvc.perform(get("/api/approvals/pending").with(library))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id", not(hasItem((int) second))));
        mvc.perform(post("/api/approvals/{id}/approve", second).with(library).with(csrf()))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/approvals/{id}/approve", first).with(library).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/approvals/{id}/approve", first).with(department).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.requestStatus").value("IN_REVIEW"));
        mvc.perform(delete("/api/requests/{id}", id).with(student).with(csrf()))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/approvals/pending").with(library))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id", hasItem((int) second)));
        mvc.perform(post("/api/approvals/{id}/approve", second).with(library).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.requestStatus").value("IN_REVIEW"));
        mvc.perform(post("/api/approvals/{id}/approve", third).with(accounts).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.requestStatus").value("APPROVED"));
        mvc.perform(get("/api/requests/{id}", id).with(student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completedAt").exists())
                .andExpect(jsonPath("$.steps.length()").value(3))
                .andExpect(jsonPath("$.steps[2].status").value("APPROVED"));
    }

    @Test
    void rejectRequiresRemarkAndPersistsItOnTheStep() throws Exception {
        var student = user(student(StudentType.RESIDENT).getEmail()).roles("STUDENT");
        var department = officerUser("DEPT");
        var clearance = create(student);
        long first = step(clearance, 0);
        mvc.perform(post("/api/approvals/{id}/reject", first).with(department).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"remark":"  "}
                                """))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/approvals/{id}/reject", first).with(department).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"remark":"Dues remain"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.requestStatus").value("REJECTED"));
        mvc.perform(get("/api/requests/{id}", clearance.get("id").asLong()).with(student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.steps[0].remarks[0].message").value("Dues remain"));
        mvc.perform(post("/api/approvals/{id}/approve", first).with(department).with(csrf()))
                .andExpect(status().isConflict());
    }

    private UserRequestPostProcessor officerUser(String code) {
        return user(officer(code).getEmail()).roles("OFFICER");
    }

    private JsonNode create(UserRequestPostProcessor student) throws Exception {
        var result = mvc.perform(post("/api/requests").with(student).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"reason":"Leaving campus"}
                                """))
                .andExpect(status().isCreated()).andReturn();
        return body(result);
    }

    private long step(JsonNode request, int index) {
        return request.get("steps").get(index).get("id").asLong();
    }
}
