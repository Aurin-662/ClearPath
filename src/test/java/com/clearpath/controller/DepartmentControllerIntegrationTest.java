package com.clearpath.controller;

import com.clearpath.IntegrationTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DepartmentControllerIntegrationTest extends IntegrationTestSupport {
    @Test
    void studentCanReadSeededDepartmentsButCannotWrite() throws Exception {
        mvc.perform(get("/api/departments").with(user("student").roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].code", hasItems("DEPT", "LIB", "ACC", "HALL")));
        mvc.perform(post("/api/departments").with(user("student").roles("STUDENT")).with(csrf()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void adminCanCreateReadUpdateAndDeleteAnUnusedDepartment() throws Exception {
        var admin = user("admin").roles("ADMIN");
        var created = mvc.perform(post("/api/departments").with(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Art","code":"art","stepOrder":5,"active":true}
                                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.code").value("ART")).andReturn();
        long id = body(created).get("id").asLong();
        mvc.perform(get("/api/departments/{id}", id).with(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Art"));
        mvc.perform(put("/api/departments/{id}", id).with(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Fine Arts","code":"ART","stepOrder":7,"active":false}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mvc.perform(delete("/api/departments/{id}", id).with(admin).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/departments/{id}", id).with(admin)).andExpect(status().isNotFound());
    }

    @Test
    void adminWritesRequireCsrfToken() throws Exception {
        mvc.perform(post("/api/departments").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
    }
}
