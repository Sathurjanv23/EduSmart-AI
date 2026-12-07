export function validateQuestionInput(
  questionText: string,
  questionType: "MCQ" | "TRUE_FALSE" | "ESSAY" | "SHORT_ANSWER",
  options: string[],
  correctAnswer: string,
  marks: number
): string | null {
  if (!questionText.trim() || questionText.trim().length < 3) {
    return "Question text must be at least 3 characters.";
  }
  if (!Number.isInteger(marks) || marks < 1 || marks > 500) {
    return "Marks must be a whole number between 1 and 500.";
  }
  if (questionType === "MCQ") {
    const validOpts = options.map((o) => o.trim()).filter(Boolean);
    if (validOpts.length < 2) {
      return "MCQ questions require at least 2 options.";
    }
    if (!correctAnswer.trim() || !validOpts.includes(correctAnswer.trim())) {
      return "Correct answer must match one of the MCQ options.";
    }
  }
  if (questionType === "TRUE_FALSE") {
    const norm = correctAnswer.trim().toLowerCase();
    if (norm !== "true" && norm !== "false") {
      return "True/False answer must be 'true' or 'false'.";
    }
  }
  return null;
}

export function formatRemainingTime(deadlineIso: string, nowMs: number = Date.now()): string {
  const endMs = new Date(deadlineIso).getTime();
  if (Number.isNaN(endMs)) return "00:00";
  const diffSec = Math.max(0, Math.floor((endMs - nowMs) / 1000));
  const hrs = Math.floor(diffSec / 3600);
  const mins = Math.floor((diffSec % 3600) / 60);
  const secs = diffSec % 60;
  if (hrs > 0) {
    return `${String(hrs).padStart(2, "0")}:${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
  }
  return `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
}
