import { apiRequest } from './apiService';

export type AcademicRiskLevel =
  | 'INSUFFICIENT_DATA'
  | 'NO_WARNING'
  | 'MONITOR'
  | 'ELEVATED_CONCERN';

export interface AcademicInsightResponse {
  studentId: string;
  studentName: string;
  schoolId: string | null;
  classId: string | null;
  averageMarksPercentage: number | null;
  attendanceRatePercentage: number | null;
  publishedMarksCount: number;
  attendanceRecordsCount: number;
  subjectAverages: Record<string, number>;
  riskLevel: AcademicRiskLevel;
  observedIndicators: string[];
  recommendations: string[];
  dataCompleteness: string;
  explanation: string;
  evaluatedAt: string;
}

export interface StudentIntervention {
  id: string;
  schoolId: string | null;
  studentId: string;
  teacherEmail: string;
  title: string;
  actionPlan: string;
  privateNotes: string | null;
  parentSummary: string | null;
  status: string;
  followUpDate: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface InterventionRequest {
  studentId: string;
  title: string;
  actionPlan: string;
  privateNotes?: string;
  parentSummary?: string;
  status?: string;
  followUpDate?: string;
}

export interface SchoolAnalyticsResponse {
  schoolId: string | null;
  totalStudentsEvaluated: number;
  averageMarksPercentage: number | null;
  averageAttendanceRatePercentage: number | null;
  riskDistribution: Record<AcademicRiskLevel, number>;
  openInterventionsCount: number;
  evaluatedAt: string;
}

export const intelligenceService = {
  getStudentInsights: (studentId: string) =>
    apiRequest<AcademicInsightResponse>(`/api/intelligence/students/${encodeURIComponent(studentId)}`),

  getStudentInterventions: (studentId: string) =>
    apiRequest<StudentIntervention[]>(`/api/intelligence/students/${encodeURIComponent(studentId)}/interventions`),

  createIntervention: (payload: InterventionRequest) =>
    apiRequest<StudentIntervention>('/api/intelligence/interventions', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  updateIntervention: (id: string, payload: InterventionRequest) =>
    apiRequest<StudentIntervention>(`/api/intelligence/interventions/${encodeURIComponent(id)}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  getClassInsights: (classId: string) =>
    apiRequest<AcademicInsightResponse[]>(`/api/intelligence/classes/${encodeURIComponent(classId)}`),

  getSchoolAnalytics: () =>
    apiRequest<SchoolAnalyticsResponse>('/api/intelligence/school/analytics'),
};
