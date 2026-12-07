import { describe, expect, it } from "vitest";
import { formatRemainingTime, validateQuestionInput } from "./examUtils";

describe("Teacher & Student Exam Utilities", () => {
  describe("validateQuestionInput", () => {
    it("accepts valid MCQ question", () => {
      expect(
        validateQuestionInput("What is 2+2?", "MCQ", ["3", "4", "5"], "4", 5)
      ).toBeNull();
    });

    it("rejects MCQ with fewer than 2 options", () => {
      expect(
        validateQuestionInput("What is 2+2?", "MCQ", ["4"], "4", 5)
      ).toContain("at least 2 options");
    });

    it("rejects MCQ when correctAnswer is not in options", () => {
      expect(
        validateQuestionInput("What is 2+2?", "MCQ", ["3", "5"], "4", 5)
      ).toContain("match one of the MCQ options");
    });

    it("validates TRUE_FALSE answers", () => {
      expect(validateQuestionInput("Earth is round.", "TRUE_FALSE", [], "true", 2)).toBeNull();
      expect(validateQuestionInput("Earth is round.", "TRUE_FALSE", [], "maybe", 2)).toContain("'true' or 'false'");
    });

    it("accepts ESSAY without answer key", () => {
      expect(validateQuestionInput("Explain photosynthesis.", "ESSAY", [], "", 20)).toBeNull();
    });
  });

  describe("formatRemainingTime", () => {
    it("formats mm:ss and hh:mm:ss accurately", () => {
      const base = new Date("2026-12-07T10:00:00Z").getTime();
      expect(formatRemainingTime("2026-12-07T10:05:30Z", base)).toBe("05:30");
      expect(formatRemainingTime("2026-12-07T11:02:05Z", base)).toBe("01:02:05");
      expect(formatRemainingTime("2026-12-07T09:55:00Z", base)).toBe("00:00");
    });
  });
});
