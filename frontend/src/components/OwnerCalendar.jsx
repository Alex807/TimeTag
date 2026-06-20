import { useCallback, useEffect, useMemo, useState } from "react";
import {
  getMyBusinesses,
  getEmployeesForBusiness,
  getEmployeeSchedule,
  getEmployeeCalendar,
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

const DOW = ["SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];
const PX_PER_MIN = 1; // 60px per hour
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

// Monday (00:00 local) of the week containing the given date.
const mondayOf = (date) => {
  const d = new Date(date);
  d.setHours(0, 0, 0, 0);
  const day = d.getDay(); // 0=Sun..6=Sat
  d.setDate(d.getDate() + (day === 0 ? -6 : 1 - day));
  return d;
};

/**
 * Owner weekly calendar: pick a business, then a staff member (tabs), and see that employee's
 * confirmed bookings laid out on a Mon–Sun time grid. Read-only; closed days are hatched and a
 * block opens a details popover.
 */
export default function OwnerCalendar({ ownerEmail }) {
  const [businesses, setBusinesses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [selectedBusinessId, setSelectedBusinessId] = useState("");

  const [employees, setEmployees] = useState([]);
  const [selectedEmployeeId, setSelectedEmployeeId] = useState("");

  const [schedule, setSchedule] = useState([]);
  const [appointments, setAppointments] = useState([]);
  const [loadingWeek, setLoadingWeek] = useState(false);
  const [weekError, setWeekError] = useState("");

  const [weekStart, setWeekStart] = useState(() => mondayOf(new Date()));
  const [selectedAppt, setSelectedAppt] = useState(null);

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
        setError("Failed to load businesses.");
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

  // Schedule + appointments for the selected employee + week
  const loadWeek = useCallback(async () => {
    if (!selectedEmployeeId) {
      setSchedule([]);
      setAppointments([]);
      return;
    }
    setLoadingWeek(true);
    setWeekError("");
    try {
      const [sched, appts] = await Promise.all([
        getEmployeeSchedule(selectedEmployeeId),
        getEmployeeCalendar(selectedEmployeeId, toIsoDate(weekStart)),
      ]);
      setSchedule(sched);
      setAppointments(appts);
    } catch {
      setWeekError("Failed to load the calendar.");
    } finally {
      setLoadingWeek(false);
    }
  }, [selectedEmployeeId, weekStart]);

  useEffect(() => {
    loadWeek();
  }, [loadWeek]);

  const weekDays = useMemo(() => Array.from({ length: 7 }, (_, i) => addDays(weekStart, i)), [weekStart]);

  const workingByDay = useMemo(() => {
    const map = {};
    schedule.forEach((wh) => {
      map[wh.dayOfWeek] = { start: minutesFromTime(wh.startTime), end: minutesFromTime(wh.endTime) };
    });
    return map;
  }, [schedule]);

  // Visible time window: cover working hours + any appointments, rounded to whole hours.
  const { startMin, endMin } = useMemo(() => {
    const starts = [];
    const ends = [];
    schedule.forEach((wh) => {
      starts.push(minutesFromTime(wh.startTime));
      ends.push(minutesFromTime(wh.endTime));
    });
    appointments.forEach((a) => {
      starts.push(minutesFromIso(a.startTime));
      ends.push(minutesFromIso(a.endTime));
    });
    if (starts.length === 0) return { startMin: 9 * 60, endMin: 18 * 60 };
    const s = Math.floor(Math.min(...starts) / 60) * 60;
    const e = Math.ceil(Math.max(...ends) / 60) * 60;
    return { startMin: s, endMin: Math.max(e, s + 60) };
  }, [schedule, appointments]);

  const gridHeight = (endMin - startMin) * PX_PER_MIN;
  const hours = [];
  for (let h = startMin / 60; h <= endMin / 60; h++) hours.push(h);

  const weekEnd = addDays(weekStart, 6);

  if (!ownerEmail) return null;

  return (
    <div className="max-w-5xl mx-auto">
      <div className="mb-6 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
        <h2 className="text-2xl font-bold text-slate-900">Calendar</h2>
        <p className="text-sm text-slate-600 mt-1">View each employee's week of bookings.</p>
      </div>

      {loading && <p className="text-slate-600">Loading businesses...</p>}
      {!loading && error && (
        <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{error}</div>
      )}
      {!loading && !error && businesses.length === 0 && (
        <p className="text-slate-600">You need a business with employees to see a calendar.</p>
      )}

      {!loading && !error && businesses.length > 0 && (
        <div className="rounded-2xl bg-white/85 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
          {/* Business selector */}
          <div className="mb-4">
            <label className="block text-sm font-medium text-slate-700 mb-2">Business</label>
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
            <p className="text-sm text-slate-500">This business has no employees yet.</p>
          ) : (
            <>
              {/* Staff tabs */}
              <div className="flex gap-2 flex-wrap mb-4">
                {employees.map((emp) => {
                  const active = String(emp.id) === String(selectedEmployeeId);
                  return (
                    <button
                      key={emp.id}
                      type="button"
                      onClick={() => setSelectedEmployeeId(String(emp.id))}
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
              </div>

              {/* Week navigation */}
              <div className="flex items-center justify-center gap-3 mb-4">
                <button type="button" onClick={() => setWeekStart(addDays(weekStart, -7))} className="w-8 h-8 rounded-full border border-slate-200 text-slate-600 hover:bg-slate-50" aria-label="Previous week">‹</button>
                <span className="text-sm font-semibold text-slate-800">
                  {weekStart.getDate()} {monthShort(weekStart)} – {weekEnd.getDate()} {monthShort(weekEnd)}
                </span>
                <button type="button" onClick={() => setWeekStart(addDays(weekStart, 7))} className="w-8 h-8 rounded-full border border-slate-200 text-slate-600 hover:bg-slate-50" aria-label="Next week">›</button>
              </div>

              {weekError && (
                <div className="mb-3 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{weekError}</div>
              )}
              {loadingWeek && <p className="text-slate-600 mb-3">Loading week...</p>}

              {/* Grid */}
              <div className="overflow-x-auto">
                <div className="min-w-[56rem]">
                  {/* Day headers */}
                  <div className="grid" style={{ gridTemplateColumns: "3.5rem repeat(7, 1fr)" }}>
                    <div />
                    {weekDays.map((day) => (
                      <div key={toIsoDate(day)} className="text-center py-2 border-b border-blue-100">
                        <div className="text-xs text-slate-500">{weekdayShort(day)}</div>
                        <div className="font-semibold text-slate-800">{day.getDate()} {monthShort(day)}</div>
                      </div>
                    ))}
                  </div>

                  {/* Time grid */}
                  <div className="grid" style={{ gridTemplateColumns: "3.5rem repeat(7, 1fr)" }}>
                    {/* Hour gutter */}
                    <div className="relative" style={{ height: gridHeight }}>
                      {hours.map((h) => (
                        <div key={h} className="absolute right-1 text-[10px] text-slate-400" style={{ top: (h * 60 - startMin) * PX_PER_MIN - 6 }}>
                          {String(h).padStart(2, "0")}:00
                        </div>
                      ))}
                    </div>

                    {/* Day columns */}
                    {weekDays.map((day) => {
                      const open = workingByDay[DOW[day.getDay()]];
                      const dayAppts = appointments.filter((a) => bucharestDate(a.startTime) === toIsoDate(day));
                      return (
                        <div
                          key={toIsoDate(day)}
                          className="relative border-l border-blue-50"
                          style={{ height: gridHeight, ...(open ? {} : HATCH) }}
                        >
                          {open &&
                            hours.map((h) => (
                              <div key={h} className="absolute left-0 right-0 border-t border-blue-50" style={{ top: (h * 60 - startMin) * PX_PER_MIN }} />
                            ))}

                          {!open && (
                            <div className="absolute inset-0 flex items-center justify-center text-xs text-slate-400">Closed</div>
                          )}

                          {dayAppts.map((a) => {
                            const top = (minutesFromIso(a.startTime) - startMin) * PX_PER_MIN;
                            const height = Math.max((minutesFromIso(a.endTime) - minutesFromIso(a.startTime)) * PX_PER_MIN, 26);
                            return (
                              <button
                                key={a.id}
                                type="button"
                                onClick={() => setSelectedAppt(a)}
                                className="absolute left-1 right-1 rounded-lg bg-blue-500/90 hover:bg-blue-600 text-white text-left p-1.5 overflow-hidden transition-colors"
                                style={{ top, height }}
                              >
                                <div className="text-[10px] opacity-90">{formatSlotTime(a.startTime)}</div>
                                <div className="text-xs font-semibold truncate">{a.clientName || "Client"}</div>
                                <div className="text-[10px] truncate opacity-90">{a.serviceName}</div>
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
            <h3 className="text-lg font-bold text-slate-900">{selectedAppt.serviceName}</h3>
            <div className="mt-3 space-y-1.5 text-sm text-slate-700">
              <p><span className="text-slate-500">Client: </span>{selectedAppt.clientName || "—"}</p>
              <p><span className="text-slate-500">Email: </span>{selectedAppt.clientEmail}</p>
              <p><span className="text-slate-500">When: </span>{formatDateLong(new Date(selectedAppt.startTime))}</p>
              <p><span className="text-slate-500">Time: </span>{formatTimeRange(selectedAppt.startTime, Math.round((new Date(selectedAppt.endTime) - new Date(selectedAppt.startTime)) / 60000))}</p>
              {selectedAppt.notes && <p><span className="text-slate-500">Notes: </span>{selectedAppt.notes}</p>}
            </div>
            <button
              type="button"
              onClick={() => setSelectedAppt(null)}
              className="mt-5 w-full py-2 px-4 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-lg transition-colors"
            >
              Close
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
