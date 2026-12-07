"use client";

import { useEffect, useState } from "react";
import { Building2 } from "lucide-react";
import { getMySchools, SchoolMembership, switchActiveSchool } from "@/app/services/tenantService";

export default function SchoolSwitcher() {
  const [memberships, setMemberships] = useState<SchoolMembership[]>([]);
  const [activeSchoolId, setActiveSchoolId] = useState("");
  const [switching, setSwitching] = useState(false);

  useEffect(() => {
    let active = true;
    getMySchools()
      .then((list) => {
        if (!active) return;
        setMemberships(list);
        if (list.length > 0) {
          setActiveSchoolId(list[0].schoolId);
        }
      })
      .catch(() => {
        // Silently ignore if user has no multi-school memberships configured
      });
    return () => {
      active = false;
    };
  }, []);

  if (memberships.length <= 1) {
    return null;
  }

  const handleSwitch = async (schoolId: string) => {
    if (!schoolId || schoolId === activeSchoolId || switching) return;
    setSwitching(true);
    try {
      await switchActiveSchool(schoolId);
      setActiveSchoolId(schoolId);
      window.location.reload();
    } finally {
      setSwitching(false);
    }
  };

  return (
    <div className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-bold dark:border-slate-700 dark:bg-slate-800">
      <Building2 className="h-3.5 w-3.5 text-blue-600" />
      <select
        aria-label="Select active school"
        value={activeSchoolId}
        disabled={switching}
        onChange={(e) => void handleSwitch(e.target.value)}
        className="bg-transparent text-slate-800 focus:outline-none dark:text-slate-200"
      >
        {memberships.map((m) => (
          <option key={m.id} value={m.schoolId}>
            {m.schoolId} ({m.role})
          </option>
        ))}
      </select>
    </div>
  );
}
