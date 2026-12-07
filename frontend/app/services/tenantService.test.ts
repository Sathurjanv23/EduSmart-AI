import { beforeEach, describe, expect, it, vi } from "vitest";

const { apiRequest } = vi.hoisted(() => ({ apiRequest: vi.fn() }));
vi.mock("./apiService", () => ({ apiRequest }));

import { getMySchools, switchActiveSchool } from "./tenantService";

describe("tenantService API client", () => {
  beforeEach(() => {
    apiRequest.mockReset();
  });

  it("getMySchools calls /tenants/my-schools", async () => {
    apiRequest.mockResolvedValueOnce([
      { id: "m-1", userId: "u-1", schoolId: "school-A", role: "TEACHER", status: "ACTIVE" },
    ]);

    const res = await getMySchools();
    expect(apiRequest).toHaveBeenCalledWith("/tenants/my-schools");
    expect(res).toHaveLength(1);
    expect(res[0].schoolId).toBe("school-A");
  });

  it("switchActiveSchool sends POST with encoded schoolId", async () => {
    apiRequest.mockResolvedValueOnce({
      schoolId: "school-B",
      role: "SCHOOL_ADMIN",
      status: "SWITCHED",
    });

    const res = await switchActiveSchool("school-B");
    expect(apiRequest).toHaveBeenCalledWith("/tenants/switch/school-B", { method: "POST" });
    expect(res.status).toBe("SWITCHED");
  });
});
