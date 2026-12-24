import { describe, it, expect, vi, beforeEach } from 'vitest';
import { learningPlanService } from './learningPlanService';
import * as apiService from './apiService';

vi.mock('./apiService', () => ({
  apiRequest: vi.fn(),
}));

describe('learningPlanService', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('generates a personalized learning plan', async () => {
    vi.mocked(apiService.apiRequest).mockResolvedValueOnce({ id: 'plan-1' });
    await learningPlanService.generatePlan('stu-1', 8);
    expect(apiService.apiRequest).toHaveBeenCalledWith(
      '/api/learning-plans/students/stu-1/generate?weeklyHours=8',
      { method: 'POST' },
    );
  });

  it('updates study activity status', async () => {
    vi.mocked(apiService.apiRequest).mockResolvedValueOnce({ id: 'act-1', status: 'COMPLETED' });
    await learningPlanService.updateActivityStatus('act-1', 'COMPLETED');
    expect(apiService.apiRequest).toHaveBeenCalledWith(
      '/api/learning-plans/activities/act-1/status?status=COMPLETED',
      { method: 'PATCH' },
    );
  });

  it('asks the study assistant', async () => {
    vi.mocked(apiService.apiRequest).mockResolvedValueOnce({ mode: 'RULE_BASED_GUIDANCE' });
    await learningPlanService.askAssistant('stu-1', 'Quadratic equations');
    expect(apiService.apiRequest).toHaveBeenCalledWith(
      '/api/learning-plans/students/stu-1/assistant',
      { method: 'POST', body: JSON.stringify({ prompt: 'Quadratic equations' }) },
    );
  });

  it('fetches school learning analytics', async () => {
    vi.mocked(apiService.apiRequest).mockResolvedValueOnce({ schoolId: 'school-1', totalPlans: 12 });
    await learningPlanService.getSchoolAnalytics();
    expect(apiService.apiRequest).toHaveBeenCalledWith('/api/learning-plans/school/analytics');
  });

  it('updates goal status and reschedules activity', async () => {
    vi.mocked(apiService.apiRequest).mockResolvedValueOnce({ id: 'goal-1', status: 'COMPLETED' });
    await learningPlanService.updateGoalStatus('goal-1', 'COMPLETED');
    expect(apiService.apiRequest).toHaveBeenCalledWith(
      '/api/learning-plans/goals/goal-1/status?status=COMPLETED',
      { method: 'PATCH' },
    );

    vi.mocked(apiService.apiRequest).mockResolvedValueOnce({ id: 'act-1', status: 'RESCHEDULED' });
    await learningPlanService.rescheduleActivity('act-1', '2026-12-15');
    expect(apiService.apiRequest).toHaveBeenCalledWith(
      '/api/learning-plans/activities/act-1/reschedule?scheduledDate=2026-12-15',
      { method: 'PATCH' },
    );
  });
});
