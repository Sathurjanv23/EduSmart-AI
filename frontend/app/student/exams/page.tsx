"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { Award, CalendarClock, CheckCircle2, Clock, FileCheck2, Play, Save, Send } from "lucide-react";
import {
  getExamsByClass,
  getMyExamAttempts,
  getQuestionsByExam,
  saveExamAnswers,
  startExamAttempt,
  submitExamAttempt,
} from "@/app/services/examService";
import { getCurrentStudent } from "@/app/services/studentService";
import { Exam, ExamAttempt, Question } from "@/app/types/api";
import { EmptyState, ErrorState, InlineNotice, LoadingState } from "@/components/AsyncState";
import { formatRemainingTime } from "@/app/teacher/exams/examUtils";

export default function StudentExamsPage() {
  const [exams, setExams] = useState<Exam[]>([]);
  const [attempts, setAttempts] = useState<ExamAttempt[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  // Active exam-taking state
  const [activeExam, setActiveExam] = useState<Exam | null>(null);
  const [activeAttempt, setActiveAttempt] = useState<ExamAttempt | null>(null);
  const [questions, setQuestions] = useState<Question[]>([]);
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [currentIdx, setCurrentIdx] = useState(0);
  const [remaining, setRemaining] = useState("00:00");
  const [saving, setSaving] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const student = await getCurrentStudent();
      const [examList, myAttempts] = await Promise.all([
        getExamsByClass(student.studentClass),
        getMyExamAttempts(),
      ]);
      setExams(examList);
      setAttempts(myAttempts);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Could not load your exams.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  // Server-authoritative countdown timer
  useEffect(() => {
    if (!activeAttempt || activeAttempt.status !== "IN_PROGRESS") return;
    const tick = () => setRemaining(formatRemainingTime(activeAttempt.deadline));
    tick();
    const timer = setInterval(tick, 1000);
    return () => clearInterval(timer);
  }, [activeAttempt]);

  const attemptByExam = useMemo(
    () => new Map(attempts.map((a) => [a.examId, a])),
    [attempts]
  );

  const handleStartOrResume = async (exam: Exam) => {
    setError("");
    setNotice("");
    setSaving(true);
    try {
      const [attempt, qList] = await Promise.all([
        startExamAttempt(exam.id),
        getQuestionsByExam(exam.id),
      ]);
      setActiveExam(exam);
      setActiveAttempt(attempt);
      setQuestions(qList);
      setAnswers(attempt.answers || {});
      setCurrentIdx(0);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Could not start exam.");
    } finally {
      setSaving(false);
    }
  };

  const handleSaveProgress = async () => {
    if (!activeAttempt || saving) return;
    setSaving(true);
    setError("");
    try {
      const updated = await saveExamAnswers(activeAttempt.id, answers);
      setActiveAttempt(updated);
      setNotice("Progress saved.");
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Could not save progress.");
    } finally {
      setSaving(false);
    }
  };

  const handleSubmitExam = async () => {
    if (!activeAttempt || submitting) return;
    if (!window.confirm("Submit your exam? You cannot edit answers after submission.")) return;
    setSubmitting(true);
    setError("");
    try {
      await saveExamAnswers(activeAttempt.id, answers);
      const submitted = await submitExamAttempt(activeAttempt.id);
      setAttempts((prev) => [submitted, ...prev.filter((a) => a.id !== submitted.id)]);
      setActiveExam(null);
      setActiveAttempt(null);
      setNotice("Exam submitted successfully.");
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Failed to submit exam.");
    } finally {
      setSubmitting(false);
    }
  };

  if (activeExam && activeAttempt) {
    const q = questions[currentIdx];
    return (
      <div className="mx-auto max-w-4xl space-y-6">
        <header className="flex flex-wrap items-center justify-between gap-4 rounded-3xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
          <div>
            <p className="text-xs font-bold uppercase text-blue-600">{activeExam.subject}</p>
            <h1 className="text-xl font-black text-slate-900 dark:text-white">{activeExam.title}</h1>
          </div>
          <div className="flex items-center gap-3">
            <span className="inline-flex items-center gap-1.5 rounded-xl bg-amber-50 px-3.5 py-2 text-sm font-black text-amber-700 dark:bg-amber-950/40 dark:text-amber-300">
              <Clock className="h-4 w-4" />
              {remaining}
            </span>
            <button
              type="button"
              onClick={() => void handleSaveProgress()}
              disabled={saving}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3.5 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200"
            >
              <Save className="h-4 w-4" />
              {saving ? "Saving…" : "Save"}
            </button>
            <button
              type="button"
              onClick={() => void handleSubmitExam()}
              disabled={submitting}
              className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-bold text-white hover:bg-emerald-700 disabled:opacity-50"
            >
              <Send className="h-4 w-4" />
              {submitting ? "Submitting…" : "Submit Exam"}
            </button>
          </div>
        </header>

        {notice && <InlineNotice message={notice} tone="success" />}
        {error && <InlineNotice message={error} tone="error" />}

        {questions.length === 0 ? (
          <EmptyState title="No questions" message="This exam has no questions configured." />
        ) : (
          <div className="grid gap-6 md:grid-cols-[220px_1fr]">
            <aside className="rounded-3xl border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-slate-900">
              <p className="mb-3 text-xs font-bold uppercase text-slate-400">Questions</p>
              <div className="grid grid-cols-4 gap-2">
                {questions.map((item, idx) => {
                  const answered = Boolean(answers[item.id]?.trim());
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => setCurrentIdx(idx)}
                      className={`rounded-lg py-2 text-xs font-bold transition ${
                        idx === currentIdx
                          ? "bg-blue-600 text-white"
                          : answered
                          ? "bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300"
                          : "bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300"
                      }`}
                    >
                      {idx + 1}
                    </button>
                  );
                })}
              </div>
            </aside>

            <main className="space-y-5 rounded-3xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
              <div className="flex items-center justify-between text-xs font-bold text-slate-400">
                <span>Question {currentIdx + 1} of {questions.length}</span>
                <span>{q.marks} marks</span>
              </div>
              <p className="text-base font-bold text-slate-900 dark:text-white">{q.questionText}</p>

              {q.questionType === "MCQ" && q.options ? (
                <div className="space-y-2">
                  {q.options.map((opt) => (
                    <label key={opt} className="flex cursor-pointer items-center gap-3 rounded-xl border border-slate-200 p-3 text-sm hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-800">
                      <input
                        type="radio"
                        name={`q-${q.id}`}
                        checked={answers[q.id] === opt}
                        onChange={() => setAnswers((prev) => ({ ...prev, [q.id]: opt }))}
                      />
                      <span>{opt}</span>
                    </label>
                  ))}
                </div>
              ) : q.questionType === "TRUE_FALSE" ? (
                <div className="flex gap-3">
                  {["true", "false"].map((val) => (
                    <label key={val} className="flex flex-1 cursor-pointer items-center justify-center gap-2 rounded-xl border border-slate-200 p-3 text-sm font-bold capitalize dark:border-slate-700">
                      <input
                        type="radio"
                        name={`q-${q.id}`}
                        checked={answers[q.id] === val}
                        onChange={() => setAnswers((prev) => ({ ...prev, [q.id]: val }))}
                      />
                      {val}
                    </label>
                  ))}
                </div>
              ) : (
                <textarea
                  rows={5}
                  value={answers[q.id] || ""}
                  onChange={(e) => setAnswers((prev) => ({ ...prev, [q.id]: e.target.value }))}
                  placeholder="Write your answer here..."
                  className="w-full rounded-xl border border-slate-200 bg-slate-50 p-3 text-sm dark:border-slate-700 dark:bg-slate-800"
                />
              )}

              <div className="flex justify-between pt-2">
                <button
                  type="button"
                  disabled={currentIdx === 0}
                  onClick={() => setCurrentIdx((i) => Math.max(0, i - 1))}
                  className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-bold disabled:opacity-40 dark:border-slate-700"
                >
                  Previous
                </button>
                <button
                  type="button"
                  disabled={currentIdx >= questions.length - 1}
                  onClick={() => setCurrentIdx((i) => Math.min(questions.length - 1, i + 1))}
                  className="rounded-xl bg-blue-600 px-4 py-2 text-xs font-bold text-white disabled:opacity-40"
                >
                  Next
                </button>
              </div>
            </main>
          </div>
        )}
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl space-y-7">
      <header>
        <h1 className="flex items-center gap-3 text-3xl font-black">
          <FileCheck2 className="h-8 w-8 text-blue-600" />
          Online Examinations
        </h1>
        <p className="mt-1 text-slate-500">
          Take scheduled exams for your enrolled class and view published results.
        </p>
      </header>

      {notice && <InlineNotice message={notice} tone="success" />}
      {error && <InlineNotice message={error} tone="error" />}

      {loading ? (
        <LoadingState label="Loading published exams…" />
      ) : error && !exams.length ? (
        <ErrorState message={error} onRetry={() => void load()} />
      ) : exams.length === 0 ? (
        <EmptyState title="No exams published" message="Published exams for your class will appear here." />
      ) : (
        <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          {exams.map((exam) => {
            const attempt = attemptByExam.get(exam.id);
            const isPublishedResult = attempt?.status === "PUBLISHED";
            const pct =
              isPublishedResult && attempt?.totalScore !== undefined && exam.totalMarks > 0
                ? Math.round((attempt.totalScore / exam.totalMarks) * 100)
                : null;

            return (
              <article
                key={exam.id}
                className="flex flex-col rounded-3xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900"
              >
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="text-xs font-bold uppercase text-blue-600">{exam.subject}</p>
                    <h2 className="mt-1 text-xl font-black">{exam.title}</h2>
                  </div>
                  <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-bold dark:bg-slate-800">
                    {attempt ? attempt.status : exam.status}
                  </span>
                </div>
                <p className="mt-3 flex-1 text-sm text-slate-500">
                  {exam.description || "No description provided."}
                </p>
                <p className="mt-4 flex items-center gap-1.5 text-xs font-semibold text-slate-500">
                  <CalendarClock className="h-4 w-4" />
                  {new Date(exam.startTime).toLocaleString()} · {exam.totalMarks} marks
                </p>

                {isPublishedResult && attempt && (
                  <div className="mt-4 rounded-2xl border border-emerald-200 bg-emerald-50/70 p-3 text-xs dark:border-emerald-900/50 dark:bg-emerald-950/30">
                    <div className="flex items-center justify-between font-bold text-emerald-800 dark:text-emerald-200">
                      <span className="inline-flex items-center gap-1"><Award className="h-4 w-4" />Published Result</span>
                      <span>{attempt.totalScore ?? 0} / {exam.totalMarks}{pct !== null ? ` (${pct}%)` : ""}</span>
                    </div>
                    {attempt.teacherFeedback && (
                      <p className="mt-1 text-emerald-900 dark:text-emerald-300">
                        Feedback: {attempt.teacherFeedback}
                      </p>
                    )}
                  </div>
                )}

                {(!attempt || attempt.status === "IN_PROGRESS") ? (
                  <button
                    type="button"
                    disabled={saving}
                    onClick={() => void handleStartOrResume(exam)}
                    className="mt-5 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-blue-600 py-2.5 text-sm font-bold text-white hover:bg-blue-700 disabled:opacity-50"
                  >
                    <Play className="h-4 w-4" />
                    {attempt?.status === "IN_PROGRESS" ? "Resume Exam" : "Start Exam"}
                  </button>
                ) : !isPublishedResult ? (
                  <p className="mt-5 inline-flex items-center justify-center gap-1.5 rounded-xl bg-blue-50 py-2.5 text-xs font-bold text-blue-700 dark:bg-blue-950/30 dark:text-blue-300">
                    <CheckCircle2 className="h-4 w-4" />
                    Submitted · Awaiting Result Publication
                  </p>
                ) : null}
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
}
