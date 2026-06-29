import { useCallback, useEffect, useState } from "react";
import {
  getMyBusinesses,
  getEmployeesForBusiness,
  getEmployeeSchedule,
  setEmployeeSchedule,
} from "../api/businessApi";
import { useLanguage } from "../context/LanguageContext";

// Order matters: matches a Mon–Sun week. Keys mirror the backend java.time.DayOfWeek enum.
// `labelKey` is the i18n key for the day's full name.
const DAYS = [
  { key: "MONDAY", labelKey: "sched.monday" },
  { key: "TUESDAY", labelKey: "sched.tuesday" },
  { key: "WEDNESDAY", labelKey: "sched.wednesday" },
  { key: "THURSDAY", labelKey: "sched.thursday" },
  { key: "FRIDAY", labelKey: "sched.friday" },
  { key: "SATURDAY", labelKey: "sched.saturday" },
  { key: "SUNDAY", labelKey: "sched.sunday" },
];

const DEFAULT_ROW = { open: false, start: "09:00", end: "17:00" };
const buildEmptySchedule = () =>
  Object.fromEntries(DAYS.map((d) => [d.key, { ...DEFAULT_ROW }]));

// "09:00:00" -> "09:00" (what <input type="time"> expects)
const fmtTime = (time) => (time ? time.slice(0, 5) : "09:00");

