"use client";

import { useCallback, useEffect, useState } from "react";
import { Calendar, Clock, MapPin } from "lucide-react";
import { getCurrentStudent } from "@/app/services/studentService";
import { getTimetablesByClass, Timetable } from "@/app/services/timetableService";
import { EmptyState, ErrorState, LoadingState } from "@/components/AsyncState";

const DAYS_ORDER = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];

export default function StudentTimetablePage() {
  const [classId, setClassId] = useState("");
  const [timetables, setTimetables] = useState<Timetable[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const student = await getCurrentStudent();
      setClassId(student.studentClass);
      const records = await getTimetablesByClass(student.studentClass);
      setTimetables(records);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Could not load class timetable.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const sorted = [...timetables].sort(
    (a, b) => DAYS_ORDER.indexOf(a.day.toUpperCase()) - DAYS_ORDER.indexOf(b.day.toUpperCase())
  );

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <header>
        <h1 className="flex items-center gap-3 text-3xl font-black">
          <Calendar className="h-8 w-8 text-blue-600" />
          Class Timetable {classId ? `· ${classId}` : ""}
        </h1>
        <p className="mt-1 text-slate-500">
          Published weekly schedule for your enrolled class.
        </p>
      </header>

      {loading ? (
        <LoadingState label="Loading timetable…" />
      ) : error ? (
        <ErrorState message={error} onRetry={() => void load()} />
      ) : sorted.length === 0 ? (
        <EmptyState
          title="No published timetable"
          message="Your class timetable will appear here once published by an administrator."
        />
      ) : (
        <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
          {sorted.map((tt) => (
            <article
              key={tt.id}
              className="rounded-3xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900"
            >
              <h2 className="text-sm font-black uppercase tracking-wider text-blue-600">{tt.day}</h2>
              <div className="mt-4 space-y-3">
                {(tt.periods || []).map((p, idx) => (
                  <div
                    key={`${tt.id}-${idx}`}
                    className="rounded-2xl border border-slate-100 bg-slate-50/70 p-3 text-xs dark:border-slate-800 dark:bg-slate-800/50"
                  >
                    <div className="flex items-center justify-between font-bold text-slate-900 dark:text-white">
                      <span>{p.subjectId}</span>
                      <span className="inline-flex items-center gap-1 text-slate-500">
                        <Clock className="h-3 w-3" />
                        {p.startTime} – {p.endTime}
                      </span>
                    </div>
                    <div className="mt-1 flex items-center justify-between text-slate-500">
                      <span>Teacher: {p.teacherId || "TBA"}</span>
                      {p.room && (
                        <span className="inline-flex items-center gap-1">
                          <MapPin className="h-3 w-3" />
                          {p.room}
                        </span>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            </article>
          ))}
        </div>
      )}
    </div>
  );
}
