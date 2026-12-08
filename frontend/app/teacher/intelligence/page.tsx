'use client';

import { useCallback, useEffect, useState } from 'react';
import AcademicIntelligencePanel from '@/app/components/AcademicIntelligencePanel';
import {
  AcademicInsightResponse,
  intelligenceService,
  InterventionRequest,
  StudentIntervention,
} from '@/app/services/intelligenceService';
import { ErrorState, LoadingState } from '@/components/AsyncState';

export default function TeacherIntelligencePage() {
  const [classId, setClassId] = useState('10-A');
  const [insights, setInsights] = useState<AcademicInsightResponse[]>([]);
  const [selectedStudentId, setSelectedStudentId] = useState<string | null>(null);
  const [interventions, setInterventions] = useState<StudentIntervention[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [title, setTitle] = useState('');
  const [actionPlan, setActionPlan] = useState('');
  const [privateNotes, setPrivateNotes] = useState('');
  const [saving, setSaving] = useState(false);

  const loadClass = useCallback(async (targetClass: string) => {
    setLoading(true);
    setError('');
    try {
      const list = await intelligenceService.getClassInsights(targetClass);
      setInsights(list);
      if (list.length > 0 && !selectedStudentId) {
        setSelectedStudentId(list[0].studentId);
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Could not load class intelligence.');
    } finally {
      setLoading(false);
    }
  }, [selectedStudentId]);

  useEffect(() => {
    void loadClass(classId);
  }, [classId, loadClass]);

  useEffect(() => {
    if (!selectedStudentId) {
      setInterventions([]);
      return;
    }
    void intelligenceService
      .getStudentInterventions(selectedStudentId)
      .then(setInterventions)
      .catch(() => setInterventions([]));
  }, [selectedStudentId]);

  const selectedInsight = insights.find((i) => i.studentId === selectedStudentId) ?? null;

  const handleCreateIntervention = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedStudentId || !title.trim() || !actionPlan.trim()) return;
    setSaving(true);
    try {
      const payload: InterventionRequest = {
        studentId: selectedStudentId,
        title: title.trim(),
        actionPlan: actionPlan.trim(),
        privateNotes: privateNotes.trim() || undefined,
      };
      const created = await intelligenceService.createIntervention(payload);
      setInterventions((prev) => [created, ...prev]);
      setTitle('');
      setActionPlan('');
      setPrivateNotes('');
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <LoadingState label="Loading class intelligence..." />;
  if (error) return <ErrorState message={error} onRetry={() => void loadClass(classId)} />;

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <header className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">Class Academic Intelligence</h1>
          <p className="text-sm text-slate-500">
            Review early-warning indicators and manage student interventions.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <label htmlFor="class-select" className="text-sm font-medium text-slate-700">
            Class
          </label>
          <input
            id="class-select"
            value={classId}
            onChange={(e) => setClassId(e.target.value)}
            className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
            placeholder="e.g. 10-A"
          />
        </div>
      </header>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <h2 className="mb-3 text-sm font-semibold text-slate-800">
            Students ({insights.length})
          </h2>
          {insights.length === 0 ? (
            <p className="text-sm text-slate-500">No students found in this class.</p>
          ) : (
            <ul className="divide-y divide-slate-100">
              {insights.map((item) => (
                <li key={item.studentId}>
                  <button
                    type="button"
                    onClick={() => setSelectedStudentId(item.studentId)}
                    className={`w-full py-2.5 text-left text-sm transition ${
                      selectedStudentId === item.studentId
                        ? 'font-semibold text-emerald-700'
                        : 'text-slate-700 hover:text-slate-900'
                    }`}
                  >
                    <div>{item.studentName}</div>
                    <div className="text-xs text-slate-500">{item.riskLevel}</div>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>

        <div className="space-y-6 lg:col-span-2">
          <AcademicIntelligencePanel insight={selectedInsight} />

          {selectedStudentId && (
            <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
              <h2 className="text-lg font-semibold text-slate-900">Interventions</h2>
              <form onSubmit={(e) => void handleCreateIntervention(e)} className="space-y-3">
                <input
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder="Intervention title"
                  required
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
                <textarea
                  value={actionPlan}
                  onChange={(e) => setActionPlan(e.target.value)}
                  placeholder="Action plan"
                  required
                  rows={2}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
                <textarea
                  value={privateNotes}
                  onChange={(e) => setPrivateNotes(e.target.value)}
                  placeholder="Private teacher notes (not visible to students or parents)"
                  rows={2}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700 disabled:opacity-50"
                >
                  {saving ? 'Saving...' : 'Create Intervention'}
                </button>
              </form>

              <div className="divide-y divide-slate-100">
                {interventions.map((item) => (
                  <div key={item.id} className="py-3 text-sm">
                    <div className="flex items-center justify-between">
                      <span className="font-semibold text-slate-900">{item.title}</span>
                      <span className="rounded bg-slate-100 px-2 py-0.5 text-xs text-slate-700">
                        {item.status}
                      </span>
                    </div>
                    <p className="mt-1 text-slate-700">{item.actionPlan}</p>
                    {item.privateNotes && (
                      <p className="mt-1 text-xs text-amber-700">
                        Private note: {item.privateNotes}
                      </p>
                    )}
                  </div>
                ))}
              </div>
            </section>
          )}
        </div>
      </div>
    </div>
  );
}
