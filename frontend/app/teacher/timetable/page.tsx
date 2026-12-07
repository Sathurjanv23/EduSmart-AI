"use client";

import { useCallback, useEffect, useState } from "react";
import { Calendar, Clock, MapPin } from "lucide-react";
import { getMyTeachingTimetable, Timetable } from "@/app/services/timetableService";
import { EmptyState, ErrorState, LoadingState } from "@/components/AsyncState";

export default function TeacherTimetablePage() {
  const [timetables, setTimetables] = useState<Timetable[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      setTimetables(await getMyTeachingTimetable());
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Could not load your teaching timetable.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <header>
        <h1 className="flex items-center gap-3 text-3xl font-black">
          <Calendar className="h-8 w-8 text-blue-600" />
          My Teaching Timetable
        </h1>
        <p className="mt-1 text-slate-500">
          Published weekly teaching schedule across your assigned classes.
        </p>
      </header>

      {loading ? (
        <LoadingState label="Loading teaching schedule…" />
      ) : error ? (
        <ErrorState message={error} onRetry={() => void load()} />
      ) : timetables.length === 0 ? (
        <EmptyState
          title="No scheduled classes"
          message="Your teaching periods will appear here once published."
        />
      ) : (
        <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
          {timetables.map((tt) => (
            <article
              key={tt.id}
              className="rounded-3xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900"
            >
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-black uppercase tracking-wider text-blue-600">{tt.day}</h2>
                <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-bold dark:bg-slate-800">
                  {tt.classId}
                </span>
              </div>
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
                    {p.room && (
                      <p className="mt-1 inline-flex items-center gap-1 text-slate-500">
                        <MapPin className="h-3 w-3" />
                        Room {p.room}
                      </p>
                    )}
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
