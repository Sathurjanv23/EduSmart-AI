package com.sms.backend.service;

import com.mongodb.client.result.UpdateResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantMigrationServiceTest {

    @Mock
    private MongoTemplate mongoTemplate;

    private TenantMigrationService migrationService;

    @BeforeEach
    void setUp() {
        migrationService = new TenantMigrationService(mongoTemplate);
    }

    @Test
    void dryRunMigrationCountsWithoutModifying() {
        when(mongoTemplate.count(any(Query.class), anyString())).thenReturn(3L);

        TenantMigrationService.MigrationReport report = migrationService.dryRunMigration("school-default");

        assertTrue(report.dryRun());
        assertEquals("school-default", report.defaultSchoolId());
        assertEquals(15L, report.totalAffected());
        assertEquals(5, report.collectionCounts().size());
        verify(mongoTemplate, never()).updateMulti(any(Query.class), any(Update.class), anyString());
    }

    @Test
    void executeBackfillUpdatesMissingSchoolIdsIdempotently() {
        when(mongoTemplate.updateMulti(any(Query.class), any(Update.class), anyString()))
            .thenReturn(UpdateResult.acknowledged(2L, 2L, null))
            .thenReturn(UpdateResult.acknowledged(2L, 2L, null))
            .thenReturn(UpdateResult.acknowledged(2L, 2L, null))
            .thenReturn(UpdateResult.acknowledged(2L, 2L, null))
            .thenReturn(UpdateResult.acknowledged(2L, 2L, null))
            .thenReturn(UpdateResult.acknowledged(0L, 0L, null));

        TenantMigrationService.MigrationReport firstRun = migrationService.executeBackfill("school-default");
        assertFalse(firstRun.dryRun());
        assertEquals(10L, firstRun.totalAffected());

        TenantMigrationService.MigrationReport secondRun = migrationService.executeBackfill("school-default");
        assertEquals(0L, secondRun.totalAffected());
    }

    @Test
    void rejectsBlankSchoolId() {
        assertThrows(IllegalArgumentException.class, () -> migrationService.dryRunMigration("  "));
        assertThrows(IllegalArgumentException.class, () -> migrationService.executeBackfill(null));
    }
}
