import { describe, expect, it } from "vitest";
import {
  filterSubmissions,
  formatSubmissionStatus,
  MAX_FEEDBACK_LENGTH,
  validateSubmissionGrade,
} from "./gradingUtils";
import { AssignmentSubmission } from "@/app/types/api";

describe("Teacher Assignment Grading Workspace Utilities", () => {
  describe("validateSubmissionGrade", () => {
    it("accepts valid positive integer scores", () => {
      const res = validateSubmissionGrade("85", "Well structured.", 100, false);
      expect(res.valid).toBe(true);
      expect(res.marksError).toBeUndefined();
      expect(res.feedbackError).toBeUndefined();
    });

    it("accepts zero (0) as a valid score", () => {
      const res = validateSubmissionGrade("0", "No attempt made.", 100, false);
      expect(res.valid).toBe(true);
      expect(res.marksError).toBeUndefined();
    });

    it("distinguishes empty string from zero and rejects empty score", () => {
      const res = validateSubmissionGrade("", "Feedback", 100, false);
      expect(res.valid).toBe(false);
      expect(res.marksError).toBe("Score is required.");
    });

    it("rejects negative scores", () => {
      const res = validateSubmissionGrade("-5", "Invalid", 100, false);
      expect(res.valid).toBe(false);
      expect(res.marksError).toBe("Score cannot be negative.");
    });

    it("rejects scores exceeding assignment maximum marks", () => {
      const res = validateSubmissionGrade("105", "Too high", 100, false);
      expect(res.valid).toBe(false);
      expect(res.marksError).toBe("Score cannot exceed 100.");
    });

    it("rejects non-integer / decimal scores", () => {
      const res = validateSubmissionGrade("85.5", "Decimal", 100, false);
      expect(res.valid).toBe(false);
      expect(res.marksError).toBe("Score must be a whole number.");
    });

    it("rejects feedback exceeding maximum length", () => {
      const longFeedback = "a".repeat(MAX_FEEDBACK_LENGTH + 1);
      const res = validateSubmissionGrade("80", longFeedback, 100, false);
      expect(res.valid).toBe(false);
      expect(res.feedbackError).toContain(`${MAX_FEEDBACK_LENGTH}`);
    });

    it("enforces read-only immutability for published submissions", () => {
      const res = validateSubmissionGrade("90", "Edit", 100, true);
      expect(res.valid).toBe(false);
      expect(res.marksError).toContain("read-only");
    });
  });

  describe("formatSubmissionStatus", () => {
    it("maps backend lifecycle states to friendly labels", () => {
      expect(formatSubmissionStatus("SUBMITTED").label).toBe("Submitted");
      expect(formatSubmissionStatus("LATE").label).toBe("Submitted Late");
      expect(formatSubmissionStatus("UNDER_REVIEW").label).toBe("Under Review");
      expect(formatSubmissionStatus("GRADED").label).toBe("Draft Graded");
      expect(formatSubmissionStatus("PUBLISHED").label).toBe("Published");
    });
  });

  describe("filterSubmissions", () => {
    const sample: AssignmentSubmission[] = [
      { id: "1", assignmentId: "a1", studentId: "stu-101", submittedAt: "2026-12-01T10:00:00Z", status: "SUBMITTED", submissionText: "Essay 1" },
      { id: "2", assignmentId: "a1", studentId: "stu-102", submittedAt: "2026-12-02T10:00:00Z", status: "LATE", lateSubmission: true, submissionText: "Late essay" },
      { id: "3", assignmentId: "a1", studentId: "stu-103", submittedAt: "2026-12-01T09:00:00Z", status: "GRADED", marksObtained: 88, feedback: "Good" },
      { id: "4", assignmentId: "a1", studentId: "stu-104", submittedAt: "2026-12-01T08:00:00Z", status: "PUBLISHED", published: true, marksObtained: 95, feedback: "Excellent" },
    ];

    it("filters by AWAITING_REVIEW", () => {
      const res = filterSubmissions(sample, "", "AWAITING_REVIEW");
      expect(res.map((s) => s.id)).toEqual(["1", "2"]);
    });

    it("filters by DRAFT_GRADED", () => {
      const res = filterSubmissions(sample, "", "DRAFT_GRADED");
      expect(res.map((s) => s.id)).toEqual(["3"]);
    });

    it("filters by PUBLISHED", () => {
      const res = filterSubmissions(sample, "", "PUBLISHED");
      expect(res.map((s) => s.id)).toEqual(["4"]);
    });

    it("filters by LATE", () => {
      const res = filterSubmissions(sample, "", "LATE");
      expect(res.map((s) => s.id)).toEqual(["2"]);
    });

    it("filters by search query across studentId and submissionText", () => {
      const res = filterSubmissions(sample, "stu-103", "ALL");
      expect(res.map((s) => s.id)).toEqual(["3"]);
    });
  });
});
