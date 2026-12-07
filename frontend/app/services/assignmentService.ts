import { apiRequest } from "./apiService";
import {
  Assignment,
  AssignmentSubmission,
  PublishAssignmentGradesInput,
  PublishAssignmentGradesResponse,
  UploadResponse,
} from "@/app/types/api";

export interface CreateAssignmentInput {
  title: string;
  description: string;
  classId: string;
  subject: string;
  dueDate: string;
  maxMarks: number;
}

export const getAssignments = () => apiRequest<Assignment[]>("/assignments");
export const getAvailableAssignments = () => apiRequest<Assignment[]>("/assignments/available");
export const getAssignmentsByStudent = (studentId: string) => apiRequest<Assignment[]>(`/assignments/student/${encodeURIComponent(studentId)}`);
export const getMySubmissions = () => apiRequest<AssignmentSubmission[]>("/assignments/submissions/mine");
export const getStudentSubmissions = (studentId: string) =>
  apiRequest<AssignmentSubmission[]>(`/assignments/submissions/student/${encodeURIComponent(studentId)}`);
export const createAssignment = (input: CreateAssignmentInput) => apiRequest<Assignment>("/assignments", { method: "POST", body: input });
export const submitAssignment = (input: { assignmentId: string; submissionText?: string; submissionFileUrl?: string }) => apiRequest<AssignmentSubmission>("/assignments/submissions", { method: "POST", body: input });
export const getAssignmentSubmissions = (assignmentId: string, status?: string) => {
  const query = status ? `?status=${encodeURIComponent(status)}` : "";
  return apiRequest<AssignmentSubmission[]>(
    `/assignments/submissions/assignment/${encodeURIComponent(assignmentId)}${query}`
  );
};
export const markSubmissionUnderReview = (submissionId: string) =>
  apiRequest<AssignmentSubmission>(
    `/assignments/submissions/${encodeURIComponent(submissionId)}/review`,
    { method: "PATCH" }
  );
export const gradeSubmission = (submissionId: string, input: { marks: number; feedback: string }) =>
  apiRequest<AssignmentSubmission>(
    `/assignments/submissions/${encodeURIComponent(submissionId)}/grade`,
    { method: "PATCH", body: input }
  );
export const publishAssignmentGrades = (payload: PublishAssignmentGradesInput) =>
  apiRequest<PublishAssignmentGradesResponse>("/assignments/submissions/publish", {
    method: "POST",
    body: payload,
  });
export const uploadAssignmentFile = (file: File) => {
  const formData = new FormData();
  formData.append("file", file);
  return apiRequest<UploadResponse>("/upload", { method: "POST", body: formData });
};
