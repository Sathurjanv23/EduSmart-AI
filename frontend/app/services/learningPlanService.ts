import { apiRequest } from './apiService';

export interface LearningPlan {
  id: string;
  schoolId: string | null;
  studentId: string;
  title: string;
  subjectPriorities: string[];
  weeklyHoursTarget: number;
  status: string;
  dataCompleteness: string | null;
  algorithmVersion: string;
  generatedAt: string;
  updatedAt: string;
}

export interface LearningGoal {
  id: string;
  schoolId: string | null;
  studentId: string;
  subject: string;
  title: string;
  targetDescription: string | null;
  targetDate: string | null;
  priority: string;
  status: string;
  createdAt: string;
  updatedAt: string;
}

export interface StudyActivity {
  id: string;
  schoolId: string | null;
  studentId: string;
  planId: string;
  subject: string;
  title: string;
  purpose: string;
  scheduledDate: string;
  estimatedMinutes: number;
  status: string;
  completedAt: string | null;
}

export interface StudyAssistantResponse {
  studentId: string;
  guidance: string;
  suggestedSteps: string[];
  mode: string;
  generatedAt: string;
}

export const learningPlanService = {
  generatePlan: (studentId: string, weeklyHours = 6) =>
    apiRequest<LearningPlan>(
      `/api/learning-plans/students/${encodeURIComponent(studentId)}/generate?weeklyHours=${weeklyHours}`,
      { method: 'POST' },
    ),

  getPlans: (studentId: string) =>
    apiRequest<LearningPlan[]>(`/api/learning-plans/students/${encodeURIComponent(studentId)}`),

  getGoals: (studentId: string) =>
    apiRequest<LearningGoal[]>(`/api/learning-plans/students/${encodeURIComponent(studentId)}/goals`),

  createGoal: (
    studentId: string,
    payload: { subject: string; title: string; targetDescription?: string; priority?: string },
  ) =>
    apiRequest<LearningGoal>(
      `/api/learning-plans/students/${encodeURIComponent(studentId)}/goals`,
      { method: 'POST', body: JSON.stringify(payload) },
    ),

  getActivities: (studentId: string) =>
    apiRequest<StudyActivity[]>(`/api/learning-plans/students/${encodeURIComponent(studentId)}/activities`),

  updateActivityStatus: (activityId: string, status: string) =>
    apiRequest<StudyActivity>(
      `/api/learning-plans/activities/${encodeURIComponent(activityId)}/status?status=${encodeURIComponent(status)}`,
      { method: 'PATCH' },
    ),

  updateGoalStatus: (goalId: string, status: string) =>
    apiRequest<LearningGoal>(
      `/api/learning-plans/goals/${encodeURIComponent(goalId)}/status?status=${encodeURIComponent(status)}`,
      { method: 'PATCH' },
    ),

  rescheduleActivity: (activityId: string, scheduledDate: string) =>
    apiRequest<StudyActivity>(
      `/api/learning-plans/activities/${encodeURIComponent(activityId)}/reschedule?scheduledDate=${encodeURIComponent(scheduledDate)}`,
      { method: 'PATCH' },
    ),

  askAssistant: (studentId: string, prompt: string) =>
    apiRequest<StudyAssistantResponse>(
      `/api/learning-plans/students/${encodeURIComponent(studentId)}/assistant`,
      { method: 'POST', body: JSON.stringify({ prompt }) },
    ),

  getSchoolAnalytics: () =>
    apiRequest<LearningAnalyticsResponse>('/api/learning-plans/school/analytics'),

  createActivity: (
    studentId: string,
    payload: { subject: string; title: string; purpose?: string; scheduledDate?: string; estimatedMinutes?: number },
  ) =>
    apiRequest<StudyActivity>(
      `/api/learning-plans/students/${encodeURIComponent(studentId)}/activities`,
      { method: 'POST', body: JSON.stringify(payload) },
    ),

  deleteGoal: (goalId: string) =>
    apiRequest<void>(`/api/learning-plans/goals/${encodeURIComponent(goalId)}`, { method: 'DELETE' }),

  deleteActivity: (activityId: string) =>
    apiRequest<void>(`/api/learning-plans/activities/${encodeURIComponent(activityId)}`, { method: 'DELETE' }),

  updateWeeklyHours: (planId: string, weeklyHours: number) =>
    apiRequest<LearningPlan>(
      `/api/learning-plans/${encodeURIComponent(planId)}/weekly-hours?weeklyHours=${encodeURIComponent(String(weeklyHours))}`,
      { method: 'PATCH' },
    ),
};

export interface LearningAnalyticsResponse {
  schoolId: string;
  totalPlans: number;
  totalGoals: number;
  completedGoals: number;
  totalActivities: number;
  completedActivities: number;
  evaluatedAt: string;
}
