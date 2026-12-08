package com.sms.backend.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.sms.backend.dto.AssignmentSubmissionDTO;
import com.sms.backend.dto.AssignmentSubmissionViewDTO;
import com.sms.backend.dto.PublishAssignmentGradesRequest;
import com.sms.backend.dto.PublishAssignmentGradesResponse;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Assignment;
import com.sms.backend.model.AssignmentSubmission;
import com.sms.backend.model.Student;
import com.sms.backend.repository.AssignmentSubmissionRepository;
import com.sms.backend.security.TenantContext;
import com.sms.backend.security.UploadReferenceValidator;

@Service
public class AssignmentSubmissionService {
    private final AssignmentSubmissionRepository submissionRepository;
    private final AssignmentService assignmentService;

    public AssignmentSubmissionService(
            AssignmentSubmissionRepository submissionRepository,
            AssignmentService assignmentService) {
        this.submissionRepository = submissionRepository;
        this.assignmentService = assignmentService;
    }

    public AssignmentSubmission submitAssignment(AssignmentSubmissionDTO dto, Student student) {
        Assignment assignment = assignmentService.requireById(dto.getAssignmentId());
        if (!"ACTIVE".equals(assignment.getStatus())) {
            throw ApiException.conflict("ASSIGNMENT_CLOSED", "This assignment is not accepting submissions");
        }
        if (!assignment.getClassId().equals(student.getStudentClass())) {
            throw ApiException.forbidden("This assignment is not available to the current student");
        }
        boolean hasFile = dto.getSubmissionFileUrl() != null && !dto.getSubmissionFileUrl().isBlank();
        boolean hasText = dto.getSubmissionText() != null && !dto.getSubmissionText().isBlank();
        if (!hasFile && !hasText) {
            throw ApiException.badRequest("EMPTY_SUBMISSION", "Provide submission text or an uploaded file");
        }

        LocalDateTime now = LocalDateTime.now();
        AssignmentSubmission submission = submissionRepository
                .findByAssignmentIdAndStudentId(assignment.getId(), student.getId())
                .orElseGet(() -> {
                    AssignmentSubmission created = new AssignmentSubmission();
                    created.setSchoolId(TenantContext.getSchoolId());
                    created.setAssignmentId(assignment.getId());
                    created.setStudentId(student.getId());
                    created.setCreatedAt(now);
                    return created;
                });
        if ("GRADED".equals(submission.getStatus())
                || "UNDER_REVIEW".equals(submission.getStatus())
                || "PUBLISHED".equals(submission.getStatus())
                || submission.isPublished()) {
            throw ApiException.conflict("SUBMISSION_ALREADY_GRADED",
                    "A submission under review or graded cannot be replaced");
        }
        submission.setSubmissionFileUrl(UploadReferenceValidator.normalizeOptional(dto.getSubmissionFileUrl()));
        submission.setSubmissionText(hasText ? dto.getSubmissionText().trim() : null);
        submission.setSubmittedAt(now);
        submission.setStatus(now.isAfter(assignment.getDueDate()) ? "LATE" : "SUBMITTED");
        submission.setUpdatedAt(now);
        return submissionRepository.save(submission);
    }

    public List<AssignmentSubmission> getSubmissionsByAssignment(String assignmentId) {
        return submissionRepository.findByAssignmentId(assignmentId);
    }

    public List<AssignmentSubmission> getSubmissionsByAssignment(String assignmentId, String statusFilter) {
        List<AssignmentSubmission> submissions = submissionRepository.findByAssignmentId(assignmentId);
        if (statusFilter == null || statusFilter.isBlank()) {
            return submissions;
        }
        String normalized = statusFilter.trim().toUpperCase();
        return submissions.stream()
                .filter(s -> normalized.equals(s.getStatus()))
                .toList();
    }

    public List<AssignmentSubmission> getStudentSubmissions(String studentId) {
        return submissionRepository.findByStudentId(studentId);
    }

    public AssignmentSubmission getStudentSubmissionForAssignment(String assignmentId, String studentId) {
        return submissionRepository.findByAssignmentIdAndStudentId(assignmentId, studentId)
                .orElseThrow(() -> ApiException.notFound("Assignment submission"));
    }

    public AssignmentSubmission requireById(String id) {
        String schoolId = TenantContext.getSchoolId();
        if (schoolId != null) {
            return submissionRepository.findByIdAndSchoolId(id, schoolId)
                    .orElseThrow(() -> ApiException.notFound("Assignment submission"));
        }
        return submissionRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Assignment submission"));
    }

    public AssignmentSubmissionViewDTO toView(AssignmentSubmission submission, boolean includeUnpublishedGrading) {
        Assignment assignment = assignmentService.requireById(submission.getAssignmentId());
        return AssignmentSubmissionViewDTO.from(submission, assignment, includeUnpublishedGrading);
    }

