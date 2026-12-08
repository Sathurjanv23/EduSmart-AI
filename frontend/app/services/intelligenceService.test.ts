import { describe, it, expect, vi, beforeEach } from 'vitest';
import { intelligenceService } from './intelligenceService';
import * as apiService from './apiService';

vi.mock('./apiService', () => ({
  apiRequest: vi.fn(),
}));

describe('intelligenceService', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('requests student insights from the tenant-safe endpoint', async () => {
    const mockResponse = { studentId: 'stu-1', riskLevel: 'NO_WARNING' };
    vi.mocked(apiService.apiRequest).mockResolvedValueOnce(mockResponse);

    const result = await intelligenceService.getStudentInsights('stu-1');

    expect(apiService.apiRequest).toHaveBeenCalledWith('/api/intelligence/students/stu-1');
    expect(result).toEqual(mockResponse);
  });

  it('requests school analytics from the admin endpoint', async () => {
    const mockAnalytics = { totalStudentsEvaluated: 12, openInterventionsCount: 2 };
    vi.mocked(apiService.apiRequest).mockResolvedValueOnce(mockAnalytics);

    const result = await intelligenceService.getSchoolAnalytics();

    expect(apiService.apiRequest).toHaveBeenCalledWith('/api/intelligence/school/analytics');
    expect(result).toEqual(mockAnalytics);
  });

  it('creates an intervention with POST', async () => {
    const payload = {
      studentId: 'stu-1',
      title: 'Math Support',
      actionPlan: 'Weekly tutoring',
    };
    vi.mocked(apiService.apiRequest).mockResolvedValueOnce({ id: 'int-1', ...payload });

    await intelligenceService.createIntervention(payload);

    expect(apiService.apiRequest).toHaveBeenCalledWith('/api/intelligence/interventions', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  });
});
