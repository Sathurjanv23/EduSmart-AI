'use client';

import { useCallback, useEffect, useState } from 'react';
import { AcademicInsightResponse, intelligenceService } from '@/app/services/intelligenceService';
import { LearningPlan, learningPlanService, StudyActivity } from '@/app/services/learningPlanService';
import { ErrorState, LoadingState } from '@/components/AsyncState';

export default function TeacherLearningPlansPage() {
  const [classId, setClassId] = useState('10-A');
  const [students, setStudents] = useState<AcademicInsightResponse[]>([]);
  const [selectedStudentId, setSelectedStudentId] = useState<string | null>(null);
  const [plans, setPlans] = useState<LearningPlan[]>([]);
  const [activities, setActivities] = useState<StudyActivity[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadClass = useCallback(async (targetClass: string) => {
    setLoading(true);
    setError('');
    try {
      const list = await intelligenceService.getClassInsights(targetClass);
      setStudents(list);
      if (list.length > 0 && !selectedStudentId) {
        setSelectedStudentId(list[0].studentId);
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Could not load class learning engagement.');
    } finally {
      setLoading(false);
    }
  }, [selectedStudentId]);

  useEffect(() => {
    void loadClass(classId);
  }, [classId, loadClass]);

  useEffect(() => {
    if (!selectedStudentId) {
      setPlans([]);
      setActivities([]);
      return;
    }
    void Promise.all([
      learningPlanService.getPlans(selectedStudentId).catch(() => []),
      learningPlanService.getActivities(selectedStudentId).catch(() => []),
    ]).then(([planList, activityList]) => {
      setPlans(planList);
      setActivities(activityList);
    });
  }, [selectedStudentId]);

  if (loading) return <LoadingState label="Loading teacher learning engagement..." />;
  if (error) return <ErrorState message={error} onRetry={() => void loadClass(classId)} />;

  const activePlan = plans[0] ?? null;
  const completedCount = activities.filter((a) => a.status === 'COMPLETED').length;

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <header className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">Class Learning Engagement</h1>
          <p className="text-sm text-slate-500">
            Review student learning plans, subject priorities, and study activity completion.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <label htmlFor="teacher-class-select" className="text-sm font-medium text-slate-700">
            Class
          </label>
          <input
            id="teacher-class-select"
            value={classId}
            onChange={(e) => setClassId(e.target.value)}
            className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            placeholder="e.g. 10-A"
          />
        </div>
      </header>

      <div className="grid gap-6 lg:grid-cols-3">
        <section className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <h2 className="mb-3 text-sm font-semibold text-slate-800">
            Students ({students.length})
          </h2>
          {students.length === 0 ? (
            <p className="text-sm text-slate-500">No students found in this class.</p>
          ) : (
            <ul className="divide-y divide-slate-100">
              {students.map((s) => (
                <li key={s.studentId}>
                  <button
                    type="button"
                    onClick={() => setSelectedStudentId(s.studentId)}
                    className={`w-full py-2.5 text-left text-sm transition ${
                      selectedStudentId === s.studentId
                        ? 'font-semibold text-emerald-700'
                        : 'text-slate-700 hover:text-slate-900'
                    }`}
                  >
                    <div>{s.studentName}</div>
                    <div className="text-xs text-slate-500">{s.riskLevel}</div>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="space-y-4 rounded-xl border border-slate-200 bg-white p-6 shadow-sm lg:col-span-2">
          <h2 className="text-lg font-semibold text-slate-900">Student Learning Plan Progress</h2>
          {!activePlan ? (
            <p className="text-sm text-slate-500">No learning plan generated for this student yet.</p>
          ) : (
            <div className="space-y-3 text-sm">
              <div className="font-medium text-slate-900">{activePlan.title}</div>
              <div className="text-xs text-slate-500">
                Weekly target: {activePlan.weeklyHoursTarget} hrs · Priorities:{' '}
                {activePlan.subjectPriorities.join(', ') || 'General Revision'}
              </div>
              <div className="rounded-lg bg-slate-50 p-3 text-xs text-slate-700">
                Activities completed: {completedCount} / {activities.length}
              </div>
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
