import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";
import LanguageSwitcher from "../components/LanguageSwitcher";
import {
  getMyEmployeeMemberships,
  getMyEmployeeWorkingHours,
  getMyEmployeeAppointments,
  getMyEmployeeBreaks,
  createMyEmployeeBreak,
  deleteMyEmployeeBreak,
  sendMyEmployeeAppointmentReminder,
  getReminderSettings,
} from "../api/businessApi";
import { formatDateLong, weekdayShort } from "../utils/format";

// Weekday enum order matching the backend DayOfWeek, Monday-first.
const DOW = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];

const mondayOf = (date) => {
  const d = new Date(date);
  d.setHours(0, 0, 0, 0);
  const day = (d.getDay() + 6) % 7; // 0 = Monday ... 6 = Sunday
  d.setDate(d.getDate() - day);
  return d;
};
const addDays = (date, n) => {
  const d = new Date(date);
  d.setDate(d.getDate() + n);
  return d;
};
const toYMD = (d) => {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
};
const dowName = (date) => DOW[(date.getDay() + 6) % 7];
// Index (0=Mon..6=Sun) of today within the given week, or 0 (Monday) if today is outside it.
const dayIndexInWeek = (weekStart) => {
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const diff = Math.round((today - weekStart) / 86400000);
  return diff >= 0 && diff <= 6 ? diff : 0;
};
const hhmm = (iso, language) =>
  new Date(iso).toLocaleTimeString(language === "ro" ? "ro-RO" : "en-GB", { hour: "2-digit", minute: "2-digit" });
const sameLocalDay = (iso, date) => {
  const d = new Date(iso);
  return d.getFullYear() === date.getFullYear() && d.getMonth() === date.getMonth() && d.getDate() === date.getDate();
};

// Fallback resend cooldown until the real value is fetched from the backend (see getReminderSettings).
const DEFAULT_REMINDER_COOLDOWN_MS = 60 * 60 * 1000;

