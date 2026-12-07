"use client";

import { FormEvent, useCallback, useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import {
  AlertCircle,
  AlertTriangle,
  BookOpen,
  Calendar,
  CheckCircle2,
  ChevronRight,
  Clock,
  FileText,
  Lock,
  Search,
  Send,
  Sparkles,
  X,
} from "lucide-react";
import {
  getAssignments,
  getAssignmentSubmissions,
  gradeSubmission,
  markSubmissionUnderReview,
  publishAssignmentGrades,
} from "@/app/services/assignmentService";
import { getTeacherProfile, TeacherProfile } from "@/app/services/teacherService";
import { Assignment, AssignmentSubmission } from "@/app/types/api";
import { EmptyState, ErrorState, InlineNotice, LoadingState } from "@/components/AsyncState";
import { ProtectedFileButton } from "@/components/ProtectedFileButton";
import {
  filterSubmissions,
  formatSubmissionStatus,
  InboxFilter,
  MAX_FEEDBACK_LENGTH,
  validateSubmissionGrade,
} from "./gradingUtils";

export default function TeacherAssignmentGradingPage() {
  const [profile, setProfile] = useState<TeacherProfile | null>(null);
  const [assignments, setAssignments] = useState<Assignment[]>([]);
  const [selectedClass, setSelectedClass] = useState("");
  const [selectedSubject, setSelectedSubject] = useState("");
  const [selectedAssignmentId, setSelectedAssignmentId] = useState("");

  const [submissions, setSubmissions] = useState<AssignmentSubmission[]>([]);
  const [selectedSubmissionId, setSelectedSubmissionId] = useState("");
  const [searchQuery, setSearchQuery] = useState("");
  const [inboxFilter, setInboxFilter] = useState<InboxFilter>("ALL");

  // Grading form state
  const [marksInput, setMarksInput] = useState("");
  const [feedbackInput, setFeedbackInput] = useState("");
  const [isDirty, setIsDirty] = useState(false);

  // Async & UI states
  const [loading, setLoading] = useState(true);
  const [loadingSubmissions, setLoadingSubmissions] = useState(false);
  const [saving, setSaving] = useState(false);
  const [markingReview, setMarkingReview] = useState(false);
  const [publishing, setPublishing] = useState(false);
  const [showPublishModal, setShowPublishModal] = useState(false);
  const [confirmPartial, setConfirmPartial] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  // Sequence counter to discard stale async responses when switching assignments
  const requestSeqRef = useRef(0);

  // 1. Load teacher profile and authorized assignments
  const loadInitialData = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [teacherProfile, allAssignments] = await Promise.all([
        getTeacherProfile(),
        getAssignments(),
      ]);
      setProfile(teacherProfile);

      // Filter assignments to teacher's authorized classes & subjects
      const authorized = allAssignments.filter(
        (a) =>
          teacherProfile.assignedClassIds.includes(a.classId) &&
          teacherProfile.assignedSubjects.includes(a.subject)
      );
      setAssignments(authorized);

      const initialClass = teacherProfile.assignedClassIds[0] || "";
      const initialSubject = teacherProfile.assignedSubjects[0] || "";
      setSelectedClass(initialClass);
      setSelectedSubject(initialSubject);

      const firstMatch = authorized.find(
        (a) => a.classId === initialClass && a.subject === initialSubject
      ) || authorized[0];

      if (firstMatch) {
        setSelectedClass(firstMatch.classId);
        setSelectedSubject(firstMatch.subject);
        setSelectedAssignmentId(firstMatch.id);
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Could not load grading workspace.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadInitialData();
  }, [loadInitialData]);

  // Filtered assignments for selected class & subject
  const filteredAssignments = useMemo(() => {
    return assignments.filter(
      (a) =>
        (!selectedClass || a.classId === selectedClass) &&
        (!selectedSubject || a.subject === selectedSubject)
    );
  }, [assignments, selectedClass, selectedSubject]);

  const activeAssignment = useMemo(
    () => assignments.find((a) => a.id === selectedAssignmentId) || null,
    [assignments, selectedAssignmentId]
  );

  // 2. Load submissions when selectedAssignmentId changes
  const loadSubmissions = useCallback(async (assignmentId: string) => {
    if (!assignmentId) {
      setSubmissions([]);
      setSelectedSubmissionId("");
      return;
    }

    const seq = ++requestSeqRef.current;
    setLoadingSubmissions(true);
    setSubmissions([]);
    setSelectedSubmissionId("");
    setError("");
    setNotice("");

    try {
      const records = await getAssignmentSubmissions(assignmentId);
      if (seq !== requestSeqRef.current) return; // Discard stale response
      setSubmissions(records);
      if (records.length > 0) {
        setSelectedSubmissionId(records[0].id);
      }
    } catch (err: unknown) {
      if (seq !== requestSeqRef.current) return;
      setError(err instanceof Error ? err.message : "Could not load student submissions.");
    } finally {
      if (seq === requestSeqRef.current) {
        setLoadingSubmissions(false);
      }
    }
  }, []);

  useEffect(() => {
    void loadSubmissions(selectedAssignmentId);
  }, [selectedAssignmentId, loadSubmissions]);

  const activeSubmission = useMemo(
    () => submissions.find((s) => s.id === selectedSubmissionId) || null,
    [submissions, selectedSubmissionId]
  );

  // Sync grading form when activeSubmission changes
  useEffect(() => {
    if (!activeSubmission) {
      setMarksInput("");
      setFeedbackInput("");
      setIsDirty(false);
      return;
    }
    setMarksInput(
      activeSubmission.marksObtained !== undefined && activeSubmission.marksObtained !== null
        ? String(activeSubmission.marksObtained)
        : ""
    );
    setFeedbackInput(activeSubmission.feedback || "");
    setIsDirty(false);
  }, [activeSubmission]);

  // Unsaved changes guard
  const confirmDiscardIfDirty = (message: string) => {
    if (!isDirty) return true;
    return window.confirm(message);
  };

  const handleClassChange = (newClass: string) => {
    if (!confirmDiscardIfDirty("You have unsaved grading changes. Discard and switch class?")) return;
    setSelectedClass(newClass);
    const nextMatch = assignments.find(
      (a) => a.classId === newClass && (!selectedSubject || a.subject === selectedSubject)
    );
    setSelectedAssignmentId(nextMatch ? nextMatch.id : "");
  };

  const handleSubjectChange = (newSubject: string) => {
    if (!confirmDiscardIfDirty("You have unsaved grading changes. Discard and switch subject?")) return;
    setSelectedSubject(newSubject);
    const nextMatch = assignments.find(
      (a) => (!selectedClass || a.classId === selectedClass) && a.subject === newSubject
    );
    setSelectedAssignmentId(nextMatch ? nextMatch.id : "");
  };

  const handleAssignmentChange = (newId: string) => {
    if (!confirmDiscardIfDirty("You have unsaved grading changes. Discard and switch assignment?")) return;
    setSelectedAssignmentId(newId);
  };

  const handleSelectSubmission = (subId: string) => {
    if (subId === selectedSubmissionId) return;
    if (!confirmDiscardIfDirty("You have unsaved grading changes. Discard and open another submission?")) return;
    setNotice("");
    setError("");
    setSelectedSubmissionId(subId);
  };

  // Filtered inbox list
  const visibleSubmissions = useMemo(
    () => filterSubmissions(submissions, searchQuery, inboxFilter),
    [submissions, searchQuery, inboxFilter]
  );

  // Summary statistics
  const stats = useMemo(() => {
    const total = submissions.length;
    const published = submissions.filter((s) => s.status === "PUBLISHED" || s.published).length;
    const draftGraded = submissions.filter((s) => s.status === "GRADED" && !s.published).length;
    const awaiting = total - published - draftGraded;
    const late = submissions.filter((s) => s.lateSubmission || s.status === "LATE").length;
    return { total, awaiting, draftGraded, published, late };
  }, [submissions]);

  const isPublished = Boolean(
    activeSubmission && (activeSubmission.status === "PUBLISHED" || activeSubmission.published)
  );

  const validation = useMemo(() => {
    if (!activeAssignment || !activeSubmission) {
      return { valid: false };
    }
    return validateSubmissionGrade(
      marksInput,
      feedbackInput,
      activeAssignment.maxMarks,
      isPublished
    );
  }, [activeAssignment, activeSubmission, marksInput, feedbackInput, isPublished]);

  // Mark as Under Review
  const handleMarkUnderReview = async () => {
    if (!activeSubmission || markingReview || isPublished) return;
    setMarkingReview(true);
    setError("");
    setNotice("");
    try {
      const updated = await markSubmissionUnderReview(activeSubmission.id);
      setSubmissions((prev) => prev.map((s) => (s.id === updated.id ? updated : s)));
      setNotice("Submission marked as Under Review.");
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Could not update review status.");
    } finally {
      setMarkingReview(false);
    }
  };

  // Save Draft Grade
  const handleSaveDraft = async (e: FormEvent) => {
    e.preventDefault();
    if (!activeSubmission || !activeAssignment || saving || !validation.valid || !isDirty) return;

    setSaving(true);
    setError("");
    setNotice("");

    try {
      const numericMarks = parseInt(marksInput.trim(), 10);
      const updated = await gradeSubmission(activeSubmission.id, {
        marks: numericMarks,
        feedback: feedbackInput.trim(),
      });
      setSubmissions((prev) => prev.map((s) => (s.id === updated.id ? updated : s)));
      setIsDirty(false);
      setNotice("Draft grade saved successfully.");
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Failed to save draft grade.");
    } finally {
      setSaving(false);
    }
  };

  // Publish Graded Submissions
  const handlePublishGrades = async () => {
    if (!activeAssignment || publishing || isDirty) return;
    setPublishing(true);
    setError("");
    setNotice("");
    try {
      const response = await publishAssignmentGrades({
        assignmentId: activeAssignment.id,
        allowPartial: confirmPartial || stats.awaiting === 0,
      });
      setShowPublishModal(false);
      setConfirmPartial(false);
      setNotice(response.message || `Published ${response.publishedCount} submission(s).`);
      await loadSubmissions(activeAssignment.id);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Failed to publish assignment grades.");
    } finally {
      setPublishing(false);
    }
  };

  if (loading) return <LoadingState label="Loading grading workspace…" />;
  if (error && !profile) return <ErrorState message={error} onRetry={() => void loadInitialData()} />;

  return (
    <div className="mx-auto max-w-7xl space-y-6">
      {/* Breadcrumbs & Header */}
      <div className="space-y-2">
        <nav aria-label="Breadcrumb" className="flex items-center gap-1.5 text-xs font-semibold text-slate-500">
          <Link href="/teacher/dashboard" className="hover:text-blue-600">
            Teacher
          </Link>
          <ChevronRight className="h-3.5 w-3.5" />
          <Link href="/teacher/assignments" className="hover:text-blue-600">
            Assignments
          </Link>
          <ChevronRight className="h-3.5 w-3.5" />
          <span className="text-slate-900 dark:text-white">Grading Workspace</span>
        </nav>

        <header className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <h1 className="flex items-center gap-2.5 text-3xl font-black text-slate-900 dark:text-white">
              <Sparkles className="h-7 w-7 text-blue-600" />
              Assignment Grading Workspace
            </h1>
            <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
              Review student submissions, inspect protected attachments, and save draft grades.
            </p>
          </div>
          <div className="flex items-center gap-2.5">
            <Link
              href="/teacher/assignments"
              className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-xs font-bold text-slate-700 shadow-sm transition hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200"
            >
              <BookOpen className="h-4 w-4 text-blue-600" />
              Manage Assignments
            </Link>
            {activeAssignment && (
              <button
                type="button"
                onClick={() => {
                  setConfirmPartial(false);
                  setShowPublishModal(true);
                }}
                disabled={publishing || saving || isDirty || stats.draftGraded === 0}
                className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-xs font-bold text-white shadow-sm transition hover:bg-emerald-700 disabled:opacity-50"
              >
                <Send className="h-4 w-4" />
                Publish Grades
              </button>
            )}
          </div>
        </header>
      </div>

      {/* Global Notices */}
      {notice && <InlineNotice message={notice} tone="success" />}
      {error && profile && <InlineNotice message={error} tone="error" />}

      {activeAssignment && stats.awaiting > 0 && stats.draftGraded > 0 && (
        <div className="flex items-center gap-3 rounded-2xl border border-amber-200 bg-amber-50/80 p-4 text-xs font-semibold text-amber-900 dark:border-amber-900/60 dark:bg-amber-950/30 dark:text-amber-200">
          <AlertTriangle className="h-4 w-4 shrink-0 text-amber-600" />
          <span>
            {stats.awaiting} submission{stats.awaiting > 1 ? "s are" : " is"} still awaiting grading.
            Grade all submissions or confirm partial publication when publishing.
          </span>
        </div>
      )}

      {/* Context Selectors */}
      <section className="grid gap-4 rounded-3xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900 md:grid-cols-3">
        <label className="grid gap-1.5 text-xs font-bold text-slate-600 dark:text-slate-300">
          Assigned Class
          <select
            value={selectedClass}
            onChange={(e) => handleClassChange(e.target.value)}
            className="rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-sm font-semibold text-slate-900 focus:border-blue-600 focus:outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          >
            {(profile?.assignedClassIds || []).map((c) => (
              <option key={c} value={c}>
                {c}
              </option>
            ))}
          </select>
        </label>

        <label className="grid gap-1.5 text-xs font-bold text-slate-600 dark:text-slate-300">
          Assigned Subject
          <select
            value={selectedSubject}
            onChange={(e) => handleSubjectChange(e.target.value)}
            className="rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-sm font-semibold text-slate-900 focus:border-blue-600 focus:outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          >
            {(profile?.assignedSubjects || []).map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
        </label>

        <label className="grid gap-1.5 text-xs font-bold text-slate-600 dark:text-slate-300">
          Assignment
          <select
            value={selectedAssignmentId}
            onChange={(e) => handleAssignmentChange(e.target.value)}
            disabled={filteredAssignments.length === 0}
            className="rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-sm font-semibold text-slate-900 focus:border-blue-600 focus:outline-none disabled:opacity-60 dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          >
            {filteredAssignments.length === 0 ? (
              <option value="">No assignments for this class/subject</option>
            ) : (
              filteredAssignments.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.title} ({a.maxMarks} pts)
                </option>
              ))
            )}
          </select>
        </label>
      </section>

      {!activeAssignment ? (
        <EmptyState
          title="No assignment selected"
          message="Select an assigned class, subject, and assignment to review student submissions."
        />
      ) : (
        <>
          {/* Assignment Context & Stats */}
          <section className="grid gap-4 rounded-3xl border border-slate-200 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900 lg:grid-cols-[1.4fr_1fr]">
            <div className="space-y-2">
              <div className="flex flex-wrap items-center gap-2">
                <span className="rounded-full bg-blue-50 px-3 py-1 text-xs font-bold text-blue-700 dark:bg-blue-950 dark:text-blue-300">
                  {activeAssignment.subject} · {activeAssignment.classId}
                </span>
                <span className="inline-flex items-center gap-1 text-xs font-semibold text-slate-500">
                  <Calendar className="h-3.5 w-3.5" />
                  Due {new Date(activeAssignment.dueDate).toLocaleString()}
                </span>
                <span className="text-xs font-bold text-slate-700 dark:text-slate-300">
                  · Max {activeAssignment.maxMarks} marks
                </span>
              </div>
              <h2 className="text-xl font-black text-slate-900 dark:text-white">
                {activeAssignment.title}
              </h2>
              <p className="text-sm text-slate-500 dark:text-slate-400">
                {activeAssignment.description || "No assignment description provided."}
              </p>
            </div>

            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-2">
              <div className="rounded-2xl bg-slate-50 p-3 dark:bg-slate-800/60">
                <p className="text-[11px] font-bold uppercase text-slate-400">Total</p>
                <p className="mt-1 text-xl font-black text-slate-900 dark:text-white">{stats.total}</p>
              </div>
              <div className="rounded-2xl bg-amber-50/70 p-3 dark:bg-amber-950/30">
                <p className="text-[11px] font-bold uppercase text-amber-600">Awaiting Review</p>
                <p className="mt-1 text-xl font-black text-amber-700 dark:text-amber-300">{stats.awaiting}</p>
              </div>
              <div className="rounded-2xl bg-blue-50/70 p-3 dark:bg-blue-950/30">
                <p className="text-[11px] font-bold uppercase text-blue-600">Draft Graded</p>
                <p className="mt-1 text-xl font-black text-blue-700 dark:text-blue-300">{stats.draftGraded}</p>
              </div>
              <div className="rounded-2xl bg-emerald-50/70 p-3 dark:bg-emerald-950/30">
                <p className="text-[11px] font-bold uppercase text-emerald-600">Published</p>
                <p className="mt-1 text-xl font-black text-emerald-700 dark:text-emerald-300">{stats.published}</p>
              </div>
            </div>
          </section>

          {/* Two-Panel Workspace */}
          {loadingSubmissions ? (
            <LoadingState label="Loading student submissions…" />
          ) : submissions.length === 0 ? (
            <EmptyState
              title="No submissions yet"
              message="No students have submitted work for this assignment yet."
            />
          ) : (
            <div className="grid gap-6 lg:grid-cols-[360px_1fr]">
              {/* Left Panel: Submissions Inbox */}
              <aside className="flex flex-col rounded-3xl border border-slate-200 bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
                <div className="space-y-3 border-b border-slate-200 p-4 dark:border-slate-800">
                  <div className="relative">
                    <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                    <input
                      type="text"
                      placeholder="Search student ID or text…"
                      aria-label="Search submissions"
                      value={searchQuery}
                      onChange={(e) => setSearchQuery(e.target.value)}
                      className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2 pl-9 pr-3 text-xs font-medium focus:border-blue-600 focus:outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                    />
                  </div>

                  <div className="flex flex-wrap gap-1.5">
                    {(
                      [
                        { id: "ALL", label: "All" },
                        { id: "AWAITING_REVIEW", label: "Awaiting" },
                        { id: "DRAFT_GRADED", label: "Drafts" },
                        { id: "PUBLISHED", label: "Published" },
                        { id: "LATE", label: "Late" },
                      ] as { id: InboxFilter; label: string }[]
                    ).map((tab) => (
                      <button
                        key={tab.id}
                        type="button"
                        onClick={() => setInboxFilter(tab.id)}
                        className={`rounded-lg px-2.5 py-1 text-[11px] font-bold transition ${
                          inboxFilter === tab.id
                            ? "bg-blue-600 text-white"
                            : "bg-slate-100 text-slate-600 hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-300"
                        }`}
                      >
                        {tab.label}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="max-h-[560px] divide-y divide-slate-100 overflow-y-auto dark:divide-slate-800">
                  {visibleSubmissions.length === 0 ? (
                    <p className="p-6 text-center text-xs text-slate-500">
                      No submissions match your filter.
                    </p>
                  ) : (
                    visibleSubmissions.map((sub) => {
                      const statusMeta = formatSubmissionStatus(sub.status);
                      const isSelected = sub.id === selectedSubmissionId;
                      return (
                        <button
                          key={sub.id}
                          type="button"
                          onClick={() => handleSelectSubmission(sub.id)}
                          className={`w-full p-4 text-left transition ${
                            isSelected
                              ? "bg-blue-50/70 dark:bg-blue-950/30"
                              : "hover:bg-slate-50 dark:hover:bg-slate-800/40"
                          }`}
                        >
                          <div className="flex items-start justify-between gap-2">
                            <span className="font-mono text-xs font-bold text-slate-900 dark:text-white">
                              Student {sub.studentId || "Unknown"}
                            </span>
                            <span className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${statusMeta.badgeClass}`}>
                              {statusMeta.label}
                            </span>
                          </div>
                          <div className="mt-1.5 flex items-center justify-between text-[11px] text-slate-500">
                            <span>{new Date(sub.submittedAt).toLocaleDateString()}</span>
                            {sub.marksObtained !== undefined && sub.marksObtained !== null && (
                              <span className="font-bold text-slate-700 dark:text-slate-300">
                                {sub.marksObtained} / {activeAssignment.maxMarks}
                              </span>
                            )}
                          </div>
                          {sub.submissionFileUrl && (
                            <div className="mt-1.5 inline-flex items-center gap-1 text-[11px] font-semibold text-blue-600">
                              <FileText className="h-3 w-3" />
                              Attachment included
                            </div>
                          )}
                        </button>
                      );
                    })
                  )}
                </div>
              </aside>

              {/* Right Panel: Submission Review & Grading Form */}
              <main className="rounded-3xl border border-slate-200 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
                {!activeSubmission ? (
                  <EmptyState
                    title="Select a submission"
                    message="Choose a student submission from the inbox to review and grade."
                  />
                ) : (
                  <div className="space-y-6">
                    {/* Submission Header */}
                    <div className="flex flex-wrap items-start justify-between gap-4 border-b border-slate-200 pb-4 dark:border-slate-800">
                      <div>
                        <div className="flex items-center gap-2">
                          <h3 className="font-mono text-lg font-black text-slate-900 dark:text-white">
                            Student {activeSubmission.studentId}
                          </h3>
                          {activeSubmission.lateSubmission && (
                            <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 px-2.5 py-0.5 text-xs font-bold text-amber-700">
                              <Clock className="h-3 w-3" />
                              Late
                            </span>
                          )}
                        </div>
                        <p className="mt-1 text-xs text-slate-500">
                          Submitted on {new Date(activeSubmission.submittedAt).toLocaleString()}
                        </p>
                      </div>

                      <div className="flex items-center gap-2">
                        {(activeSubmission.status === "SUBMITTED" || activeSubmission.status === "LATE") && (
                          <button
                            type="button"
                            onClick={() => void handleMarkUnderReview()}
                            disabled={markingReview}
                            className="rounded-xl border border-indigo-200 bg-indigo-50 px-3.5 py-2 text-xs font-bold text-indigo-700 transition hover:bg-indigo-100 disabled:opacity-50 dark:border-indigo-900 dark:bg-indigo-950/50 dark:text-indigo-300"
                          >
                            {markingReview ? "Updating…" : "Mark Under Review"}
                          </button>
                        )}
                        <span
                          className={`rounded-full px-3 py-1 text-xs font-bold ${
                            formatSubmissionStatus(activeSubmission.status).badgeClass
                          }`}
                        >
                          {formatSubmissionStatus(activeSubmission.status).label}
                        </span>
                      </div>
                    </div>

                    {/* Student Work Content */}
                    <div className="space-y-4 rounded-2xl border border-slate-200 bg-slate-50/60 p-4 dark:border-slate-800 dark:bg-slate-800/40">
                      <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500">
                        Submitted Work
                      </h4>
                      <p className="whitespace-pre-wrap text-sm text-slate-800 dark:text-slate-200">
                        {activeSubmission.submissionText || "No written text provided."}
                      </p>
                      {activeSubmission.submissionFileUrl && (
                        <div className="pt-2">
                          <ProtectedFileButton fileUrl={activeSubmission.submissionFileUrl} />
                        </div>
                      )}
                    </div>

                    {/* Grading Form */}
                    <form onSubmit={handleSaveDraft} className="space-y-4">
                      {isPublished && (
                        <div className="flex items-center gap-2 rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-xs font-bold text-emerald-800 dark:border-emerald-900 dark:bg-emerald-950/40 dark:text-emerald-300">
                          <Lock className="h-4 w-4 shrink-0" />
                          This grade has been published and is read-only.
                        </div>
                      )}

                      <div className="grid gap-4 sm:grid-cols-2">
                        <label className="grid gap-1.5 text-xs font-bold text-slate-600 dark:text-slate-300">
                          Marks Obtained (Max {activeAssignment.maxMarks})
                          <input
                            type="number"
                            min={0}
                            max={activeAssignment.maxMarks}
                            disabled={isPublished}
                            value={marksInput}
                            onChange={(e) => {
                              setMarksInput(e.target.value);
                              setIsDirty(true);
                            }}
                            placeholder={`0 - ${activeAssignment.maxMarks}`}
                            className="rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-sm font-bold text-slate-900 focus:border-blue-600 focus:outline-none disabled:bg-slate-100 dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                          />
                          {isDirty && validation.marksError && (
                            <span className="flex items-center gap-1 text-[11px] font-semibold text-rose-600">
                              <AlertCircle className="h-3.5 w-3.5" />
                              {validation.marksError}
                            </span>
                          )}
                        </label>

                        <div className="flex flex-col justify-center rounded-xl border border-slate-200 bg-slate-50 px-4 py-2.5 dark:border-slate-700 dark:bg-slate-800/60">
                          <span className="text-[11px] font-bold uppercase text-slate-400">
                            Maximum Marks
                          </span>
                          <span className="mt-0.5 text-lg font-black text-slate-900 dark:text-white">
                            {activeAssignment.maxMarks}
                          </span>
                        </div>
                      </div>

                      <label className="grid gap-1.5 text-xs font-bold text-slate-600 dark:text-slate-300">
                        Teacher Feedback
                        <textarea
                          rows={4}
                          disabled={isPublished}
                          maxLength={MAX_FEEDBACK_LENGTH + 50}
                          value={feedbackInput}
                          onChange={(e) => {
                            setFeedbackInput(e.target.value);
                            setIsDirty(true);
                          }}
                          placeholder="Provide constructive feedback for the student..."
                          className="rounded-xl border border-slate-200 bg-white p-3.5 text-sm text-slate-900 focus:border-blue-600 focus:outline-none disabled:bg-slate-100 dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                        />
                        <div className="flex justify-between text-[11px] text-slate-400">
                          <span>
                            {validation.feedbackError && (
                              <span className="font-semibold text-rose-600">
                                {validation.feedbackError}
                              </span>
                            )}
                          </span>
                          <span>
                            {feedbackInput.length} / {MAX_FEEDBACK_LENGTH}
                          </span>
                        </div>
                      </label>

                      {!isPublished && (
                        <div className="flex items-center justify-end gap-3 pt-2">
                          <button
                            type="submit"
                            disabled={saving || !isDirty || !validation.valid}
                            className="inline-flex items-center gap-2 rounded-xl bg-blue-600 px-5 py-2.5 text-sm font-bold text-white shadow-sm transition hover:bg-blue-700 disabled:opacity-50"
                          >
                            <CheckCircle2 className="h-4 w-4" />
                            {saving ? "Saving Draft…" : "Save Draft"}
                          </button>
                        </div>
                      )}
                    </form>
                  </div>
                )}
              </main>
            </div>
          )}
        </>
      )}

      {/* Publish Confirmation Modal */}
      {showPublishModal && activeAssignment && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="publish-modal-title"
        >
          <div className="w-full max-w-md rounded-3xl bg-white p-6 shadow-xl dark:bg-slate-900">
            <div className="flex items-center justify-between">
              <h2 id="publish-modal-title" className="text-lg font-black text-slate-900 dark:text-white">
                Publish Assignment Grades
              </h2>
              <button
                type="button"
                onClick={() => setShowPublishModal(false)}
                aria-label="Close modal"
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <p className="mt-3 text-sm text-slate-600 dark:text-slate-300">
              You are about to publish <strong>{stats.draftGraded}</strong> draft grade
              {stats.draftGraded > 1 ? "s" : ""} for <strong>{activeAssignment.title}</strong>.
              Published grades become visible to students and linked parents and cannot be edited directly.
            </p>
            {stats.awaiting > 0 && (
              <label className="mt-4 flex items-start gap-2.5 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs font-semibold text-amber-900 dark:border-amber-900/60 dark:bg-amber-950/40 dark:text-amber-200">
                <input
                  type="checkbox"
                  checked={confirmPartial}
                  onChange={(e) => setConfirmPartial(e.target.checked)}
                  className="mt-0.5 rounded border-amber-400"
                />
                <span>
                  I understand {stats.awaiting} submission(s) are not yet graded and want to publish
                  only the {stats.draftGraded} graded submission(s) now.
                </span>
              </label>
            )}
            <div className="mt-6 flex justify-end gap-3">
              <button
                type="button"
                onClick={() => setShowPublishModal(false)}
                className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => void handlePublishGrades()}
                disabled={publishing || (stats.awaiting > 0 && !confirmPartial)}
                className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-bold text-white hover:bg-emerald-700 disabled:opacity-50"
              >
                <Send className="h-3.5 w-3.5" />
                {publishing ? "Publishing…" : "Confirm & Publish"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
