import { useCallback, useEffect, useMemo, useState } from "react";
import {
  getMyBusinesses,
  getEmployeesForBusiness,
  getEmployeeSchedule,
  getEmployeeCalendar,
  getEmployeeCalendarBreaks,
} from "../api/businessApi";
import {
  addDays,
  formatDateLong,
  formatSlotTime,
  formatTimeRange,
  monthShort,
  toIsoDate,
  weekdayShort,
} from "../utils/format";
import { useLanguage } from "../context/LanguageContext";
import RescheduleModal from "./RescheduleModal";

const DOW = ["SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];

// Granularity (minutes) -> height of one slot row in px. Finer granularity => taller grid (a zoom).
const SLOT_PX = { 15: 24, 30: 30, 60: 40 };
const GRANULARITIES = [15, 30, 60];

// Distinct colours for the all-staff overlay, assigned by employee order. Single-employee view stays blue.
const PALETTE = ["#3b82f6", "#8b5cf6", "#ec4899", "#f59e0b", "#10b981", "#06b6d4", "#ef4444", "#6366f1"];
const SINGLE_COLOR = "#3b82f6";

const HATCH = {
  backgroundImage:
    "repeating-linear-gradient(45deg, #f1f5f9, #f1f5f9 8px, #e2e8f0 8px, #e2e8f0 16px)",
};

const minutesFromTime = (time) => {
  const [h, m] = time.split(":").map(Number);
  return h * 60 + m;
};
const minutesFromIso = (iso) => minutesFromTime(formatSlotTime(iso));
const bucharestDate = (iso) => new Date(iso).toLocaleDateString("en-CA", { timeZone: "Europe/Bucharest" });
const fmtHM = (min) => `${String(Math.floor(min / 60)).padStart(2, "0")}:${String(min % 60).padStart(2, "0")}`;

// Monday (00:00 local) of the week containing the given date.
const mondayOf = (date) => {
  const d = new Date(date);
  d.setHours(0, 0, 0, 0);
  const day = d.getDay(); // 0=Sun..6=Sat
  d.setDate(d.getDate() + (day === 0 ? -6 : 1 - day));
  return d;
};

const startOfDay = (date) => {
  const d = new Date(date);
  d.setHours(0, 0, 0, 0);
  return d;
};

/**
 * Google-Calendar-style overlap layout: each appointment gets a column index plus the number of
 * columns in its overlap cluster, so overlapping bookings render side by side (2 -> halves, 3 ->
 * thirds, ...). A single employee can't double-book, so this only splits in the all-staff overlay.
 */
const layoutDay = (appts) => {
  const items = appts
    .map((a) => ({ a, start: minutesFromIso(a.startTime), end: minutesFromIso(a.endTime) }))
    .sort((x, y) => x.start - y.start || x.end - y.end);

  const out = [];
  let cluster = [];
  let colEnds = []; // end-minute of the last appt placed in each column of the current cluster
  let clusterEnd = -1;

  const flush = () => {
    const colCount = colEnds.length || 1;
    cluster.forEach((it) => out.push({ ...it, colCount }));
    cluster = [];
    colEnds = [];
    clusterEnd = -1;
  };

  for (const it of items) {
    if (cluster.length && it.start >= clusterEnd) flush(); // no overlap with the cluster -> close it
    let col = colEnds.findIndex((end) => it.start >= end);
    if (col === -1) {
      col = colEnds.length;
      colEnds.push(it.end);
    } else {
      colEnds[col] = it.end;
    }
    it.col = col;
    cluster.push(it);
    clusterEnd = Math.max(clusterEnd, it.end);
  }
  flush();
  return out; // [{ a, start, end, col, colCount }]
};

/**
 * Owner calendar: pick a business, then a staff member (or "All staff"), and see confirmed bookings
 * laid out on a time grid. Day or week view, configurable granularity, color-coded all-staff overlay
 * with side-by-side overlap. Read-only; closed days are hatched and a block opens a details popover.
 */
export default function OwnerCalendar({ ownerEmail }) {
  const { t, language } = useLanguage();
  const [businesses, setBusinesses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [selectedBusinessId, setSelectedBusinessId] = useState("");

  const [employees, setEmployees] = useState([]);
  const [selectedEmployeeId, setSelectedEmployeeId] = useState("");

  const [schedulesByEmp, setSchedulesByEmp] = useState({});
  const [appointments, setAppointments] = useState([]);
  const [breaks, setBreaks] = useState([]);
  const [loadingWeek, setLoadingWeek] = useState(false);
  const [weekError, setWeekError] = useState("");

  const [anchorDate, setAnchorDate] = useState(() => startOfDay(new Date()));
  const [viewMode, setViewMode] = useState("week"); // "week" | "day"
  const [granularity, setGranularity] = useState(30);
  const [allStaff, setAllStaff] = useState(false);
  const [selectedAppt, setSelectedAppt] = useState(null);
  const [reschedulingAppt, setReschedulingAppt] = useState(null);

  const weekStartDate = useMemo(() => mondayOf(anchorDate), [anchorDate]);
  const weekStartIso = toIsoDate(weekStartDate);

  // Businesses
  useEffect(() => {
    const fetchBusinesses = async () => {
      setLoading(true);
      setError("");
      try {
        const data = await getMyBusinesses();
        setBusinesses(data);
        if (data.length > 0) setSelectedBusinessId((cur) => cur || String(data[0].id));
      } catch {
        setError("ownerCal.loadBusinessesFailed");
      } finally {
        setLoading(false);
      }
    };
    if (ownerEmail) fetchBusinesses();
  }, [ownerEmail]);

  // Employees of the selected business -> default to the first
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

  // Schedule + appointments for the active employee(s) + week. In all-staff mode we fetch every
  // employee's week in parallel and merge; each appointment already carries its employeeId.
  const loadWeek = useCallback(async () => {
    const targets = allStaff
      ? employees
      : employees.filter((e) => String(e.id) === String(selectedEmployeeId));
    if (targets.length === 0) {
      setSchedulesByEmp({});
      setAppointments([]);
      setBreaks([]);
      return;
    }
    setLoadingWeek(true);
    setWeekError("");
    try {
      const results = await Promise.all(
        targets.map(async (emp) => {
          const [sched, appts, brks] = await Promise.all([
            getEmployeeSchedule(emp.id),
            getEmployeeCalendar(emp.id, weekStartIso),
            // Breaks are a read-only overlay; if the call fails, still show the appointments.
            getEmployeeCalendarBreaks(emp.id, weekStartIso).catch(() => []),
          ]);
          return { empId: String(emp.id), sched, appts, brks };
        })
      );
      const schedMap = {};
      const allAppts = [];
      const allBreaks = [];
      results.forEach((r) => {
        schedMap[r.empId] = r.sched;
        allAppts.push(...r.appts);
        allBreaks.push(...r.brks);
      });
      setSchedulesByEmp(schedMap);
      setAppointments(allAppts);
      setBreaks(allBreaks);
    } catch {
      setWeekError("ownerCal.loadCalendarFailed");
    } finally {
      setLoadingWeek(false);
    }
  }, [allStaff, employees, selectedEmployeeId, weekStartIso]);

  useEffect(() => {
    loadWeek();
  }, [loadWeek]);

  const weekDays = useMemo(() => Array.from({ length: 7 }, (_, i) => addDays(weekStartDate, i)), [weekStartDate]);
  const displayedDays = viewMode === "week" ? weekDays : [anchorDate];

  const allWorkingHours = useMemo(() => Object.values(schedulesByEmp).flat(), [schedulesByEmp]);

  // A day is "open" if any of the displayed employees works it.
  const openByDay = useMemo(() => {
    const map = {};
    allWorkingHours.forEach((wh) => { map[wh.dayOfWeek] = true; });
    return map;
  }, [allWorkingHours]);

  // Visible time window: cover working hours + any appointments, rounded to whole hours.
  const { startMin, endMin } = useMemo(() => {
    const starts = [];
    const ends = [];
    allWorkingHours.forEach((wh) => {
      starts.push(minutesFromTime(wh.startTime));
      ends.push(minutesFromTime(wh.endTime));
    });
    appointments.forEach((a) => {
      starts.push(minutesFromIso(a.startTime));
      ends.push(minutesFromIso(a.endTime));
    });
    breaks.forEach((b) => {
      starts.push(minutesFromIso(b.startTime));
      ends.push(minutesFromIso(b.endTime));
    });
    if (starts.length === 0) return { startMin: 9 * 60, endMin: 18 * 60 };
    const s = Math.floor(Math.min(...starts) / 60) * 60;
    const e = Math.ceil(Math.max(...ends) / 60) * 60;
    return { startMin: s, endMin: Math.max(e, s + 60) };
  }, [allWorkingHours, appointments, breaks]);

  const pxPerMin = SLOT_PX[granularity] / granularity;
  const gridHeight = (endMin - startMin) * pxPerMin;

  // Horizontal gridlines at each granularity step.
  const lines = useMemo(() => {
    const arr = [];
    for (let m = startMin; m <= endMin; m += granularity) arr.push(m);
    return arr;
  }, [startMin, endMin, granularity]);

  const employeeColor = useCallback(
    (empId) => {
      const idx = employees.findIndex((e) => String(e.id) === String(empId));
      return PALETTE[(idx < 0 ? 0 : idx) % PALETTE.length];
    },
    [employees]
  );
  const employeeName = useCallback(
    (empId) => employees.find((e) => String(e.id) === String(empId))?.name || "",
    [employees]
  );

  // "Now" in Bucharest for the current-time indicator.
  const todayIso = bucharestDate(new Date().toISOString());
  const nowMin = minutesFromTime(
    new Date().toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit", hour12: false, timeZone: "Europe/Bucharest" })
  );

  const weekEnd = addDays(weekStartDate, 6);
  const navLabel =
    viewMode === "week"
      ? `${weekStartDate.getDate()} ${monthShort(weekStartDate, language)} – ${weekEnd.getDate()} ${monthShort(weekEnd, language)}`
      : formatDateLong(anchorDate, language);

  const shift = (dir) => setAnchorDate((d) => addDays(d, viewMode === "week" ? dir * 7 : dir));
  const goToday = () => setAnchorDate(startOfDay(new Date()));
  const focusDay = (day) => {
    setAnchorDate(startOfDay(day));
    setViewMode("day");
  };

  const gridTemplateColumns = `3.5rem repeat(${displayedDays.length}, minmax(0, 1fr))`;

  if (!ownerEmail) return null;

  const segBtn = (active) =>
    `px-3 py-1.5 text-sm transition-colors ${active ? "bg-slate-900 text-white" : "text-slate-600 hover:bg-slate-50"}`;

  return (
    // Wide layout: fills the available width on a laptop and caps on a monitor so day columns have
    // room to breathe (the grid keeps a min width + horizontal scroll as a fallback on small screens).
    <div className="w-full max-w-[1600px] mx-auto">
      <div className="mb-6 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
        <h2 className="text-2xl font-bold text-slate-900">{t("ownerCal.title")}</h2>
        <p className="text-sm text-slate-600 mt-1">{t("ownerCal.subtitle")}</p>
      </div>

      {loading && <p className="text-slate-600">{t("ownerCal.loadingBusinesses")}</p>}
      {!loading && error && (
        <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t(error)}</div>
      )}
      {!loading && !error && businesses.length === 0 && (
        <p className="text-slate-600">{t("ownerCal.noBusinesses")}</p>
      )}

      {!loading && !error && businesses.length > 0 && (
        <div className="rounded-2xl bg-white/85 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
          {/* Business selector */}
          <div className="mb-4">
            <label className="block text-sm font-medium text-slate-700 mb-2">{t("ownerCal.business")}</label>
            <select
              value={selectedBusinessId}
              onChange={(e) => setSelectedBusinessId(e.target.value)}
              className="w-full sm:w-auto border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
            >
              {businesses.map((b) => (
                <option key={b.id} value={b.id}>{b.businessName}</option>
              ))}
            </select>
          </div>

          {employees.length === 0 ? (
            <p className="text-sm text-slate-500">{t("ownerCal.noEmployees")}</p>
          ) : (
            <>
              {/* Staff tabs + all-staff toggle */}
              <div className="flex gap-2 flex-wrap mb-3">
                {employees.map((emp) => {
                  const active = !allStaff && String(emp.id) === String(selectedEmployeeId);
                  return (
                    <button
                      key={emp.id}
                      type="button"
                      onClick={() => {
                        setSelectedEmployeeId(String(emp.id));
                        setAllStaff(false);
                      }}
                      className={`flex items-center gap-2 px-3 py-1.5 rounded-full border text-sm transition-colors ${
                        active
                          ? "bg-slate-900 text-white border-slate-900"
                          : "bg-white text-slate-700 border-slate-200 hover:border-slate-300"
                      }`}
                    >
                      {emp.imageUrl && (
                        <img src={emp.imageUrl} alt={emp.name} className="w-5 h-5 rounded-full object-cover" referrerPolicy="no-referrer" />
                      )}
                      {emp.name}
                    </button>
                  );
                })}
                <button
                  type="button"
                  onClick={() => setAllStaff((v) => !v)}
                  className={`flex items-center gap-1.5 px-3 py-1.5 rounded-full border text-sm transition-colors ${
                    allStaff
                      ? "bg-slate-900 text-white border-slate-900"
                      : "bg-white text-slate-700 border-slate-200 hover:border-slate-300"
                  }`}
                >
                  <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M17 20h5v-2a4 4 0 00-3-3.87M9 20H4v-2a4 4 0 013-3.87m6-1.13a4 4 0 10-4-4 4 4 0 004 4zm6 0a3 3 0 10-2.5-4.5" />
                  </svg>
                  {t("ownerCal.allStaff")}
                </button>
              </div>

              {/* All-staff legend */}
              {allStaff && (
                <div className="flex flex-wrap gap-x-4 gap-y-1 mb-3">
                  {employees.map((emp) => (
                    <span key={emp.id} className="inline-flex items-center gap-1.5 text-xs text-slate-600">
                      <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: employeeColor(emp.id) }} />
                      {emp.name}
                    </span>
                  ))}
                </div>
              )}

              {/* View toggle + date navigation + granularity */}
              <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
                <div className="inline-flex rounded-lg border border-slate-200 overflow-hidden">
                  <button type="button" onClick={() => setViewMode("day")} className={segBtn(viewMode === "day")}>{t("ownerCal.day")}</button>
                  <button type="button" onClick={() => setViewMode("week")} className={segBtn(viewMode === "week")}>{t("ownerCal.week")}</button>
                </div>

                <div className="flex items-center gap-2">
                  <button type="button" onClick={() => shift(-1)} className="w-8 h-8 rounded-full border border-slate-200 text-slate-600 hover:bg-slate-50" aria-label={viewMode === "week" ? t("ownerCal.prevWeek") : t("ownerCal.prevDay")}>‹</button>
                  <span className="text-sm font-semibold text-slate-800 min-w-[10rem] text-center">{navLabel}</span>
                  <button type="button" onClick={() => shift(1)} className="w-8 h-8 rounded-full border border-slate-200 text-slate-600 hover:bg-slate-50" aria-label={viewMode === "week" ? t("ownerCal.nextWeek") : t("ownerCal.nextDay")}>›</button>
                  <button type="button" onClick={goToday} className="ml-1 px-3 py-1.5 rounded-full border border-slate-200 text-sm text-slate-600 hover:bg-slate-50">{t("ownerCal.today")}</button>
                </div>

                <div className="inline-flex items-center gap-2">
                  <span className="text-xs text-slate-500">{t("ownerCal.granularity")}</span>
                  <div className="inline-flex rounded-lg border border-slate-200 overflow-hidden">
                    {GRANULARITIES.map((g) => (
                      <button key={g} type="button" onClick={() => setGranularity(g)} className={segBtn(granularity === g)}>{g}</button>
                    ))}
                  </div>
                  <span className="text-xs text-slate-400">min</span>
                </div>
              </div>

              {weekError && (
                <div className="mb-3 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t(weekError)}</div>
              )}
              {loadingWeek && <p className="text-slate-600 mb-3">{t("ownerCal.loadingWeek")}</p>}

              {/* Grid. Week fills the wide layout; Day is capped to a narrow, centered panel so the
                  single column isn't stretched across the whole width. */}
              <div className="overflow-x-auto">
                <div className={viewMode === "week" ? "min-w-[56rem]" : "max-w-[530px] mx-auto"}>
                  {/* Day headers */}
                  <div className="grid" style={{ gridTemplateColumns }}>
                    <div />
                    {displayedDays.map((day) => {
                      const dayIso = toIsoDate(day);
                      const isToday = dayIso === todayIso;
                      const inner = (
                        <>
                          <div className="text-xs text-slate-500">{weekdayShort(day, language)}</div>
                          <div className={`font-semibold ${isToday ? "text-blue-600" : "text-slate-800"}`}>{day.getDate()} {monthShort(day, language)}</div>
                        </>
                      );
                      return viewMode === "week" ? (
                        <button key={dayIso} type="button" onClick={() => focusDay(day)} className={`text-center py-2 border-b transition-colors hover:bg-blue-50/60 ${isToday ? "border-blue-300" : "border-blue-100"}`}>
                          {inner}
                        </button>
                      ) : (
                        <div key={dayIso} className={`text-center py-2 border-b ${isToday ? "border-blue-300" : "border-blue-100"}`}>{inner}</div>
                      );
                    })}
                  </div>

                  {/* Time grid */}
                  <div className="grid" style={{ gridTemplateColumns }}>
                    {/* Hour/slot gutter */}
                    <div className="relative" style={{ height: gridHeight }}>
                      {lines.map((m) => (
                        <div key={m} className={`absolute right-1 text-[10px] ${m % 60 === 0 ? "text-slate-500" : "text-slate-300"}`} style={{ top: (m - startMin) * pxPerMin - 6 }}>
                          {fmtHM(m)}
                        </div>
                      ))}
                    </div>

                    {/* Day columns */}
                    {displayedDays.map((day) => {
                      const dayIso = toIsoDate(day);
                      const isOpen = openByDay[DOW[day.getDay()]];
                      const isToday = dayIso === todayIso;
                      const dayItems = [
                        ...appointments
                          .filter((a) => bucharestDate(a.startTime) === dayIso)
                          .map((a) => ({ ...a, kind: "appointment" })),
                        ...breaks
                          .filter((b) => bucharestDate(b.startTime) === dayIso)
                          .map((b) => ({ ...b, kind: "break" })),
                      ];
                      const laid = layoutDay(dayItems);
                      return (
                        <div
                          key={dayIso}
                          className="relative border-l border-blue-50"
                          style={{ height: gridHeight, ...(isOpen ? {} : HATCH), ...(isToday && isOpen ? { backgroundColor: "rgba(59,130,246,0.04)" } : {}) }}
                        >
                          {isOpen &&
                            lines.map((m) => (
                              <div key={m} className={`absolute left-0 right-0 ${m % 60 === 0 ? "border-t border-blue-100" : "border-t border-blue-50"}`} style={{ top: (m - startMin) * pxPerMin }} />
                            ))}

                          {!isOpen && (
                            <div className="absolute inset-0 flex items-center justify-center text-xs text-slate-400">{t("ownerCal.closed")}</div>
                          )}

                          {/* Current-time line */}
                          {isToday && nowMin >= startMin && nowMin <= endMin && (
                            <div className="absolute left-0 right-0 z-20 pointer-events-none" style={{ top: (nowMin - startMin) * pxPerMin }}>
                              <div className="h-px bg-rose-500" />
                              <div className="absolute -left-1 -top-[3px] w-1.5 h-1.5 rounded-full bg-rose-500" />
                            </div>
                          )}

                          {laid.map(({ a, start, end, col, colCount }) => {
                            const top = (start - startMin) * pxPerMin;
                            const height = Math.max((end - start) * pxPerMin, 22);
                            const widthPct = 100 / colCount;
                            const left = `calc(${widthPct * col}% + 2px)`;
                            const width = `calc(${widthPct}% - 4px)`;
                            const timeRange = `${formatSlotTime(a.startTime)}–${formatSlotTime(a.endTime)}`;

                            // Breaks are read-only here: a muted block the owner can see but not edit
                            // (employees manage their own breaks). In all-staff view the left accent
                            // carries the employee's colour so you can still tell whose break it is.
                            if (a.kind === "break") {
                              const accent = allStaff ? employeeColor(a.employeeId) : "#94a3b8";
                              return (
                                <div
                                  key={a.id}
                                  className="absolute rounded-md text-left px-1.5 py-1 overflow-hidden z-10 cursor-default"
                                  style={{ top, height, left, width, backgroundColor: "#94a3b81f", borderLeft: `3px solid ${accent}` }}
                                  title={a.reason || t("ownerCal.break")}
                                >
                                  <div className="text-xs font-semibold truncate leading-tight text-slate-600">{t("ownerCal.break")}</div>
                                  <div className="text-[11px] leading-tight text-slate-400">{timeRange}</div>
                                  {height > 42 && a.reason && (
                                    <div className="text-[11px] truncate leading-tight text-slate-500 mt-0.5">{a.reason}</div>
                                  )}
                                </div>
                              );
                            }

                            const color = allStaff ? employeeColor(a.employeeId) : SINGLE_COLOR;
                            const subtitle = a.notes || a.serviceName;
                            return (
                              <button
                                key={a.id}
                                type="button"
                                onClick={() => setSelectedAppt(a)}
                                className="absolute rounded-md text-left px-1.5 py-1 overflow-hidden transition hover:brightness-95 z-10"
                                style={{ top, height, left, width, backgroundColor: `${color}1f`, borderLeft: `3px solid ${color}` }}
                              >
                                <div className="text-xs font-semibold truncate leading-tight" style={{ color }}>{a.clientName || t("ownerCal.client")}</div>
                                <div className="text-[11px] leading-tight text-slate-500">{timeRange}</div>
                                {height > 42 && subtitle && (
                                  <div className="text-[11px] truncate leading-tight mt-0.5" style={{ color }}>{subtitle}</div>
                                )}
                              </button>
                            );
                          })}
                        </div>
                      );
                    })}
                  </div>
                </div>
              </div>
            </>
          )}
        </div>
      )}

      {/* Appointment details popover */}
      {selectedAppt && (
        <div className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50" onClick={() => setSelectedAppt(null)}>
          <div className="bg-white rounded-2xl shadow-2xl border border-blue-100 p-6 w-80 max-w-[90vw]" onClick={(e) => e.stopPropagation()}>
            <div className="flex items-center gap-2">
              <span className="w-3 h-3 rounded-full shrink-0" style={{ backgroundColor: employeeColor(selectedAppt.employeeId) }} />
              <h3 className="text-lg font-bold text-slate-900">{selectedAppt.serviceName}</h3>
            </div>
            <div className="mt-3 space-y-1.5 text-sm text-slate-700">
              <p><span className="text-slate-500">{t("ownerCal.staffLabel")} </span>{employeeName(selectedAppt.employeeId) || "—"}</p>
              <p><span className="text-slate-500">{t("ownerCal.clientLabel")} </span>{selectedAppt.clientName || "—"}</p>
              <p><span className="text-slate-500">{t("ownerCal.emailLabel")} </span>{selectedAppt.clientEmail}</p>
              <p><span className="text-slate-500">{t("ownerCal.whenLabel")} </span>{formatDateLong(new Date(selectedAppt.startTime), language)}</p>
              <p><span className="text-slate-500">{t("ownerCal.timeLabel")} </span>{formatTimeRange(selectedAppt.startTime, Math.round((new Date(selectedAppt.endTime) - new Date(selectedAppt.startTime)) / 60000), language)}</p>
              {selectedAppt.notes && <p><span className="text-slate-500">{t("ownerCal.notesLabel")} </span>{selectedAppt.notes}</p>}
            </div>
            <div className="mt-5 flex gap-2">
              <button
                type="button"
                onClick={() => {
                  setReschedulingAppt(selectedAppt);
                  setSelectedAppt(null);
                }}
                className="flex-1 py-2 px-4 bg-blue-600 hover:bg-blue-700 text-white font-medium rounded-lg transition-colors"
              >
                {t("appt.reschedule")}
              </button>
              <button
                type="button"
                onClick={() => setSelectedAppt(null)}
                className="flex-1 py-2 px-4 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-lg transition-colors"
              >
                {t("ownerCal.close")}
              </button>
            </div>
          </div>
        </div>
      )}

      {reschedulingAppt && (
        <RescheduleModal
          appointment={reschedulingAppt}
          asOwner
          onClose={() => setReschedulingAppt(null)}
          onRescheduled={() => {
            setReschedulingAppt(null);
            loadWeek();
          }}
        />
      )}
    </div>
  );
}
