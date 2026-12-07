package com.sms.backend.service;

import com.mongodb.client.result.UpdateResult;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Idempotent migration service for backfilling {@code schoolId} onto legacy
 * single-tenant documents across core school-owned collections.
 */
@Service
public class TenantMigrationService {

    private static final List<String> TENANT_COLLECTIONS = List.of(
        "students",
        "marks",
        "assignments",
        "exams",
        "timetables"
    );

    private final MongoTemplate mongoTemplate;

    public TenantMigrationService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public record MigrationReport(boolean dryRun, String defaultSchoolId, Map<String, Long> collectionCounts, long totalAffected) {}

    /**
     * Counts legacy documents missing {@code schoolId} without modifying data.
     */
    public MigrationReport dryRunMigration(String defaultSchoolId) {
        validateSchoolId(defaultSchoolId);
        Map<String, Long> counts = new LinkedHashMap<>();
        long total = 0;
        Query missingSchoolId = missingSchoolIdQuery();
        for (String collection : TENANT_COLLECTIONS) {
            long count = mongoTemplate.count(missingSchoolId, collection);
            counts.put(collection, count);
            total += count;
        }
        return new MigrationReport(true, defaultSchoolId, counts, total);
    }

    /**
     * Idempotently sets {@code schoolId} on all documents where {@code schoolId} is missing or null.
     */
    public MigrationReport executeBackfill(String defaultSchoolId) {
        validateSchoolId(defaultSchoolId);
        Map<String, Long> counts = new LinkedHashMap<>();
        long total = 0;
        Query missingSchoolId = missingSchoolIdQuery();
        Update setSchoolId = new Update().set("schoolId", defaultSchoolId);
        for (String collection : TENANT_COLLECTIONS) {
            UpdateResult result = mongoTemplate.updateMulti(missingSchoolId, setSchoolId, collection);
            long modified = result.getModifiedCount();
            counts.put(collection, modified);
            total += modified;
        }
        return new MigrationReport(false, defaultSchoolId, counts, total);
    }

    private Query missingSchoolIdQuery() {
        return new Query(new Criteria().orOperator(
            Criteria.where("schoolId").exists(false),
            Criteria.where("schoolId").is(null)
        ));
    }

    private void validateSchoolId(String defaultSchoolId) {
        if (defaultSchoolId == null || defaultSchoolId.isBlank()) {
            throw new IllegalArgumentException("defaultSchoolId must not be null or blank");
        }
    }
}
