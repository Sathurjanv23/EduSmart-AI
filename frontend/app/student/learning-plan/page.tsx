'use client';

import { useCallback, useEffect, useState } from 'react';
import { getCurrentStudent } from '@/app/services/studentService';
import {
  LearningGoal,
  LearningPlan,
  learningPlanService,
  StudyActivity,
  StudyAssistantResponse,
} from '@/app/services/learningPlanService';
import { ErrorState, LoadingState } from '@/components/AsyncState';

export default function StudentLearningPlanPage() {
  const [studentId, setStudentId] = useState<string | null>(null);
  const [plans, setPlans] = useState<LearningPlan[]>([]);
  const [goals, setGoals] = useState<LearningGoal[]>([]);
  const [activities, setActivities] = useState<StudyActivity[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [weeklyHours, setWeeklyHours] = useState(6);
  const [generating, setGenerating] = useState(false);
  const [updatingHours, setUpdatingHours] = useState(false);

  const [goalSubject, setGoalSubject] = useState('');
  const [goalTitle, setGoalTitle] = useState('');
  const [savingGoal, setSavingGoal] = useState(false);

  const [activitySubject, setActivitySubject] = useState('');
  const [activityTitle, setActivityTitle] = useState('');
  const [activityDate, setActivityDate] = useState('');
  const [activityMinutes, setActivityMinutes] = useState(45);
  const [savingActivity, setSavingActivity] = useState(false);

  const [assistantPrompt, setAssistantPrompt] = useState('');
  const [assistantReply, setAssistantReply] = useState<StudyAssistantResponse | null>(null);
  const [asking, setAsking] = useState(false);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const student = await getCurrentStudent();
      setStudentId(student.id);
      const [planList, goalList, activityList] = await Promise.all([
        learningPlanService.getPlans(student.id),
        learningPlanService.getGoals(student.id),
        learningPlanService.getActivities(student.id),
      ]);
      setPlans(planList);
      setGoals(goalList);
      setActivities(activityList);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Could not load learning plan.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  const handleGeneratePlan = async () => {
    if (!studentId) return;
    setGenerating(true);
    try {
      const created = await learningPlanService.generatePlan(studentId, weeklyHours);
      setPlans((prev) => [created, ...prev]);
      const updatedActivities = await learningPlanService.getActivities(studentId);
      setActivities(updatedActivities);
    } finally {
      setGenerating(false);
    }
  };

  const handleUpdateWeeklyHours = async (planId: string) => {
    setUpdatingHours(true);
    try {
      const updated = await learningPlanService.updateWeeklyHours(planId, weeklyHours);
      setPlans((prev) => prev.map((p) => (p.id === updated.id ? updated : p)));
    } finally {
      setUpdatingHours(false);
    }
  };

  const handleCreateGoal = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!studentId || !goalSubject.trim() || !goalTitle.trim()) return;
    setSavingGoal(true);
    try {
      const created = await learningPlanService.createGoal(studentId, {
        subject: goalSubject.trim(),
        title: goalTitle.trim(),
      });
      setGoals((prev) => [created, ...prev]);
      setGoalSubject('');
      setGoalTitle('');
    } finally {
      setSavingGoal(false);
    }
  };

  const handleToggleActivity = async (activity: StudyActivity) => {
    const nextStatus = activity.status === 'COMPLETED' ? 'PLANNED' : 'COMPLETED';
    const updated = await learningPlanService.updateActivityStatus(activity.id, nextStatus);
    setActivities((prev) => prev.map((a) => (a.id === updated.id ? updated : a)));
  };

  const handleRescheduleActivity = async (activity: StudyActivity, targetDate?: string) => {
    let nextDate = targetDate;
    if (!nextDate) {
      const base = new Date(activity.scheduledDate || Date.now());
      base.setDate(base.getDate() + 1);
      nextDate = base.toISOString().slice(0, 10);
    }
    const updated = await learningPlanService.rescheduleActivity(activity.id, nextDate);
    setActivities((prev) => prev.map((a) => (a.id === updated.id ? updated : a)));
  };

  const handleCompleteGoal = async (goal: LearningGoal) => {
    const nextStatus = goal.status === 'COMPLETED' ? 'ACTIVE' : 'COMPLETED';
    const updated = await learningPlanService.updateGoalStatus(goal.id, nextStatus);
    setGoals((prev) => prev.map((g) => (g.id === updated.id ? updated : g)));
  };

  const handleCreateActivity = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!studentId || !activitySubject.trim() || !activityTitle.trim()) return;
    setSavingActivity(true);
    try {
      const created = await learningPlanService.createActivity(studentId, {
        subject: activitySubject.trim(),
        title: activityTitle.trim(),
        scheduledDate: activityDate || undefined,
        estimatedMinutes: activityMinutes,
      });
      setActivities((prev) => [...prev, created]);
      setActivitySubject('');
      setActivityTitle('');
      setActivityDate('');
      setActivityMinutes(45);
    } finally {
      setSavingActivity(false);
    }
  };

  const handleDeleteActivity = async (activityId: string) => {
    await learningPlanService.deleteActivity(activityId);
    setActivities((prev) => prev.filter((a) => a.id !== activityId));
  };

  const handleDeleteGoal = async (goalId: string) => {
    await learningPlanService.deleteGoal(goalId);
    setGoals((prev) => prev.filter((g) => g.id !== goalId));
  };

  const handleAskAssistant = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!studentId || !assistantPrompt.trim()) return;
    setAsking(true);
    try {
      const reply = await learningPlanService.askAssistant(studentId, assistantPrompt.trim());
      setAssistantReply(reply);
    } finally {
      setAsking(false);
    }
  };

  if (loading) return <LoadingState label="Loading your learning plan..." />;
  if (error) return <ErrorState message={error} onRetry={() => void loadAll()} />;

  const activePlan = plans[0] ?? null;

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <header className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">Personalized Learning Plan</h1>
          <p className="text-sm text-slate-500">
            Manage your study priorities, goals, daily activities, and study assistant guidance.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <label htmlFor="weekly-hours" className="text-sm font-medium text-slate-700">
            Weekly hrs
          </label>
          <input
            id="weekly-hours"
            type="number"
            min={1}
            max={40}
            value={weeklyHours}
            onChange={(e) => setWeeklyHours(Number(e.target.value) || 6)}
            className="w-20 rounded-lg border border-slate-300 px-2 py-1.5 text-sm"
          />
          <button
            type="button"
            disabled={generating}
            onClick={() => void handleGeneratePlan()}
            className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700 disabled:opacity-50"
          >
            {generating ? 'Generating...' : 'Generate Plan'}
          </button>
          {activePlan && (
            <button
              type="button"
              disabled={updatingHours}
              onClick={() => void handleUpdateWeeklyHours(activePlan.id)}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
            >
              {updatingHours ? 'Saving...' : 'Save Hours'}
            </button>
          )}
        </div>
      </header>

      {activePlan ? (
        <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="text-lg font-semibold text-slate-900">{activePlan.title}</h2>
          <p className="text-xs text-slate-500">
            Target: {activePlan.weeklyHoursTarget} hrs/week · Priorities:{' '}
            {activePlan.subjectPriorities.length > 0
              ? activePlan.subjectPriorities.join(', ')
              : 'General Revision'}
          </p>
        </section>
      ) : (
        <section className="rounded-xl border border-slate-200 bg-white p-5 text-sm text-slate-600 shadow-sm">
          No learning plan generated yet. Click &quot;Generate Plan&quot; to create one from your academic profile.
        </section>
      )}

      <div className="grid gap-6 lg:grid-cols-2">
        <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm space-y-4">
          <h2 className="text-lg font-semibold text-slate-900">Study Activities</h2>
          <form onSubmit={(e) => void handleCreateActivity(e)} className="flex flex-wrap gap-2">
            <input
              value={activitySubject}
              onChange={(e) => setActivitySubject(e.target.value)}
              placeholder="Subject"
              required
              className="flex-1 min-w-[120px] rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
            <input
              value={activityTitle}
              onChange={(e) => setActivityTitle(e.target.value)}
              placeholder="Study session title"
              required
              className="flex-1 min-w-[160px] rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
            <input
              type="date"
              aria-label="Custom study session date"
              value={activityDate}
              onChange={(e) => setActivityDate(e.target.value)}
              className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-sm"
            />
            <input
              type="number"
              min={5}
              max={300}
              aria-label="Estimated minutes"
              value={activityMinutes}
              onChange={(e) => setActivityMinutes(Number(e.target.value) || 45)}
              className="w-20 rounded-lg border border-slate-300 px-2.5 py-1.5 text-sm"
            />
            <button
              type="submit"
              disabled={savingActivity}
              className="rounded-lg bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
            >
              {savingActivity ? 'Adding...' : 'Add Session'}
            </button>
          </form>
          {activities.length === 0 ? (
            <p className="text-sm text-slate-500">No study activities scheduled yet.</p>
          ) : (
            <ul className="divide-y divide-slate-100">
              {activities.map((activity) => (
                <li key={activity.id} className="flex items-center justify-between gap-3 py-3 text-sm">
                  <div>
                    <div className="font-medium text-slate-900">{activity.title}</div>
                    <div className="text-xs text-slate-500">
                      {activity.subject} · {activity.scheduledDate} · {activity.estimatedMinutes} min
                    </div>
                  </div>
                  <div className="flex items-center gap-2">
                    <input
                      type="date"
                      aria-label={`Reschedule ${activity.title}`}
                      value={activity.scheduledDate}
                      onChange={(e) => {
                        if (e.target.value) void handleRescheduleActivity(activity, e.target.value);
                      }}
                      className="rounded-lg border border-slate-200 px-2 py-1 text-xs text-slate-600"
                    />
                    <button
                      type="button"
                      onClick={() => void handleRescheduleActivity(activity)}
                      className="rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-slate-600 hover:bg-slate-50"
                    >
                      +1 Day
                    </button>
                    <button
                      type="button"
                      onClick={() => void handleToggleActivity(activity)}
                      className={`rounded-lg px-3 py-1 text-xs font-medium ${
                        activity.status === 'COMPLETED'
                          ? 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                          : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                      }`}
                    >
                      {activity.status}
                    </button>
                    <button
                      type="button"
                      aria-label={`Delete ${activity.title}`}
                      onClick={() => void handleDeleteActivity(activity.id)}
                      className="rounded-lg border border-rose-200 px-2.5 py-1 text-xs font-medium text-rose-600 hover:bg-rose-50"
                    >
                      Delete
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm space-y-4">
          <h2 className="text-lg font-semibold text-slate-900">Learning Goals</h2>
          <form onSubmit={(e) => void handleCreateGoal(e)} className="flex flex-wrap gap-2">
            <input
              value={goalSubject}
              onChange={(e) => setGoalSubject(e.target.value)}
              placeholder="Subject"
              required
              className="flex-1 rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
            <input
              value={goalTitle}
              onChange={(e) => setGoalTitle(e.target.value)}
              placeholder="Goal title"
              required
              className="flex-1 rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            />
            <button
              type="submit"
              disabled={savingGoal}
              className="rounded-lg bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
            >
              {savingGoal ? 'Adding...' : 'Add Goal'}
            </button>
          </form>
          {goals.length === 0 ? (
            <p className="text-sm text-slate-500">No learning goals added yet.</p>
          ) : (
            <ul className="divide-y divide-slate-100">
              {goals.map((goal) => (
                <li key={goal.id} className="flex items-center justify-between gap-3 py-2.5 text-sm">
                  <div>
                    <div className="font-medium text-slate-900">{goal.title}</div>
                    <div className="text-xs text-slate-500">
                      {goal.subject} · {goal.priority} · {goal.status}
                    </div>
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => void handleCompleteGoal(goal)}
                      className={`rounded-lg px-3 py-1 text-xs font-medium ${
                        goal.status === 'COMPLETED'
                          ? 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                          : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                      }`}
                    >
                      {goal.status === 'COMPLETED' ? 'Completed' : 'Mark Complete'}
                    </button>
                    <button
                      type="button"
                      aria-label={`Delete ${goal.title}`}
                      onClick={() => void handleDeleteGoal(goal.id)}
                      className="rounded-lg border border-rose-200 px-2.5 py-1 text-xs font-medium text-rose-600 hover:bg-rose-50"
                    >
                      Delete
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>

      <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm space-y-4">
        <h2 className="text-lg font-semibold text-slate-900">Study Assistant</h2>
        <form onSubmit={(e) => void handleAskAssistant(e)} className="flex gap-2">
          <input
            value={assistantPrompt}
            onChange={(e) => setAssistantPrompt(e.target.value)}
            placeholder="Ask for study guidance on a topic..."
            required
            className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
          <button
            type="submit"
            disabled={asking}
            className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700 disabled:opacity-50"
          >
            {asking ? 'Thinking...' : 'Get Guidance'}
          </button>
        </form>
        {assistantReply && (
          <div className="rounded-lg border border-slate-100 bg-slate-50 p-4 text-sm space-y-2">
            <p className="font-medium text-slate-900">{assistantReply.guidance}</p>
            <ul className="list-disc pl-5 text-slate-700 space-y-1">
              {assistantReply.suggestedSteps.map((step) => (
                <li key={step}>{step}</li>
              ))}
            </ul>
          </div>
        )}
      </section>
    </div>
  );
}
