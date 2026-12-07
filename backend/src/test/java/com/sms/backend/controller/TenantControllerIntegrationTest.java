package com.sms.backend.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.SchoolMembership;
import com.sms.backend.security.TenantAccessService;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.multi-tenant.enabled=true")
class TenantControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TenantAccessService tenantAccessService;

    @Test
    @DisplayName("Authenticated user lists their active school memberships")
    @WithMockUser(username = "teacher@school.test", authorities = { "TEACHER" })
    void getMySchoolsReturnsActiveMemberships() throws Exception {
        SchoolMembership m = new SchoolMembership();
        m.setId("mem-1");
        m.setUserId("teacher@school.test");
        m.setSchoolId("school-A");
        m.setRole("TEACHER");
        m.setStatus("ACTIVE");

        when(tenantAccessService.getActiveMemberships("teacher@school.test")).thenReturn(List.of(m));

        mockMvc.perform(get("/api/tenants/my-schools"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].schoolId").value("school-A"));
    }

    @Test
    @DisplayName("Authorized user switches active school with CSRF")
    @WithMockUser(username = "teacher@school.test", authorities = { "TEACHER" })
    void switchSchoolSuccess() throws Exception {
        SchoolMembership m = new SchoolMembership();
        m.setSchoolId("school-A");
        m.setRole("TEACHER");
        m.setStatus("ACTIVE");

        when(tenantAccessService.requireActiveMembership("teacher@school.test", "school-A")).thenReturn(m);

        mockMvc.perform(post("/api/tenants/switch/school-A").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schoolId").value("school-A"))
                .andExpect(jsonPath("$.status").value("SWITCHED"));
    }

    @Test
    @DisplayName("Forged school switch without membership is rejected with 403")
    @WithMockUser(username = "teacher@school.test", authorities = { "TEACHER" })
    void switchUnauthorizedSchoolRejected() throws Exception {
        when(tenantAccessService.requireActiveMembership("teacher@school.test", "school-B"))
                .thenThrow(ApiException.forbidden("You do not have membership in this school."));

        mockMvc.perform(post("/api/tenants/switch/school-B").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Unauthenticated request to /api/tenants/my-schools returns 401")
    void unauthenticatedRejected() throws Exception {
        mockMvc.perform(get("/api/tenants/my-schools"))
                .andExpect(status().isUnauthorized());
    }
}
