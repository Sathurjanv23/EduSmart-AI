import { apiRequest } from "./apiService";

export interface TimetablePeriod {
  periodNumber: string;
  subjectId: string;
  teacherId: string;
  startTime: string;
  endTime: string;
  room: string;
}

export interface Timetable {
  id: string;
  classId: string;
  academicYear?: string;
  term?: string;
  day: string;
  periods: TimetablePeriod[];
  status: "DRAFT" | "ACTIVE" | "ARCHIVED";
  publishedAt?: string;
}

export const getTimetablesByClass = (classId: string) =>
  apiRequest<Timetable[]>(`/timetables/class/${encodeURIComponent(classId)}`);

export const getMyTeachingTimetable = () =>
  apiRequest<Timetable[]>("/timetables/teacher/me");

export const createTimetable = (payload: Omit<Timetable, "id" | "status">) =>
  apiRequest<Timetable>("/timetables", { method: "POST", body: payload });

export const publishTimetable = (id: string) =>
  apiRequest<Timetable>(`/timetables/${encodeURIComponent(id)}/publish`, { method: "POST" });

export const deleteTimetable = (id: string) =>
  apiRequest<string>(`/timetables/${encodeURIComponent(id)}`, { method: "DELETE" });
