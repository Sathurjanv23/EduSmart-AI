package com.sms.backend.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TenantRolloutGuardTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("School switching is blocked by default when app.multi-tenant.enabled=false")
    @WithMockUser(username = "teacher@school.test", authorities = { "TEACHER" })
    void switchSchoolBlockedWhenMultiTenantDisabled() throws Exception {
        mockMvc.perform(post("/api/tenants/switch/school-A").with(csrf()))
                .andExpect(status().isForbidden());
    }
}
