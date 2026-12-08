'use client';

import React from 'react';
import type { AcademicInsightResponse, AcademicRiskLevel } from '../services/intelligenceService';

interface AcademicIntelligencePanelProps {
  insight: AcademicInsightResponse | null;
  loading?: boolean;
  error?: string | null;
}

const RISK_STYLES: Record<AcademicRiskLevel, { label: string; badgeClass: string }> = {
  INSUFFICIENT_DATA: {
    label: 'Insufficient Data',
    badgeClass: 'bg-slate-100 text-slate-700 border-slate-300',
  },
  NO_WARNING: {
    label: 'No Identified Warning',
    badgeClass: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  },
  MONITOR: {
    label: 'Monitor',
    badgeClass: 'bg-amber-50 text-amber-800 border-amber-200',
  },
  ELEVATED_CONCERN: {
    label: 'Elevated Academic Concern',
    badgeClass: 'bg-rose-50 text-rose-700 border-rose-200',
  },
};

export default function AcademicIntelligencePanel({
  insight,
  loading = false,
  error = null,
}: AcademicIntelligencePanelProps) {
  if (loading) {
    return (
      <section
        aria-label="Academic Intelligence Loading"
        className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm"
      >
        <div className="animate-pulse space-y-3">
          <div className="h-5 w-48 rounded bg-slate-200" />
          <div className="h-4 w-full rounded bg-slate-100" />
          <div className="h-20 w-full rounded bg-slate-100" />
        </div>
      </section>
    );
  }

  if (error) {
    return (
      <section
        role="alert"
        className="rounded-xl border border-rose-200 bg-rose-50 p-5 text-sm text-rose-800"
      >
        {error}
      </section>
    );
  }

  if (!insight) {
    return (
      <section className="rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-600 shadow-sm">
        No academic intelligence data available yet.
      </section>
    );
  }

  const riskMeta = RISK_STYLES[insight.riskLevel];
  const subjects = Object.entries(insight.subjectAverages ?? {});

  return (
    <section
      aria-label="Academic Performance Intelligence"
      className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-5"
    >
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-semibold text-slate-900">
            Academic Performance Intelligence
          </h2>
          <p className="text-xs text-slate-500">
            Data completeness: {insight.dataCompleteness} · Evaluated{' '}
            {new Date(insight.evaluatedAt).toLocaleString()}
          </p>
        </div>
        <span
          className={`inline-flex items-center rounded-full border px-3 py-1 text-xs font-medium ${riskMeta.badgeClass}`}
        >
          {riskMeta.label}
        </span>
      </div>

      <p className="text-sm text-slate-700">{insight.explanation}</p>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <div className="rounded-lg border border-slate-100 bg-slate-50 p-4">
          <div className="text-xs font-medium uppercase tracking-wide text-slate-500">
            Published Marks Average
          </div>
          <div className="mt-1 text-2xl font-semibold text-slate-900">
            {insight.averageMarksPercentage !== null
              ? `${insight.averageMarksPercentage}%`
              : 'N/A'}
          </div>
          <div className="mt-1 text-xs text-slate-500">
            Based on {insight.publishedMarksCount} published assessment(s)
          </div>
        </div>

        <div className="rounded-lg border border-slate-100 bg-slate-50 p-4">
          <div className="text-xs font-medium uppercase tracking-wide text-slate-500">
            Attendance Rate
          </div>
          <div className="mt-1 text-2xl font-semibold text-slate-900">
            {insight.attendanceRatePercentage !== null
              ? `${insight.attendanceRatePercentage}%`
              : 'N/A'}
          </div>
          <div className="mt-1 text-xs text-slate-500">
            Based on {insight.attendanceRecordsCount} attendance record(s)
          </div>
        </div>
      </div>

      {subjects.length > 0 && (
        <div>
          <h3 className="text-sm font-medium text-slate-800 mb-2">Subject Averages</h3>
          <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
            {subjects.map(([subject, avg]) => (
              <div
                key={subject}
                className="flex items-center justify-between rounded-lg border border-slate-100 px-3 py-2 text-sm"
              >
                <span className="truncate font-medium text-slate-700">{subject}</span>
                <span className="ml-2 text-slate-900">{avg}%</span>
              </div>
            ))}
          </div>
        </div>
      )}

      {insight.observedIndicators.length > 0 && (
        <div>
          <h3 className="text-sm font-medium text-slate-800 mb-1">Observed Indicators</h3>
          <ul className="list-disc pl-5 text-sm text-slate-700 space-y-1">
            {insight.observedIndicators.map((item) => (
              <li key={item}>{item}</li>
            ))}
          </ul>
        </div>
      )}

      {insight.recommendations.length > 0 && (
        <div>
          <h3 className="text-sm font-medium text-slate-800 mb-1">Recommended Next Steps</h3>
          <ul className="list-disc pl-5 text-sm text-slate-700 space-y-1">
            {insight.recommendations.map((rec) => (
              <li key={rec}>{rec}</li>
            ))}
          </ul>
        </div>
      )}
    </section>
  );
}
