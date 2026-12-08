package com.sms.backend.service;

import com.sms.backend.dto.FileUploadResponse;
import com.sms.backend.exception.ApiException;
import com.sms.backend.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TenantFileStorageServiceTest {

    @TempDir
    Path tempDir;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void storePrefixesFileNameWithActiveTenantAndBlocksCrossTenantLoad() {
        FileStorageService storageService = new FileStorageService(
                tempDir.toString(), 10485760L, "pdf,png,jpg,jpeg,doc,docx,txt");

        TenantContext.setSchoolId("school-a");
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "hello".getBytes());
        FileUploadResponse uploaded = storageService.store(file);

        assertTrue(uploaded.fileName().startsWith("school-a__"));
        assertNotNull(storageService.loadAsResource(uploaded.fileName()));

        TenantContext.setSchoolId("school-b");
        assertThrows(ApiException.class, () -> storageService.loadAsResource(uploaded.fileName()));
        assertThrows(ApiException.class, () -> storageService.delete(uploaded.fileName()));
    }
}
