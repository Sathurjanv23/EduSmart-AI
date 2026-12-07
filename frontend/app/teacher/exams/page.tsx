"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import { Award, CheckCircle2, ClipboardList, FilePlus2, FileText, HelpCircle, Send, Trash2, X } from "lucide-react";
import {
  createExam,
  createQuestion,
  deleteQuestion,
  getExamAttempts,
  getExamsByClass,
  getQuestionsByExam,
  gradeExamAttempt,
  publishExam,
  publishExamResults,
} from "@/app/services/examService";
import { addMarks } from "@/app/services/marksService";
import { getTeacherClassStudents, getTeacherProfile } from "@/app/services/teacherService";
import { Exam, ExamAttempt, Question, Student } from "@/app/types/api";
import { EmptyState, ErrorState, InlineNotice, LoadingState } from "@/components/AsyncState";
import { validateQuestionInput } from "./examUtils";

const EMPTY_EXAM = { title: "", description: "", classId: "", subject: "", totalMarks: 100, passingMarks: 40, examType: "MIXED", startTime: "", endTime: "" };
const EMPTY_MARK = { studentId: "", subject: "", marks: 0, totalMarks: 100, examId: "" };

export default function TeacherExamsPage() {
  const [classes, setClasses] = useState<string[]>([]);
  const [subjects, setSubjects] = useState<string[]>([]);
  const [selectedClass, setSelectedClass] = useState("");
  const [students, setStudents] = useState<Student[]>([]);
  const [exams, setExams] = useState<Exam[]>([]);
  const [examForm, setExamForm] = useState(EMPTY_EXAM);
  const [markForm, setMarkForm] = useState(EMPTY_MARK);
  const [examModal, setExamModal] = useState(false);
  const [marksModal, setMarksModal] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  // Question Bank & Attempts Modal state
  const [activeExam, setActiveExam] = useState<Exam | null>(null);
  const [questionsModal, setQuestionsModal] = useState(false);
  const [questions, setQuestions] = useState<Question[]>([]);
  const [qText, setQText] = useState("");
  const [qType, setQType] = useState<"MCQ" | "TRUE_FALSE" | "ESSAY" | "SHORT_ANSWER">("MCQ");
  const [qOptions, setQOptions] = useState("Option A, Option B, Option C, Option D");
  const [qAnswer, setQAnswer] = useState("Option A");
  const [qMarks, setQMarks] = useState(5);

  const [attemptsModal, setAttemptsModal] = useState(false);
  const [attempts, setAttempts] = useState<ExamAttempt[]>([]);

  const loadProfile = useCallback(async () => { setLoading(true); setError(""); try { const profile = await getTeacherProfile(); setClasses(profile.assignedClassIds); setSubjects(profile.assignedSubjects); const firstClass = profile.assignedClassIds[0] || ""; const firstSubject = profile.assignedSubjects[0] || ""; setSelectedClass(firstClass); setExamForm((current) => ({ ...current, classId: firstClass, subject: firstSubject })); setMarkForm((current) => ({ ...current, subject: firstSubject })); } catch (unknownError: unknown) { setError(messageOf(unknownError, "Could not load your teacher assignments.")); } finally { setLoading(false); } }, []);
  useEffect(() => { void loadProfile(); }, [loadProfile]);
  useEffect(() => { if (!selectedClass) { setStudents([]); setExams([]); return; } let active = true; setLoading(true); setError(""); Promise.all([getTeacherClassStudents(selectedClass), getExamsByClass(selectedClass)]).then(([roster, records]) => { if (active) { setStudents(roster); setExams(records); setMarkForm({ ...EMPTY_MARK, studentId: roster[0]?.id || "", subject: subjects[0] || "" }); } }).catch((unknownError: unknown) => { if (active) setError(messageOf(unknownError, "Could not load this class.")); }).finally(() => { if (active) setLoading(false); }); return () => { active = false; }; }, [selectedClass, subjects]);

  const submitExam = async (event: FormEvent<HTMLFormElement>) => { event.preventDefault(); if (new Date(examForm.startTime).getTime() <= Date.now()) { setError("Exam start time must be in the future."); return; } if (new Date(examForm.endTime) <= new Date(examForm.startTime)) { setError("Exam end time must be after its start time."); return; } if (examForm.passingMarks > examForm.totalMarks) { setError("Passing marks cannot exceed total marks."); return; } setSaving(true); setError(""); try { const created = await createExam({ ...examForm, startTime: examForm.startTime, endTime: examForm.endTime }); setExams((current) => [created, ...current]); setExamModal(false); setNotice("Exam draft created."); } catch (unknownError: unknown) { setError(messageOf(unknownError, "Could not create the exam.")); } finally { setSaving(false); } };
  const publish = async (examId: string) => { setSaving(true); setError(""); try { const published = await publishExam(examId); setExams((current) => current.map((exam) => exam.id === published.id ? published : exam)); setNotice("Exam published to students."); } catch (unknownError: unknown) { setError(messageOf(unknownError, "Could not publish the exam.")); } finally { setSaving(false); } };
  const submitMark = async (event: FormEvent<HTMLFormElement>) => { event.preventDefault(); if (markForm.marks < 0 || markForm.marks > markForm.totalMarks) { setError("Marks must be between zero and total marks."); return; } setSaving(true); setError(""); try { await addMarks({ ...markForm, examId: markForm.examId || undefined }); setNotice("Marks recorded successfully."); setMarksModal(false); } catch (unknownError: unknown) { setError(messageOf(unknownError, "Could not record marks.")); } finally { setSaving(false); } };

  const openQuestions = async (exam: Exam) => {
    setActiveExam(exam);
    setQuestionsModal(true);
    setError("");
    try {
      setQuestions(await getQuestionsByExam(exam.id));
    } catch (err: unknown) {
      setError(messageOf(err, "Could not load questions."));
    }
  };

  const handleAddQuestion = async (e: FormEvent) => {
    e.preventDefault();
    if (!activeExam) return;
    const opts = qType === "MCQ" ? qOptions.split(",").map((s) => s.trim()).filter(Boolean) : [];
    const validationErr = validateQuestionInput(qText, qType, opts, qAnswer, qMarks);
    if (validationErr) {
      setError(validationErr);
      return;
    }
    setSaving(true);
    setError("");
    try {
      const created = await createQuestion({
        examId: activeExam.id,
        questionText: qText.trim(),
        questionType: qType,
        options: opts,
        correctAnswer: qType === "MCQ" || qType === "TRUE_FALSE" ? qAnswer.trim() : "",
        marks: qMarks,
      });
      setQuestions((prev) => [...prev, created]);
      setQText("");
      setNotice("Question added.");
    } catch (err: unknown) {
      setError(messageOf(err, "Could not add question."));
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteQuestion = async (questionId: string) => {
    setSaving(true);
    try {
      await deleteQuestion(questionId);
      setQuestions((prev) => prev.filter((q) => q.id !== questionId));
    } catch (err: unknown) {
      setError(messageOf(err, "Could not delete question."));
    } finally {
      setSaving(false);
    }
  };

  const openAttempts = async (exam: Exam) => {
    setActiveExam(exam);
    setAttemptsModal(true);
    setError("");
    try {
      setAttempts(await getExamAttempts(exam.id));
    } catch (err: unknown) {
      setError(messageOf(err, "Could not load exam attempts."));
    }
  };

  const handleGradeAttempt = async (attemptId: string, feedback: string) => {
    setSaving(true);
    setError("");
    try {
      const updated = await gradeExamAttempt(attemptId, { teacherFeedback: feedback });
      setAttempts((prev) => prev.map((a) => (a.id === updated.id ? updated : a)));
      setNotice("Attempt graded.");
    } catch (err: unknown) {
      setError(messageOf(err, "Could not grade attempt."));
    } finally {
      setSaving(false);
    }
  };

  const handlePublishResults = async () => {
    if (!activeExam) return;
    setSaving(true);
    setError("");
    try {
      const res = await publishExamResults(activeExam.id);
      setNotice(`Published ${res.publishedCount} exam result(s).`);
      setAttempts(await getExamAttempts(activeExam.id));
    } catch (err: unknown) {
      setError(messageOf(err, "Could not publish exam results."));
    } finally {
      setSaving(false);
    }
  };

  return <div className="mx-auto max-w-6xl space-y-7"><header className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center"><div><h1 className="flex items-center gap-3 text-3xl font-black"><FileText className="h-8 w-8 text-blue-600" />Exams and marks</h1><p className="mt-1 text-slate-500">Manage exams and results only for your assigned classes and subjects.</p></div><div className="flex gap-3"><button type="button" disabled={!classes.length || !subjects.length} onClick={() => { setError(""); setMarksModal(true); }} className="flex items-center gap-2 rounded-xl border border-blue-200 px-4 py-3 text-sm font-bold text-blue-700 disabled:opacity-50 dark:border-blue-900 dark:text-blue-300"><Award className="h-4 w-4" />Record marks</button><button type="button" disabled={!classes.length || !subjects.length} onClick={() => { setError(""); setExamModal(true); }} className="flex items-center gap-2 rounded-xl bg-blue-600 px-4 py-3 text-sm font-bold text-white disabled:opacity-50"><FilePlus2 className="h-4 w-4" />Create exam</button></div></header>{notice && <InlineNotice message={notice} />}{error && !examModal && !marksModal && <InlineNotice message={error} tone="error" />}<label className="grid max-w-md gap-1 text-sm font-semibold">Assigned class<select value={selectedClass} onChange={(event) => { setSelectedClass(event.target.value); setExamForm((current) => ({ ...current, classId: event.target.value })); }} className="field">{classes.map((classId) => <option key={classId}>{classId}</option>)}</select></label>{loading ? <LoadingState label="Loading class exams…" /> : error && !exams.length ? <ErrorState message={error} onRetry={() => void loadProfile()} /> : !classes.length ? <EmptyState title="No assigned classes" message="Ask an administrator to configure your teacher profile." /> : exams.length === 0 ? <EmptyState title="No exams for this class" message="Create the first exam draft for this class." /> : <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">{exams.map((exam) => <article key={exam.id} className="rounded-3xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900"><div className="flex justify-between gap-3"><div><p className="text-xs font-bold uppercase text-blue-600">{exam.subject}</p><h2 className="mt-1 text-xl font-black">{exam.title}</h2></div><span className="h-fit rounded-full bg-slate-100 px-3 py-1 text-xs font-bold dark:bg-slate-800">{exam.status}</span></div><p className="mt-3 text-sm text-slate-500">{exam.description || "No description."}</p><p className="mt-4 text-xs text-slate-500">{formatDate(exam.startTime)} · {exam.totalMarks} marks</p>
<div className="mt-4 flex flex-wrap gap-2">
  <button type="button" onClick={() => void openQuestions(exam)} className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-slate-200 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200"><HelpCircle className="h-3.5 w-3.5" />Questions</button>
  <button type="button" onClick={() => void openAttempts(exam)} className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-slate-200 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200"><ClipboardList className="h-3.5 w-3.5" />Attempts</button>
</div>
{exam.status === "DRAFT" && <button type="button" disabled={saving} onClick={() => void publish(exam.id)} className="mt-3 flex w-full items-center justify-center gap-2 rounded-xl bg-blue-600 py-2.5 text-sm font-bold text-white disabled:opacity-60"><Send className="h-4 w-4" />Publish</button>}</article>)}</div>}
    {examModal && <Modal title="Create exam" close={() => setExamModal(false)}><form onSubmit={submitExam} className="space-y-4"><Field label="Title"><input required minLength={3} value={examForm.title} onChange={(event) => setExamForm({ ...examForm, title: event.target.value })} className="field" /></Field><Field label="Description"><textarea rows={3} value={examForm.description} onChange={(event) => setExamForm({ ...examForm, description: event.target.value })} className="field" /></Field><div className="grid gap-4 sm:grid-cols-2"><Field label="Assigned class"><select value={examForm.classId} onChange={(event) => setExamForm({ ...examForm, classId: event.target.value })} className="field">{classes.map((item) => <option key={item}>{item}</option>)}</select></Field><Field label="Assigned subject"><select value={examForm.subject} onChange={(event) => setExamForm({ ...examForm, subject: event.target.value })} className="field">{subjects.map((item) => <option key={item}>{item}</option>)}</select></Field></div><div className="grid gap-4 sm:grid-cols-2"><Field label="Starts"><input required type="datetime-local" value={examForm.startTime} onChange={(event) => setExamForm({ ...examForm, startTime: event.target.value })} className="field" /></Field><Field label="Ends"><input required type="datetime-local" value={examForm.endTime} onChange={(event) => setExamForm({ ...examForm, endTime: event.target.value })} className="field" /></Field></div><div className="grid gap-4 sm:grid-cols-3"><Field label="Total"><input required type="number" min={1} value={examForm.totalMarks} onChange={(event) => setExamForm({ ...examForm, totalMarks: Number(event.target.value) })} className="field" /></Field><Field label="Pass"><input required type="number" min={0} value={examForm.passingMarks} onChange={(event) => setExamForm({ ...examForm, passingMarks: Number(event.target.value) })} className="field" /></Field><Field label="Type"><select value={examForm.examType} onChange={(event) => setExamForm({ ...examForm, examType: event.target.value })} className="field"><option>MCQ</option><option>ESSAY</option><option>MIXED</option></select></Field></div>{error && <InlineNotice message={error} tone="error" />}<button disabled={saving} className="primary-button">{saving ? "Creating…" : "Create draft"}</button></form></Modal>}
    {marksModal && <Modal title="Record marks" close={() => setMarksModal(false)}><form onSubmit={submitMark} className="space-y-4"><Field label="Student"><select required value={markForm.studentId} onChange={(event) => setMarkForm({ ...markForm, studentId: event.target.value })} className="field"><option value="">Select a student</option>{students.map((student) => <option key={student.id} value={student.id}>{student.name}</option>)}</select></Field><Field label="Assigned subject"><select value={markForm.subject} onChange={(event) => setMarkForm({ ...markForm, subject: event.target.value })} className="field">{subjects.map((subject) => <option key={subject}>{subject}</option>)}</select></Field><Field label="Exam (optional)"><select value={markForm.examId} onChange={(event) => { const exam = exams.find((item) => item.id === event.target.value); setMarkForm({ ...markForm, examId: event.target.value, totalMarks: exam?.totalMarks || markForm.totalMarks, subject: exam?.subject || markForm.subject }); }} className="field"><option value="">General assessment</option>{exams.map((exam) => <option key={exam.id} value={exam.id}>{exam.title}</option>)}</select></Field><div className="grid grid-cols-2 gap-4"><Field label="Marks"><input required type="number" min={0} max={markForm.totalMarks} value={markForm.marks} onChange={(event) => setMarkForm({ ...markForm, marks: Number(event.target.value) })} className="field" /></Field><Field label="Total marks"><input required type="number" min={1} value={markForm.totalMarks} onChange={(event) => setMarkForm({ ...markForm, totalMarks: Number(event.target.value) })} className="field" /></Field></div>{error && <InlineNotice message={error} tone="error" />}<button disabled={saving || !students.length} className="primary-button">{saving ? "Saving…" : "Save marks"}</button></form></Modal>}
    {questionsModal && activeExam && (
      <Modal title={`Question Bank · ${activeExam.title}`} close={() => setQuestionsModal(false)}>
        <div className="space-y-5">
          <form onSubmit={handleAddQuestion} className="space-y-3 rounded-2xl border border-slate-200 p-4 dark:border-slate-700">
            <Field label="Question Text"><input required value={qText} onChange={(e) => setQText(e.target.value)} className="field" placeholder="Enter question..." /></Field>
            <div className="grid gap-3 sm:grid-cols-3">
              <Field label="Type"><select value={qType} onChange={(e) => setQType(e.target.value as "MCQ" | "TRUE_FALSE" | "ESSAY" | "SHORT_ANSWER")} className="field"><option value="MCQ">MCQ</option><option value="TRUE_FALSE">True/False</option><option value="SHORT_ANSWER">Short Answer</option><option value="ESSAY">Essay</option></select></Field>
              <Field label="Marks"><input type="number" min={1} max={500} value={qMarks} onChange={(e) => setQMarks(Number(e.target.value))} className="field" /></Field>
              {(qType === "MCQ" || qType === "TRUE_FALSE") && <Field label="Correct Answer"><input value={qAnswer} onChange={(e) => setQAnswer(e.target.value)} className="field" /></Field>}
            </div>
            {qType === "MCQ" && <Field label="Options (comma-separated)"><input value={qOptions} onChange={(e) => setQOptions(e.target.value)} className="field" /></Field>}
            {error && <InlineNotice message={error} tone="error" />}
            <button disabled={saving} className="primary-button">{saving ? "Adding…" : "Add Question"}</button>
          </form>
          <div className="space-y-2">
            {questions.length === 0 ? <p className="text-xs text-slate-500">No questions added yet.</p> : questions.map((q, idx) => (
              <div key={q.id} className="flex items-start justify-between gap-3 rounded-xl border border-slate-200 p-3 text-xs dark:border-slate-700">
                <div><p className="font-bold">{idx + 1}. {q.questionText}</p><p className="text-slate-500">{q.questionType} · {q.marks} marks {q.correctAnswer ? `· Key: ${q.correctAnswer}` : ""}</p></div>
                <button type="button" onClick={() => void handleDeleteQuestion(q.id)} aria-label="Delete question" className="text-rose-600 hover:text-rose-700"><Trash2 className="h-4 w-4" /></button>
              </div>
            ))}
          </div>
        </div>
      </Modal>
    )}
    {attemptsModal && activeExam && (
      <Modal title={`Attempts & Results · ${activeExam.title}`} close={() => setAttemptsModal(false)}>
        <div className="space-y-4">
          <div className="flex justify-end">
            <button type="button" disabled={saving || attempts.every((a) => a.status !== "GRADED")} onClick={() => void handlePublishResults()} className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-bold text-white disabled:opacity-50"><CheckCircle2 className="h-4 w-4" />Publish Graded Results</button>
          </div>
          {attempts.length === 0 ? <p className="text-xs text-slate-500">No student attempts recorded yet.</p> : attempts.map((att) => (
            <div key={att.id} className="rounded-xl border border-slate-200 p-3 text-xs dark:border-slate-700">
              <div className="flex items-center justify-between"><span className="font-mono font-bold">Student {att.studentId}</span><span className="rounded-full bg-slate-100 px-2.5 py-0.5 font-bold dark:bg-slate-800">{att.status}</span></div>
              <p className="mt-1 text-slate-500">Score: {att.totalScore ?? 0} / {att.maxScore ?? activeExam.totalMarks}</p>
              {att.status === "SUBMITTED" && (
                <button type="button" disabled={saving} onClick={() => void handleGradeAttempt(att.id, "Reviewed")} className="mt-2 rounded-lg bg-blue-600 px-3 py-1.5 font-bold text-white">Mark Graded</button>
              )}
            </div>
          ))}
        </div>
      </Modal>
    )}
  </div>;
}

function Modal({ title, close, children }: { title: string; close: () => void; children: React.ReactNode }) { return <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4" role="dialog" aria-modal="true"><div className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-3xl bg-white p-7 dark:bg-slate-900"><div className="mb-5 flex justify-between"><h2 className="text-xl font-black">{title}</h2><button type="button" onClick={close} aria-label="Close"><X className="h-5 w-5" /></button></div>{children}</div></div>; }
function Field({ label, children }: { label: string; children: React.ReactNode }) { return <label className="grid gap-1 text-sm font-semibold">{label}{children}</label>; }
function formatDate(value: string) { const date = new Date(value); return Number.isNaN(date.getTime()) ? value : date.toLocaleString(); }
function messageOf(error: unknown, fallback: string) { return error instanceof Error ? error.message : fallback; }