    public AssignmentSubmission markUnderReview(String id) {
        AssignmentSubmission submission = requireById(id);
        if (submission.isPublished() || "PUBLISHED".equals(submission.getStatus())) {
            throw ApiException.conflict("GRADE_ALREADY_PUBLISHED", "Published grades cannot be moved back to review");
        }
        if ("GRADED".equals(submission.getStatus())) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Graded submission cannot transition to UNDER_REVIEW");
        }
        if (!"UNDER_REVIEW".equals(submission.getStatus())) {
            submission.setStatus("UNDER_REVIEW");
            submission.setUpdatedAt(LocalDateTime.now());
            return submissionRepository.save(submission);
        }
        return submission;
    }

    public AssignmentSubmission gradeSubmission(String id, Integer marks, String feedback, String gradedBy) {
        if (marks == null) {
            throw ApiException.badRequest("INVALID_GRADE", "Grade marks are required");
        }
        AssignmentSubmission submission = requireById(id);
        if (submission.isPublished() || "PUBLISHED".equals(submission.getStatus())) {
            throw ApiException.conflict("GRADE_ALREADY_PUBLISHED", "Published grades cannot be overwritten");
        }
        Assignment assignment = assignmentService.requireById(submission.getAssignmentId());
        if (assignment.getMaxMarks() == null || assignment.getMaxMarks() <= 0) {
            throw ApiException.badRequest("INVALID_ASSIGNMENT_MAX_MARKS",
                    "Assignment maximum marks must be configured before grading");
        }
        if (marks < 0 || marks > assignment.getMaxMarks()) {
            throw ApiException.badRequest("INVALID_GRADE", "Grade must be between zero and the assignment maximum");
        }
        String normalizedFeedback = feedback == null || feedback.isBlank() ? null : feedback.trim();
        if (normalizedFeedback != null && normalizedFeedback.length() > 2000) {
            throw ApiException.badRequest("INVALID_FEEDBACK", "Feedback must not exceed 2000 characters");
        }
        LocalDateTime now = LocalDateTime.now();
        submission.setMarksObtained(marks);
        submission.setFeedback(normalizedFeedback);
        submission.setGradedBy(gradedBy);
        submission.setGradedAt(now);
        submission.setStatus("GRADED");
        submission.setUpdatedAt(now);
        return submissionRepository.save(submission);
    }

    /**
     * Publishes graded assignment submissions for an assignment.
     * Supports idempotent retries, explicit partial publication, and audit history.
     */
    public PublishAssignmentGradesResponse publishAssignmentGrades(
            PublishAssignmentGradesRequest request,
            String publishedBy) {
        Assignment assignment = assignmentService.requireById(request.assignmentId());

        List<AssignmentSubmission> candidates;
        if (request.submissionIds() != null && !request.submissionIds().isEmpty()) {
            candidates = new java.util.ArrayList<>();
            for (String subId : request.submissionIds()) {
                AssignmentSubmission sub = requireById(subId);
                if (!assignment.getId().equals(sub.getAssignmentId())) {
                    throw ApiException.badRequest("CONTEXT_MISMATCH",
                            "Submission " + subId + " does not belong to assignment " + assignment.getId());
                }
                candidates.add(sub);
            }
        } else {
            candidates = submissionRepository.findByAssignmentId(assignment.getId());
        }

        if (candidates.isEmpty()) {
            throw ApiException.badRequest("NO_SUBMISSIONS_TO_PUBLISH",
                    "No submissions found to publish for this assignment.");
        }

        List<AssignmentSubmission> toPublish = new java.util.ArrayList<>();
        List<AssignmentSubmission> alreadyPublished = new java.util.ArrayList<>();
        int ungradedCount = 0;

        for (AssignmentSubmission sub : candidates) {
            if ("PUBLISHED".equals(sub.getStatus()) || sub.isPublished()) {
                alreadyPublished.add(sub);
            } else if ("GRADED".equals(sub.getStatus()) && sub.getMarksObtained() != null) {
                toPublish.add(sub);
            } else {
                ungradedCount++;
            }
        }

        if (!request.allowPartial() && ungradedCount > 0) {
            throw ApiException.badRequest("INCOMPLETE_GRADING",
                    "Cannot publish: " + ungradedCount + " submission(s) are not yet graded. "
                            + "Complete all grading or enable partial publication.");
        }

        if (toPublish.isEmpty() && alreadyPublished.isEmpty()) {
            throw ApiException.badRequest("NO_GRADED_SUBMISSIONS",
                    "No graded submissions are ready to publish.");
        }

        LocalDateTime now = LocalDateTime.now();
        for (AssignmentSubmission sub : toPublish) {
            sub.setStatus("PUBLISHED");
            sub.setPublished(true);
            sub.setPublishedAt(now);
            sub.setPublishedBy(publishedBy);
            sub.setUpdatedAt(now);
            sub.getGradingHistory().add(new AssignmentSubmission.GradingHistoryEntry(
                    "PUBLISHED", "PUBLISHED", sub.getMarksObtained(), sub.getFeedback(), publishedBy, now));
        }

        if (!toPublish.isEmpty()) {
            submissionRepository.saveAll(toPublish);
        }

        String summary = toPublish.isEmpty()
                ? "All targeted submissions are already published."
                : "Successfully published grades for " + toPublish.size() + " submission(s).";

        return new PublishAssignmentGradesResponse(
                assignment.getId(),
                toPublish.size(),
                alreadyPublished.size(),
                candidates.size(),
                toPublish.stream().map(AssignmentSubmission::getId).toList(),
                alreadyPublished.stream().map(AssignmentSubmission::getId).toList(),
                summary
        );
    }
}
