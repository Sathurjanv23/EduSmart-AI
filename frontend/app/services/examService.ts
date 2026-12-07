import { apiRequest } from "./apiService";
import { Exam, ExamAttempt, Question } from "@/app/types/api";

export const getExamsByClass = (classId: string) =>
  apiRequest<Exam[]>(`/exams/class/${encodeURIComponent(classId)}`);

export type CreateExamInput = Omit<Exam, "id" | "status"> & { description: string };

export const createExam = (input: CreateExamInput) =>
  apiRequest<Exam>("/exams", { method: "POST", body: input });

export const publishExam = (examId: string) =>
  apiRequest<Exam>(`/exams/${encodeURIComponent(examId)}/publish`, { method: "POST" });

// Question Bank
export const getQuestionsByExam = (examId: string) =>
  apiRequest<Question[]>(`/questions/exam/${encodeURIComponent(examId)}`);

export const createQuestion = (input: Omit<Question, "id">) =>
  apiRequest<Question>("/questions", { method: "POST", body: input });

export const deleteQuestion = (questionId: string) =>
  apiRequest<string>(`/questions/${encodeURIComponent(questionId)}`, { method: "DELETE" });

// Exam Attempts & Grading
export const startExamAttempt = (examId: string) =>
  apiRequest<ExamAttempt>(`/exam-attempts/exam/${encodeURIComponent(examId)}/start`, {
    method: "POST",
  });

export const saveExamAnswers = (attemptId: string, answers: Record<string, string>) =>
  apiRequest<ExamAttempt>(`/exam-attempts/${encodeURIComponent(attemptId)}/answers`, {
    method: "PUT",
    body: answers,
  });

export const submitExamAttempt = (attemptId: string) =>
  apiRequest<ExamAttempt>(`/exam-attempts/${encodeURIComponent(attemptId)}/submit`, {
    method: "POST",
  });

export const getMyExamAttempts = () =>
  apiRequest<ExamAttempt[]>("/exam-attempts/mine");

export const getPublishedExamAttemptsByStudent = (studentId: string) =>
  apiRequest<ExamAttempt[]>(`/exam-attempts/student/${encodeURIComponent(studentId)}/published`);

export const getExamAttempts = (examId: string) =>
  apiRequest<ExamAttempt[]>(`/exam-attempts/exam/${encodeURIComponent(examId)}`);

export const gradeExamAttempt = (
  attemptId: string,
  payload: {
    questionScores?: Record<string, number>;
    questionFeedback?: Record<string, string>;
    teacherFeedback?: string;
  }
) =>
  apiRequest<ExamAttempt>(`/exam-attempts/${encodeURIComponent(attemptId)}/grade`, {
    method: "PATCH",
    body: payload,
  });

export const publishExamResults = (examId: string) =>
  apiRequest<{ examId: string; publishedCount: number }>(
    `/exam-attempts/exam/${encodeURIComponent(examId)}/publish`,
    { method: "POST" }
  );