export default function EmployeeDashboardPage() {
  const navigate = useNavigate();
  const { token, logout } = useAuth();
  const { t, language } = useLanguage();

  const [memberships, setMemberships] = useState([]);
  const [selectedEmployeeId, setSelectedEmployeeId] = useState("");
  const [weekStart, setWeekStart] = useState(() => mondayOf(new Date()));
  const [view, setView] = useState("week"); // "week" | "day"
  const [dayIndex, setDayIndex] = useState(() => dayIndexInWeek(mondayOf(new Date()))); // 0..6 within the week

  const [appointments, setAppointments] = useState([]);
  const [breaks, setBreaks] = useState([]);
  const [workingHours, setWorkingHours] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reminderBusyId, setReminderBusyId] = useState(""); // appointment id currently being reminded
  const [now, setNow] = useState(() => Date.now()); // ticks so the resend cooldown expires in the UI
  const [cooldownMs, setCooldownMs] = useState(DEFAULT_REMINDER_COOLDOWN_MS); // fetched from the backend config

  // Add-break form.
  const [formDay, setFormDay] = useState(toYMD(weekStart));
  const [formStart, setFormStart] = useState("");
  const [formEnd, setFormEnd] = useState("");
  const [formReason, setFormReason] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState("");

  // Load the caller's memberships once; bounce non-employees back to the landing page.
  useEffect(() => {
    if (!token) {
      navigate("/");
      return;
    }
    let cancelled = false;
    getMyEmployeeMemberships()
      .then((data) => {
        if (cancelled) return;
        if (data.length === 0) {
          navigate("/");
          return;
        }
        setMemberships(data);
        setSelectedEmployeeId(data[0].employeeId);
      })
      .catch(() => {
        if (!cancelled) setError("empDash.loadError");
      });
    return () => {
      cancelled = true;
    };
  }, [token, navigate]);

  // Navigate weeks: also realign the break-form day and the day-view selection to the new week.
  const goToWeek = (newWeekStart) => {
    setWeekStart(newWeekStart);
    setFormDay(toYMD(newWeekStart));
    setDayIndex(dayIndexInWeek(newWeekStart));
  };

  const loadData = useCallback(async () => {
    if (!selectedEmployeeId) return;
    setLoading(true);
    setError("");
    try {
      const ws = toYMD(weekStart);
      const [appts, brks, wh] = await Promise.all([
        getMyEmployeeAppointments(selectedEmployeeId, ws),
        getMyEmployeeBreaks(selectedEmployeeId, ws),
        getMyEmployeeWorkingHours(selectedEmployeeId),
      ]);
      setAppointments(appts);
      setBreaks(brks);
      setWorkingHours(wh);
    } catch {
      setError("empDash.loadError");
    } finally {
      setLoading(false);
    }
  }, [selectedEmployeeId, weekStart]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  // Tick every 30s so the resend-cooldown label counts down and the button re-enables on its own.
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), 30000);
    return () => clearInterval(id);
  }, []);

  // Load the resend-cooldown config once so the countdown matches the backend guard exactly.
  useEffect(() => {
    getReminderSettings()
      .then((s) => setCooldownMs(s.cooldownMinutes * 60000))
      .catch(() => {}); // keep the fallback default if it fails
  }, []);

  const submitBreak = async (e) => {
    e.preventDefault();
    setFormError("");
    if (!formDay || !formStart || !formEnd) {
      setFormError("empDash.breakIncomplete");
      return;
    }
    const startIso = new Date(`${formDay}T${formStart}`).toISOString();
    const endIso = new Date(`${formDay}T${formEnd}`).toISOString();
    if (new Date(startIso) >= new Date(endIso)) {
      setFormError("empDash.breakStartBeforeEnd");
      return;
    }
    setSubmitting(true);
    try {
      await createMyEmployeeBreak(selectedEmployeeId, {
        startTime: startIso,
        endTime: endIso,
        reason: formReason.trim() || null,
      });
      setFormStart("");
      setFormEnd("");
      setFormReason("");
      await loadData();
    } catch (err) {
      const status = err.response?.status;
      if (status === 409) setFormError("empDash.breakConflict");
      else if (status === 400) setFormError("empDash.breakInvalid");
      else setFormError("empDash.breakFailed");
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteBreak = async (breakId) => {
    setError("");
    try {
      await deleteMyEmployeeBreak(selectedEmployeeId, breakId);
      await loadData();
    } catch {
      setError("empDash.deleteBreakFailed");
    }
  };

  const handleSendReminder = async (appt) => {
    setError("");
    setReminderBusyId(appt.id);
    try {
      const res = await sendMyEmployeeAppointmentReminder(selectedEmployeeId, appt.id);
      // Optimistically mark this appointment as reminded (re-sends stay allowed).
      setAppointments((prev) =>
        prev.map((a) => (a.id === appt.id ? { ...a, reminderSentAt: res.sentAt } : a))
      );
    } catch (err) {
      const status = err.response?.status;
      if (status === 409) setError("empDash.reminderNotAllowed");
      else if (status === 429) setError("empDash.reminderCooldown");
      else if (status === 502) setError("empDash.reminderSendFailed");
      else setError("empDash.reminderFailed");
    } finally {
      setReminderBusyId("");
    }
  };

  if (!token) return null;

  const weekDays = Array.from({ length: 7 }, (_, i) => addDays(weekStart, i));
  const visibleDays = view === "week" ? weekDays : [weekDays[dayIndex]];
  const selected = memberships.find((m) => m.employeeId === selectedEmployeeId);

  const navBtn = "px-3 py-1.5 text-sm rounded-lg text-slate-700 hover:bg-slate-100 transition-colors";
  const ctrlBtn = "px-3 py-1.5 text-sm rounded-lg border border-slate-300 text-slate-700 hover:bg-slate-50 transition-colors";

  return (
    <div className="min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      {/* Top bar */}
      <div className="bg-white/80 backdrop-blur border-b border-blue-200/60">
        <div className="max-w-5xl mx-auto px-6 py-3 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <h1 className="text-lg font-bold text-slate-900 truncate">{t("empDash.title")}</h1>
            {memberships.length > 1 ? (
              <select
                value={selectedEmployeeId}
                onChange={(e) => setSelectedEmployeeId(e.target.value)}
                className="border border-blue-200 rounded-lg px-2 py-1 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
              >
                {memberships.map((m) => (
                  <option key={m.employeeId} value={m.employeeId}>{m.businessName}</option>
                ))}
              </select>
            ) : (
              selected && <span className="text-sm text-slate-500 truncate">{selected.businessName}</span>
            )}
          </div>
          <div className="flex items-center gap-1">
            <LanguageSwitcher />
            <button type="button" className={navBtn} onClick={() => navigate("/search")}>{t("empDash.book")}</button>
            <button type="button" className={navBtn} onClick={() => navigate("/appointments")}>{t("nav.myAppointments")}</button>
            <button type="button" className={navBtn} onClick={() => navigate("/account")}>{t("nav.account")}</button>
            <button type="button" className={navBtn} onClick={() => { logout(); navigate("/"); }}>{t("common.logOut")}</button>
          </div>
        </div>
      </div>

      <div className="max-w-5xl mx-auto px-6 py-6">
        {/* Controls */}
        <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <button type="button" className={ctrlBtn} onClick={() => goToWeek(addDays(weekStart, -7))}>← {t("empDash.prevWeek")}</button>
            <button type="button" className={ctrlBtn} onClick={() => goToWeek(mondayOf(new Date()))}>{t("empDash.thisWeek")}</button>
            <button type="button" className={ctrlBtn} onClick={() => goToWeek(addDays(weekStart, 7))}>{t("empDash.nextWeek")} →</button>
          </div>
          <div className="inline-flex rounded-lg border border-slate-300 overflow-hidden">
            <button
              type="button"
              onClick={() => setView("day")}
              className={`px-3 py-1.5 text-sm ${view === "day" ? "bg-slate-900 text-white" : "text-slate-700 hover:bg-slate-50"}`}
            >
              {t("empDash.day")}
            </button>
            <button
              type="button"
              onClick={() => setView("week")}
              className={`px-3 py-1.5 text-sm ${view === "week" ? "bg-slate-900 text-white" : "text-slate-700 hover:bg-slate-50"}`}
            >
              {t("empDash.week")}
            </button>
          </div>
        </div>

        {/* Day picker (only in day view) */}
        {view === "day" && (
          <div className="mb-5 flex flex-wrap gap-1.5">
            {weekDays.map((d, i) => (
              <button
                key={i}
                type="button"
                onClick={() => setDayIndex(i)}
                className={`px-3 py-1.5 text-sm rounded-lg border ${
                  i === dayIndex ? "bg-indigo-600 text-white border-indigo-600" : "bg-white text-slate-700 border-slate-300 hover:bg-slate-50"
                }`}
              >
                {weekdayShort(d, language)} {d.getDate()}
              </button>
            ))}
          </div>
        )}

        {/* Add break */}
        <form onSubmit={submitBreak} className="mb-6 bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5 p-4">
          <h2 className="text-sm font-semibold text-slate-800 mb-3">{t("empDash.addBreak")}</h2>
          <div className="flex flex-wrap items-end gap-3">
            <label className="text-sm">
              <span className="block text-xs text-slate-500 mb-1">{t("empDash.day")}</span>
              <select
                value={formDay}
                onChange={(e) => setFormDay(e.target.value)}
                className="border border-blue-200 rounded-lg px-2 py-1.5 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
              >
                {weekDays.map((d) => (
                  <option key={toYMD(d)} value={toYMD(d)}>{weekdayShort(d, language)} {d.getDate()}</option>
                ))}
              </select>
            </label>
            <label className="text-sm">
              <span className="block text-xs text-slate-500 mb-1">{t("empDash.from")}</span>
              <input type="time" value={formStart} onChange={(e) => setFormStart(e.target.value)}
                className="border border-blue-200 rounded-lg px-2 py-1.5 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400" />
            </label>
            <label className="text-sm">
              <span className="block text-xs text-slate-500 mb-1">{t("empDash.to")}</span>
              <input type="time" value={formEnd} onChange={(e) => setFormEnd(e.target.value)}
                className="border border-blue-200 rounded-lg px-2 py-1.5 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400" />
            </label>
            <label className="text-sm flex-1 min-w-[140px]">
              <span className="block text-xs text-slate-500 mb-1">{t("empDash.reason")}</span>
              <input type="text" maxLength={200} value={formReason} onChange={(e) => setFormReason(e.target.value)}
                placeholder={t("empDash.reasonPlaceholder")}
                className="w-full border border-blue-200 rounded-lg px-2 py-1.5 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400" />
            </label>
            <button type="submit" disabled={submitting}
              className="px-4 py-1.5 text-sm bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg transition-colors disabled:opacity-50">
              {submitting ? t("empDash.adding") : t("empDash.addBreakBtn")}
            </button>
          </div>
          {formError && <p className="mt-2 text-sm text-rose-700">{t(formError)}</p>}
        </form>

        {error && <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t(error)}</div>}
        {loading && <p className="text-slate-600">{t("common.loading")}</p>}

        {/* Agenda */}
        {!loading && (
          <div className="space-y-4">
            {visibleDays.map((date) => {
              const wh = workingHours.find((w) => w.dayOfWeek === dowName(date));
              const dayAppts = appointments
                .filter((a) => sameLocalDay(a.startTime, date))
                .sort((a, b) => new Date(a.startTime) - new Date(b.startTime));
              const dayBreaks = breaks
                .filter((b) => sameLocalDay(b.startTime, date))
                .sort((a, b) => new Date(a.startTime) - new Date(b.startTime));
              return (
                <div key={toYMD(date)} className="bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5 p-4">
                  <div className="flex items-center justify-between">
                    <h3 className="font-semibold text-slate-900">{formatDateLong(date, language)}</h3>
                    <span className="text-xs text-slate-500">
                      {wh ? `${wh.startTime.slice(0, 5)}–${wh.endTime.slice(0, 5)}` : t("empDash.dayOff")}
                    </span>
                  </div>

                  <div className="mt-3 space-y-1.5">
                    {dayAppts.length === 0 && dayBreaks.length === 0 ? (
                      <p className="text-sm text-slate-400">{t("empDash.nothing")}</p>
                    ) : (
                      <>
                        {dayAppts.map((a) => {
                          const isUpcoming = new Date(a.startTime) > new Date();
                          const busy = reminderBusyId === a.id;
                          const cooldownLeftMs = a.reminderSentAt
                            ? cooldownMs - (now - new Date(a.reminderSentAt).getTime())
                            : 0;
                          const cooling = cooldownLeftMs > 0;
                          return (
                            <div key={a.id} className="flex items-center gap-3 text-sm">
                              <span className="w-24 shrink-0 tabular-nums text-slate-700">{hhmm(a.startTime, language)}–{hhmm(a.endTime, language)}</span>
                              <span className="px-2 py-0.5 rounded-full text-xs bg-blue-50 text-blue-700 border border-blue-200">{t("empDash.appointment")}</span>
                              <span className="text-slate-800 truncate flex-1">{a.serviceName} · {a.clientName}</span>
                              {a.reminderSentAt && (
                                <span className="shrink-0 text-xs text-emerald-600">✓ {t("empDash.reminded")}</span>
                              )}
                              {isUpcoming && (
                                <button
                                  type="button"
                                  onClick={() => handleSendReminder(a)}
                                  disabled={busy || cooling}
                                  title={cooling ? t("empDash.reminderCooldown") : undefined}
                                  className="shrink-0 px-2 py-1 text-xs rounded-md border border-blue-200 text-blue-700 hover:bg-blue-50 transition-colors disabled:opacity-50"
                                >
                                  {busy
                                    ? t("empDash.sendingReminder")
                                    : cooling
                                      ? t("empDash.reminderCooldownIn", { minutes: Math.ceil(cooldownLeftMs / 60000) })
                                      : a.reminderSentAt
                                        ? t("empDash.resendReminder")
                                        : t("empDash.sendReminder")}
                                </button>
                              )}
                            </div>
                          );
                        })}
                        {dayBreaks.map((b) => (
                          <div key={b.id} className="flex items-center gap-3 text-sm">
                            <span className="w-24 shrink-0 tabular-nums text-slate-700">{hhmm(b.startTime, language)}–{hhmm(b.endTime, language)}</span>
                            <span className="px-2 py-0.5 rounded-full text-xs bg-amber-50 text-amber-700 border border-amber-200">{t("empDash.break")}</span>
                            <span className="text-slate-600 truncate flex-1">{b.reason || t("empDash.break")}</span>
                            <button
                              type="button"
                              onClick={() => handleDeleteBreak(b.id)}
                              aria-label={t("empDash.removeBreak")}
                              className="shrink-0 text-slate-400 hover:text-rose-600 transition-colors"
                            >
                              ✕
                            </button>
                          </div>
                        ))}
                      </>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