export default function EmployeeScheduleForm({ ownerEmail }) {
  const { t } = useLanguage();
  const [businesses, setBusinesses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [selectedBusinessId, setSelectedBusinessId] = useState("");

  const [employees, setEmployees] = useState([]);
  const [selectedEmployeeId, setSelectedEmployeeId] = useState("");

  const [schedule, setSchedule] = useState(buildEmptySchedule());
  const [loadingSchedule, setLoadingSchedule] = useState(false);
  const [scheduleError, setScheduleError] = useState("");

  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState("");
  const [success, setSuccess] = useState("");

  // Load the owner's businesses once.
  useEffect(() => {
    const fetchBusinesses = async () => {
      setLoading(true);
      setError("");
      try {
        const data = await getMyBusinesses();
        setBusinesses(data);
        if (data.length > 0) {
          setSelectedBusinessId((current) => current || String(data[0].id));
        }
      } catch {
        setError("sched.loadBusinessesFailed");
      } finally {
        setLoading(false);
      }
    };

    if (ownerEmail) {
      fetchBusinesses();
    }
  }, [ownerEmail]);

  // Load the selected business's employees; default to the first one.
  const loadEmployees = useCallback(async () => {
    if (!selectedBusinessId) {
      setEmployees([]);
      setSelectedEmployeeId("");
      return;
    }
    try {
      const data = await getEmployeesForBusiness(selectedBusinessId);
      setEmployees(data);
      setSelectedEmployeeId(data.length > 0 ? String(data[0].id) : "");
    } catch {
      setEmployees([]);
      setSelectedEmployeeId("");
    }
  }, [selectedBusinessId]);

  useEffect(() => {
    loadEmployees();
  }, [loadEmployees]);

  // Load the selected employee's schedule into the grid.
  const loadSchedule = useCallback(async () => {
    if (!selectedEmployeeId) {
      setSchedule(buildEmptySchedule());
      return;
    }
    setLoadingSchedule(true);
    setScheduleError("");
    setSuccess("");
    setSaveError("");
    try {
      const data = await getEmployeeSchedule(selectedEmployeeId);
      const next = buildEmptySchedule();
      data.forEach((wh) => {
        next[wh.dayOfWeek] = { open: true, start: fmtTime(wh.startTime), end: fmtTime(wh.endTime) };
      });
      setSchedule(next);
    } catch {
      setScheduleError("sched.loadScheduleFailed");
    } finally {
      setLoadingSchedule(false);
    }
  }, [selectedEmployeeId]);

  useEffect(() => {
    loadSchedule();
  }, [loadSchedule]);

  const setRow = (dayKey, patch) => {
    setSchedule((prev) => ({ ...prev, [dayKey]: { ...prev[dayKey], ...patch } }));
    setSuccess("");
    setSaveError("");
  };

  const handleSave = async () => {
    setSaveError("");
    setSuccess("");

    // Client-side guard: open days must have start before end.
    for (const day of DAYS) {
      const row = schedule[day.key];
      if (row.open && !(row.start < row.end)) {
        setSaveError(t("sched.startBeforeEnd", { day: t(day.labelKey) }));
        return;
      }
    }

    const days = DAYS.filter((day) => schedule[day.key].open).map((day) => ({
      dayOfWeek: day.key,
      startTime: schedule[day.key].start,
      endTime: schedule[day.key].end,
    }));

    setSaving(true);
    try {
      await setEmployeeSchedule(selectedEmployeeId, days);
      setSuccess(t("sched.saved"));
    } catch (err) {
      const data = err.response?.data;
      if (err.response?.status === 400 && data?.validationErrors) {
        setSaveError(data.validationErrors.join(" "));
      } else if (data?.message) {
        setSaveError(data.message);
      } else {
        setSaveError(t("sched.saveFailed"));
      }
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="max-w-2xl mx-auto">
      <div className="mb-6 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
        <h2 className="text-2xl font-bold text-slate-900">{t("sched.title")}</h2>
        <p className="text-sm text-slate-600 mt-1">
          {t("sched.subtitle")}
        </p>
      </div>

      {loading && <p className="text-slate-600">{t("sched.loadingBusinesses")}</p>}

      {!loading && error && (
        <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">{t(error)}</div>
      )}

      {!loading && !error && businesses.length === 0 && (
        <p className="text-slate-600">{t("sched.noBusinesses")}</p>
      )}

      {!loading && !error && businesses.length > 0 && (
        <div className="space-y-4">
          {/* Selectors */}
          <div className="rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5 space-y-4">
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-2">{t("sched.business")}</label>
              <select
                value={selectedBusinessId}
                onChange={(e) => setSelectedBusinessId(e.target.value)}
                className="w-full border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
              >
                {businesses.map((business) => (
                  <option key={business.id} value={business.id}>
                    {business.businessName}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-2">{t("sched.employee")}</label>
              {employees.length === 0 ? (
                <p className="text-sm text-slate-500">
                  {t("sched.noEmployees")}
                </p>
              ) : (
                <select
                  value={selectedEmployeeId}
                  onChange={(e) => setSelectedEmployeeId(e.target.value)}
                  className="w-full border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
                >
                  {employees.map((employee) => (
                    <option key={employee.id} value={employee.id}>
                      {employee.name}
                    </option>
                  ))}
                </select>
              )}
            </div>
          </div>

          {/* Weekly grid */}
          {selectedEmployeeId && (
            <div className="rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
              {loadingSchedule && <p className="text-slate-600">{t("sched.loadingSchedule")}</p>}

              {!loadingSchedule && scheduleError && (
                <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t(scheduleError)}</div>
              )}

              {!loadingSchedule && !scheduleError && (
                <>
                  <div className="divide-y divide-blue-50">
                    {DAYS.map((day) => {
                      const row = schedule[day.key];
                      return (
                        <div key={day.key} className="flex items-center gap-3 py-2.5">
                          <label className="flex items-center gap-2 w-36 shrink-0">
                            <input
                              type="checkbox"
                              checked={row.open}
                              onChange={(e) => setRow(day.key, { open: e.target.checked })}
                              className="accent-blue-600"
                            />
                            <span className="text-sm font-medium text-slate-700">{t(day.labelKey)}</span>
                          </label>

                          {row.open ? (
                            <div className="flex items-center gap-2">
                              <input
                                type="time"
                                value={row.start}
                                onChange={(e) => setRow(day.key, { start: e.target.value })}
                                className="border border-gray-300 rounded-lg px-2 py-1 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
                              />
                              <span className="text-slate-400">–</span>
                              <input
                                type="time"
                                value={row.end}
                                onChange={(e) => setRow(day.key, { end: e.target.value })}
                                className="border border-gray-300 rounded-lg px-2 py-1 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
                              />
                            </div>
                          ) : (
                            <span className="text-sm text-slate-400">{t("sched.closed")}</span>
                          )}
                        </div>
                      );
                    })}
                  </div>

                  {success && (
                    <div className="mt-4 p-3 bg-emerald-50 text-emerald-800 border border-emerald-200 rounded-lg text-sm">{success}</div>
                  )}
                  {saveError && (
                    <div className="mt-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{saveError}</div>
                  )}
                  {/* `success` / `saveError` already hold translated strings */}

                  <button
                    type="button"
                    onClick={handleSave}
                    disabled={saving}
                    className="mt-5 py-2 px-4 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-lg shadow-slate-900/10"
                  >
                    {saving ? t("sched.saving") : t("sched.save")}
                  </button>
                </>
              )}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
