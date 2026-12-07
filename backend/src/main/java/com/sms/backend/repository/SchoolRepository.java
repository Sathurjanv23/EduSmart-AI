package com.sms.backend.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.sms.backend.model.School;

public interface SchoolRepository extends MongoRepository<School, String> {
    Optional<School> findByCodeIgnoreCase(String code);
}
