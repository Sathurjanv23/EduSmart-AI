import { apiRequest } from "./apiService";

export interface SchoolMembership {
  id: string;
  userId: string;
  schoolId: string;
  role: string;
  status: string;
}

export interface SwitchSchoolResponse {
  schoolId: string;
  role: string;
  status: string;
}

export const getMySchools = () =>
  apiRequest<SchoolMembership[]>("/tenants/my-schools");

export const switchActiveSchool = (schoolId: string) =>
  apiRequest<SwitchSchoolResponse>(`/tenants/switch/${encodeURIComponent(schoolId)}`, {
    method: "POST",
  });
