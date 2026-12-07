import { AssignmentSubmission } from "@/app/types/api";

export type InboxFilter = "ALL" | "AWAITING_REVIEW" | "DRAFT_GRADED" | "PUBLISHED" | "LATE";

export interface GradeValidationResult {
  valid: boolean;
  marksError?: string;
  feedbackError?: string;
}

export const MAX_FEEDBACK_LENGTH = 2000;

/**
 * Validates draft grade inputs against assignment maximum marks and publication immutability.
 * Distinguishes empty string ("") from valid zero ("0").
 */
export function validateSubmissionGrade(
  marksInput: string,
  feedback: string,
  maxMarks: number,
  isPublished: boolean
): GradeValidationResult {
  if (isPublished) {
    return {
      valid: false,
      marksError: "Published grades are read-only and cannot be modified.",
    };
  }

  let marksError: string | undefined;
  const trimmedMarks = marksInput.trim();

  if (trimmedMarks === "") {
    marksError = "Score is required.";
  } else {
    const parsed = Number(trimmedMarks);
    if (!Number.isFinite(parsed) || !Number.isInteger(parsed)) {
      marksError = "Score must be a whole number.";
    } else if (parsed < 0) {
      marksError = "Score cannot be negative.";
    } else if (parsed > maxMarks) {
      marksError = `Score cannot exceed ${maxMarks}.`;
    }
  }

  let feedbackError: string | undefined;
  if (feedback.length > MAX_FEEDBACK_LENGTH) {
    feedbackError = `Feedback must be ${MAX_FEEDBACK_LENGTH} characters or fewer.`;
  }

  return {
    valid: !marksError && !feedbackError,
    marksError,
    feedbackError,
  };
}

export function formatSubmissionStatus(status: string): { label: string; badgeClass: string } {
  switch (status) {
    case "PUBLISHED":
      return {
        label: "Published",
        badgeClass: "bg-emerald-50 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300",
      };
    case "GRADED":
      return {
        label: "Draft Graded",
        badgeClass: "bg-blue-50 text-blue-700 dark:bg-blue-950 dark:text-blue-300",
      };
    case "UNDER_REVIEW":
      return {
        label: "Under Review",
        badgeClass: "bg-indigo-50 text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300",
      };
    case "LATE":
      return {
        label: "Submitted Late",
        badgeClass: "bg-amber-50 text-amber-700 dark:bg-amber-950 dark:text-amber-300",
      };
    case "SUBMITTED":
    default:
      return {
        label: "Submitted",
        badgeClass: "bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300",
      };
  }
}

export function filterSubmissions(
  submissions: AssignmentSubmission[],
  search: string,
  filter: InboxFilter
): AssignmentSubmission[] {
  const query = search.trim().toLowerCase();

  return submissions.filter((sub) => {
    if (filter === "AWAITING_REVIEW") {
      if (sub.status === "GRADED" || sub.status === "PUBLISHED" || sub.published) return false;
    } else if (filter === "DRAFT_GRADED") {
      if (sub.status !== "GRADED" || sub.published) return false;
    } else if (filter === "PUBLISHED") {
      if (sub.status !== "PUBLISHED" && !sub.published) return false;
    } else if (filter === "LATE") {
      if (!sub.lateSubmission && sub.status !== "LATE") return false;
    }

    if (!query) return true;

    const studentMatch = (sub.studentId || "").toLowerCase().includes(query);
    const textMatch = (sub.submissionText || "").toLowerCase().includes(query);
    const statusMatch = (sub.status || "").toLowerCase().includes(query);
    return studentMatch || textMatch || statusMatch;
  });
}
