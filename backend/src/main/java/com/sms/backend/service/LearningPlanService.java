package com.sms.backend.service;

import com.sms.backend.dto.AcademicInsightResponse;
import com.sms.backend.dto.LearningAnalyticsResponse;
import com.sms.backend.dto.LearningGoalRequest;
import com.sms.backend.dto.StudyActivityRequest;
import com.sms.backend.dto.StudyAssistantRequest;
import com.sms.backend.dto.StudyAssistantResponse;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.LearningGoal;
import com.sms.backend.model.LearningPlan;
import com.sms.backend.model.StudyActivity;
import com.sms.backend.repository.LearningGoalRepository;
import com.sms.backend.repository.LearningPlanRepository;
import com.sms.backend.repository.StudyActivityRepository;
import com.sms.backend.security.TenantContext;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class LearningPlanService {

    private final LearningPlanRepository planRepository;
    private final LearningGoalRepository goalRepository;
    private final StudyActivityRepository activityRepository;
    private final PerformanceIntelligenceService intelligenceService;

    public LearningPlanService(
            LearningPlanRepository planRepository,
            LearningGoalRepository goalRepository,
            StudyActivityRepository activityRepository,
            PerformanceIntelligenceService intelligenceService) {
        this.planRepository = planRepository;
        this.goalRepository = goalRepository;
        this.activityRepository = activityRepository;
        this.intelligenceService = intelligenceService;
    }

    public LearningPlan generatePlan(String studentId, int weeklyHoursTarget) {
        AcademicInsightResponse insight = intelligenceService.evaluateStudent(studentId);
        String schoolId = insight.schoolId() != null ? insight.schoolId() : TenantContext.getSchoolId();

        List<String> priorities = insight.subjectAverages().entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.naturalOrder()))
                .map(Map.Entry::getKey)
                .toList();

        List<LearningPlan> existingPlans = getPlansForStudent(studentId);
        for (LearningPlan existing : existingPlans) {
            if ("ACTIVE".equalsIgnoreCase(existing.getStatus())) {
                existing.setStatus("SUPERSEDED");
                existing.setUpdatedAt(Instant.now());
                planRepository.save(existing);
            }
        }

        java.util.Set<String> completedSubjects = getActivitiesForStudent(studentId).stream()
                .filter(a -> "COMPLETED".equalsIgnoreCase(a.getStatus()) && a.getSubject() != null)
                .map(a -> a.getSubject().trim().toLowerCase(java.util.Locale.ROOT))
                .collect(java.util.stream.Collectors.toSet());

        LearningPlan plan = new LearningPlan();
        plan.setSchoolId(schoolId);
        plan.setStudentId(studentId);
        plan.setTitle("Personalized Study Plan — " + insight.studentName());
        plan.setSubjectPriorities(priorities);
        plan.setWeeklyHoursTarget(Math.max(1, Math.min(weeklyHoursTarget, 40)));
        plan.setDataCompleteness(insight.dataCompleteness());
        plan.setStatus("ACTIVE");
        plan.setGeneratedAt(Instant.now());
        plan.setUpdatedAt(Instant.now());
        LearningPlan saved = planRepository.save(plan);

        LocalDate start = LocalDate.now();
        List<String> topics = priorities.isEmpty() ? List.of("Core Revision") : priorities;
        int dayOffset = 0;
        for (String subject : topics) {
            if (completedSubjects.contains(subject.trim().toLowerCase(java.util.Locale.ROOT))) {
                continue;
            }
            StudyActivity activity = new StudyActivity();
            activity.setSchoolId(schoolId);
            activity.setStudentId(studentId);
            activity.setPlanId(saved.getId());
            activity.setSubject(subject);
            activity.setTitle("Focused revision: " + subject);
            activity.setPurpose("Strengthen understanding based on published performance indicators");
            activity.setScheduledDate(start.plusDays(dayOffset++));
            activity.setEstimatedMinutes(45);
            activity.setStatus("PLANNED");
            activityRepository.save(activity);
        }

        return saved;
    }

    public List<LearningPlan> getPlansForStudent(String studentId) {
        String schoolId = TenantContext.getSchoolId();
        return schoolId != null
                ? planRepository.findByStudentIdAndSchoolIdOrderByGeneratedAtDesc(studentId, schoolId)
                : planRepository.findByStudentIdOrderByGeneratedAtDesc(studentId);
    }

    public LearningGoal createGoal(String studentId, LearningGoalRequest request) {
        AcademicInsightResponse insight = intelligenceService.evaluateStudent(studentId);
        LearningGoal goal = new LearningGoal();
        goal.setSchoolId(insight.schoolId() != null ? insight.schoolId() : TenantContext.getSchoolId());
        goal.setStudentId(studentId);
        goal.setSubject(request.subject().trim());
        goal.setTitle(request.title().trim());
        goal.setTargetDescription(request.targetDescription());
        goal.setTargetDate(request.targetDate());
        goal.setPriority(request.priority() != null && !request.priority().isBlank() ? request.priority().trim() : "MEDIUM");
        goal.setStatus(request.status() != null && !request.status().isBlank() ? request.status().trim() : "ACTIVE");
        goal.setCreatedAt(LocalDateTime.now());
        goal.setUpdatedAt(LocalDateTime.now());
        return goalRepository.save(goal);
    }

    public List<LearningGoal> getGoalsForStudent(String studentId) {
        String schoolId = TenantContext.getSchoolId();
        return schoolId != null
                ? goalRepository.findByStudentIdAndSchoolIdOrderByCreatedAtDesc(studentId, schoolId)
                : goalRepository.findByStudentIdOrderByCreatedAtDesc(studentId);
    }

    public StudyActivity createActivity(String studentId, StudyActivityRequest request) {
        AcademicInsightResponse insight = intelligenceService.evaluateStudent(studentId);
        StudyActivity activity = new StudyActivity();
        activity.setSchoolId(insight.schoolId() != null ? insight.schoolId() : TenantContext.getSchoolId());
        activity.setStudentId(studentId);
        activity.setSubject(request.subject().trim());
        activity.setTitle(request.title().trim());
        activity.setPurpose(request.purpose() != null ? request.purpose().trim() : "Custom scheduled study session");
        activity.setScheduledDate(request.scheduledDate() != null ? request.scheduledDate() : LocalDate.now());
        int mins = request.estimatedMinutes() != null ? request.estimatedMinutes() : 45;
        activity.setEstimatedMinutes(Math.max(5, Math.min(mins, 300)));
        activity.setStatus("PLANNED");
        activity.setCreatedAt(LocalDateTime.now());
        activity.setUpdatedAt(LocalDateTime.now());
        return activityRepository.save(activity);
    }

    public List<StudyActivity> getActivitiesForStudent(String studentId) {
        String schoolId = TenantContext.getSchoolId();
        return schoolId != null
                ? activityRepository.findByStudentIdAndSchoolIdOrderByScheduledDateAsc(studentId, schoolId)
                : activityRepository.findByStudentIdOrderByScheduledDateAsc(studentId);
    }

    public LearningPlan getPlanById(String planId) {
        String schoolId = TenantContext.getSchoolId();
        return (schoolId != null
                ? planRepository.findByIdAndSchoolId(planId, schoolId)
                : planRepository.findById(planId))
                .orElseThrow(() -> ApiException.notFound("Learning plan"));
    }

    public LearningPlan updateWeeklyHours(String planId, int weeklyHours) {
        if (weeklyHours < 1 || weeklyHours > 40) {
            throw ApiException.badRequest("INVALID_WEEKLY_HOURS", "Weekly study hours target must be between 1 and 40.");
        }
        LearningPlan plan = getPlanById(planId);
        plan.setWeeklyHoursTarget(weeklyHours);
        plan.setUpdatedAt(Instant.now());
        return planRepository.save(plan);
    }

    public StudyActivity getActivityById(String activityId) {
        String schoolId = TenantContext.getSchoolId();
        return (schoolId != null
                ? activityRepository.findByIdAndSchoolId(activityId, schoolId)
                : activityRepository.findById(activityId))
                .orElseThrow(() -> ApiException.notFound("Study activity"));
    }

    public LearningGoal getGoalById(String goalId) {
        String schoolId = TenantContext.getSchoolId();
        return (schoolId != null
                ? goalRepository.findByIdAndSchoolId(goalId, schoolId)
                : goalRepository.findById(goalId))
                .orElseThrow(() -> ApiException.notFound("Learning goal"));
    }

    private static final java.util.Set<String> ALLOWED_ACTIVITY_STATUSES =
            java.util.Set.of("PLANNED", "IN_PROGRESS", "COMPLETED", "SKIPPED", "RESCHEDULED");
    private static final java.util.Set<String> ALLOWED_GOAL_STATUSES =
            java.util.Set.of("ACTIVE", "COMPLETED", "PAUSED", "CANCELLED");

    public StudyActivity updateActivityStatus(String activityId, String status) {
        if (status == null || status.isBlank()) {
            throw ApiException.badRequest("INVALID_STATUS", "Activity status is required.");
        }
        String normalized = status.trim().toUpperCase(java.util.Locale.ROOT);
        if (!ALLOWED_ACTIVITY_STATUSES.contains(normalized)) {
            throw ApiException.badRequest("INVALID_STATUS", "Unsupported study activity status: " + status);
        }
        StudyActivity activity = getActivityById(activityId);
        activity.setStatus(normalized);
        if ("COMPLETED".equals(normalized)) {
            activity.setCompletedAt(LocalDateTime.now());
        }
        activity.setUpdatedAt(LocalDateTime.now());
        return activityRepository.save(activity);
    }

    public LearningGoal updateGoalStatus(String goalId, String status) {
        if (status == null || status.isBlank()) {
            throw ApiException.badRequest("INVALID_STATUS", "Goal status is required.");
        }
        String normalized = status.trim().toUpperCase(java.util.Locale.ROOT);
        if (!ALLOWED_GOAL_STATUSES.contains(normalized)) {
            throw ApiException.badRequest("INVALID_STATUS", "Unsupported learning goal status: " + status);
        }
        LearningGoal goal = getGoalById(goalId);
        goal.setStatus(normalized);
        goal.setUpdatedAt(LocalDateTime.now());
        return goalRepository.save(goal);
    }

    public StudyActivity rescheduleActivity(String activityId, LocalDate newDate) {
        if (newDate == null) {
            throw ApiException.badRequest("INVALID_DATE", "Scheduled date is required.");
        }
        StudyActivity activity = getActivityById(activityId);
        activity.setScheduledDate(newDate);
        activity.setStatus("RESCHEDULED");
        activity.setUpdatedAt(LocalDateTime.now());
        return activityRepository.save(activity);
    }

    public void deleteGoal(String goalId) {
        LearningGoal goal = getGoalById(goalId);
        goalRepository.delete(goal);
    }

    public void deleteActivity(String activityId) {
        StudyActivity activity = getActivityById(activityId);
        activityRepository.delete(activity);
    }

    public StudyAssistantResponse askStudyAssistant(String studentId, StudyAssistantRequest request) {
        if (request == null || request.prompt() == null || request.prompt().isBlank()) {
            throw ApiException.badRequest("INVALID_PROMPT", "Study assistant prompt is required.");
        }
        AcademicInsightResponse insight = intelligenceService.evaluateStudent(studentId);
        List<LearningGoal> goals = getGoalsForStudent(studentId);

        List<String> steps = new ArrayList<>();
        if (!insight.recommendations().isEmpty()) {
            steps.addAll(insight.recommendations());
        }
        if (!goals.isEmpty()) {
            steps.add("Align this session with your active goal: " + goals.get(0).getTitle());
        }
        if (steps.isEmpty()) {
            steps.add("Break \"" + request.prompt().trim() + "\" into a 25-minute review and 15-minute practice block.");
        }

        String guidance = "Study guidance for \"" + request.prompt().trim()
                + "\" based on your current academic profile (" + insight.dataCompleteness() + " data): "
                + insight.explanation();

        return new StudyAssistantResponse(
                studentId,
                guidance,
                steps,
                "RULE_BASED_GUIDANCE",
                Instant.now()
        );
    }

    public LearningAnalyticsResponse getSchoolLearningAnalytics() {
        String schoolId = TenantContext.getSchoolId();
        List<LearningPlan> plans = schoolId != null
                ? planRepository.findBySchoolId(schoolId)
                : planRepository.findAll();
        List<LearningGoal> goals = schoolId != null
                ? goalRepository.findBySchoolId(schoolId)
                : goalRepository.findAll();
        List<StudyActivity> activities = schoolId != null
                ? activityRepository.findBySchoolId(schoolId)
                : activityRepository.findAll();

        long completedGoals = goals.stream().filter(g -> "COMPLETED".equalsIgnoreCase(g.getStatus())).count();
        long completedActivities = activities.stream().filter(a -> "COMPLETED".equalsIgnoreCase(a.getStatus())).count();

        return new LearningAnalyticsResponse(
                schoolId,
                plans.size(),
                goals.size(),
                completedGoals,
                activities.size(),
                completedActivities,
                Instant.now()
        );
    }
}
