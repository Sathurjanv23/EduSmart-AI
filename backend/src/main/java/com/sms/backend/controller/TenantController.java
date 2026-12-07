package com.sms.backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.SchoolMembership;
import com.sms.backend.security.TenantAccessService;
import com.sms.backend.security.TenantContext;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {

    private final TenantAccessService tenantAccessService;
    private final boolean multiTenantEnabled;

    public TenantController(
            TenantAccessService tenantAccessService,
            @Value("${app.multi-tenant.enabled:false}") boolean multiTenantEnabled) {
        this.tenantAccessService = tenantAccessService;
        this.multiTenantEnabled = multiTenantEnabled;
    }

    @GetMapping("/my-schools")
    public List<SchoolMembership> getMySchools(Authentication authentication) {
        return tenantAccessService.getActiveMemberships(authentication.getName());
    }

    @PostMapping("/switch/{schoolId}")
    public Map<String, String> switchSchool(
            @PathVariable String schoolId,
            Authentication authentication) {
        if (!multiTenantEnabled) {
            throw ApiException.forbidden("Multi-tenant school switching is disabled until migration is verified.");
        }
        SchoolMembership membership = tenantAccessService.requireActiveMembership(
                authentication.getName(), schoolId);
        TenantContext.setSchoolId(membership.getSchoolId());
        return Map.of(
                "schoolId", membership.getSchoolId(),
                "role", membership.getRole(),
                "status", "SWITCHED"
        );
    }
}
