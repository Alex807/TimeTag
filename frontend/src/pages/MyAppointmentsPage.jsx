import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getMyAppointments } from "../api/businessApi";
import { formatDateLong, formatTimeRange, PRICE_CURRENCY } from "../utils/format";
import { useLanguage } from "../context/LanguageContext";

const STATUS_BADGE = {
  CONFIRMED: "bg-blue-50 text-blue-700 border-blue-200",
  CANCELLED: "bg-rose-50 text-rose-700 border-rose-200",
  COMPLETED: "bg-slate-100 text-slate-600 border-slate-200",
};

export default function MyAppointmentsPage() {
  const navigate = useNavigate();
  const { token } = useAuth();
  const { t } = useLanguage();

  const [appointments, setAppointments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [showFilters, setShowFilters] = useState(false);
  const [statusFilter, setStatusFilter] = useState("ALL"); // ALL | CONFIRMED | COMPLETED | CANCELLED
  const [timeFilter, setTimeFilter] = useState("ALL"); // ALL | WEEK | MONTH

  useEffect(() => {
    if (!token) navigate("/");
  }, [token, navigate]);

  const loadAppointments = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      setAppointments(await getMyAppointments());
    } catch {
      setError("appt.loadError");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAppointments();
  }, [loadAppointments]);

  // Read "now" once at mount (a lazy initializer keeps render pure).
  const [now] = useState(() => Date.now());

  // Current calendar week (Monday-based) and month bounds — for the time filter.
  const { dayStart, dayEnd, weekStart, weekEnd, monthStart, monthEnd } = useMemo(() => {
    const d = new Date(now);
    d.setHours(0, 0, 0, 0);
    const de = new Date(d);
    de.setDate(d.getDate() + 1); // start of tomorrow
    const dow = d.getDay(); // 0=Sun..6=Sat
    const ws = new Date(d);
    ws.setDate(d.getDate() + (dow === 0 ? -6 : 1 - dow)); // Monday of this week
    const we = new Date(ws);
    we.setDate(ws.getDate() + 7);
    const ms = new Date(now);
    ms.setHours(0, 0, 0, 0);
    ms.setDate(1);
    const me = new Date(ms);
    me.setMonth(ms.getMonth() + 1);
    return {
      dayStart: d.getTime(),
      dayEnd: de.getTime(),
      weekStart: ws.getTime(),
      weekEnd: we.getTime(),
      monthStart: ms.getTime(),
      monthEnd: me.getTime(),
    };
  }, [now]);

  const matchesFilters = (a) => {
    if (statusFilter !== "ALL" && a.status !== statusFilter) return false;
    if (timeFilter !== "ALL") {
      const ts = new Date(a.startTime).getTime();
      if (timeFilter === "TODAY") return ts >= dayStart && ts < dayEnd;
      if (timeFilter === "WEEK") return ts >= weekStart && ts < weekEnd;
      if (timeFilter === "MONTH") return ts >= monthStart && ts < monthEnd;
    }
    return true;
  };

  const filtersActive = statusFilter !== "ALL" || timeFilter !== "ALL";
  const visible = appointments.filter(matchesFilters);

  const isUpcoming = (a) => a.status === "CONFIRMED" && new Date(a.startTime).getTime() >= now;
  const upcoming = visible
    .filter(isUpcoming)
    .sort((a, b) => new Date(a.startTime) - new Date(b.startTime));
  const past = visible.filter((a) => !isUpcoming(a)); // backend already returns newest first

  if (!token) return null;

  return (
    <div className="min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      <div className="max-w-3xl mx-auto px-6 py-8">
        <button type="button" onClick={() => navigate("/")} className="text-sm text-slate-500 hover:text-slate-800 mb-4">
          ← {t("common.home")}
        </button>
        <div className="flex items-center justify-between gap-3 mb-5">
          <h1 className="text-3xl font-bold text-slate-900">{t("nav.myAppointments")}</h1>
          {!loading && !error && appointments.length > 0 && (
            <button
              type="button"
              onClick={() => setShowFilters((v) => !v)}
              aria-expanded={showFilters}
              className={`text-sm font-medium px-3 py-1.5 rounded-full border transition-colors ${
                filtersActive
                  ? "border-blue-300 bg-blue-50 text-blue-700"
                  : "border-slate-200 bg-white text-slate-600 hover:border-slate-300"
              }`}
            >
              {t("filter.filters")}{filtersActive ? " •" : ""}
            </button>
          )}
        </div>

        {showFilters && !loading && !error && appointments.length > 0 && (
          <div className="mb-6 p-4 rounded-2xl bg-white/85 backdrop-blur border border-blue-200/60 shadow-sm space-y-3">
            <FilterRow
              label={t("filter.status")}
              value={statusFilter}
              onChange={setStatusFilter}
              options={[
                ["ALL", t("filter.all")],
                ["CONFIRMED", t("status.CONFIRMED")],
                ["COMPLETED", t("status.COMPLETED")],
                ["CANCELLED", t("status.CANCELLED")],
              ]}
            />
            <FilterRow
              label={t("filter.time")}
              value={timeFilter}
              onChange={setTimeFilter}
              options={[
                ["ALL", t("filter.all")],
                ["TODAY", t("filter.today")],
                ["WEEK", t("filter.thisWeek")],
                ["MONTH", t("filter.thisMonth")],
              ]}
            />
          </div>
        )}

        {loading && <p className="text-slate-600">{t("common.loading")}</p>}
        {!loading && error && (
          <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t(error)}</div>
        )}

        {!loading && !error && appointments.length === 0 && (
          <div className="text-slate-600">
            <p>{t("appt.none")}</p>
            <button
              type="button"
              onClick={() => navigate("/search")}
              className="mt-4 py-2 px-5 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-full transition-colors"
            >
              {t("searchpage.title")}
            </button>
          </div>
        )}

        {!loading && !error && appointments.length > 0 && visible.length === 0 && (
          <p className="text-slate-600">{t("appt.noMatches")}</p>
        )}

        {!loading && !error && visible.length > 0 && (
          <div className="space-y-8">
            <Section title={t("appt.upcoming")} appointments={upcoming} emptyText={t("appt.noUpcoming")}>
              {(a) => (
                <AppointmentCard key={a.id} appointment={a} onOpen={() => navigate(`/appointments/${a.id}`)} />
              )}
            </Section>
            <Section title={t("appt.pastCancelled")} appointments={past} emptyText={t("appt.nothingHere")}>
              {(a) => (
                <AppointmentCard key={a.id} appointment={a} onOpen={() => navigate(`/appointments/${a.id}`)} />
              )}
            </Section>
          </div>
        )}
      </div>
    </div>
  );
}

function Section({ title, appointments, emptyText, children }) {
  // Collapsible: cards shown by default (triangle points up); collapsed hides them (triangle down).
  const [open, setOpen] = useState(true);
  return (
    <div>
      <h2 className="mb-3">
        <button
          type="button"
          onClick={() => setOpen((v) => !v)}
          aria-expanded={open}
          className="flex items-center gap-2 text-lg font-semibold text-slate-800 hover:text-slate-900"
        >
          <svg
            className={`w-3 h-3 text-slate-500 transition-transform ${open ? "" : "rotate-180"}`}
            viewBox="0 0 10 10"
            fill="currentColor"
            aria-hidden="true"
          >
            <path d="M5 2l4 6H1z" />
          </svg>
          {title} <span className="text-slate-400 font-normal">({appointments.length})</span>
        </button>
      </h2>
      {open &&
        (appointments.length === 0 ? (
          <p className="text-sm text-slate-500">{emptyText}</p>
        ) : (
          <div className="space-y-3">{appointments.map(children)}</div>
        ))}
    </div>
  );
}

function FilterRow({ label, value, onChange, options }) {
  return (
    <div className="flex items-center gap-2 flex-wrap">
      <span className="text-xs font-semibold text-slate-500 w-16 shrink-0">{label}</span>
      <div className="flex gap-2 flex-wrap">
        {options.map(([val, text]) => (
          <button
            key={val}
            type="button"
            onClick={() => onChange(val)}
            aria-pressed={value === val}
            className={`px-3 py-1 text-sm rounded-full border transition-colors ${
              value === val
                ? "bg-slate-900 text-white border-slate-900"
                : "bg-white text-slate-600 border-slate-200 hover:border-slate-300"
            }`}
          >
            {text}
          </button>
        ))}
      </div>
    </div>
  );
}

// A read-only summary card. The whole card is clickable and opens the appointment's detail page,
// where the actions (reschedule / cancel / book again) live.
function AppointmentCard({ appointment, onOpen }) {
  const { t, language } = useLanguage();
  const durationMin = durationMinutes(appointment);
  return (
    <div
      onClick={onOpen}
      role="button"
      tabIndex={0}
      onKeyDown={(e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          onOpen?.();
        }
      }}
      className="p-4 bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5 cursor-pointer transition-all hover:border-blue-300 hover:shadow-lg"
    >
      <div className="flex items-center justify-between gap-3">
        <span
          className={`px-2 py-0.5 text-xs rounded-full border ${
            STATUS_BADGE[appointment.status] || STATUS_BADGE.COMPLETED
          }`}
        >
          {t(`status.${appointment.status}`)}
        </span>
        <svg className="w-5 h-5 text-slate-400 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24" aria-hidden="true">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5l7 7-7 7" />
        </svg>
      </div>

      <p className="text-lg font-bold text-slate-900 mt-2">
        {formatDateLong(new Date(appointment.startTime), language)}
      </p>

      <div className="mt-3 pt-3 border-t border-slate-100 flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="font-semibold text-slate-800 truncate">{appointment.serviceName}</p>
          <p className="text-sm text-slate-500 mt-0.5 truncate">
            {appointment.businessName} · {t("booking.withName", { name: appointment.employeeName })}
          </p>
          <p className="text-sm text-slate-500 mt-0.5">
            {formatTimeRange(appointment.startTime, durationMin, language)} · {t("svc.minutesShort", { count: durationMin })}
          </p>
          {appointment.professionalRemoved && (
            <p className="mt-1 inline-block px-2 py-0.5 text-xs rounded-full border bg-amber-50 text-amber-700 border-amber-200">
              {t("appt.professionalRemoved")}
            </p>
          )}
        </div>
        <span className="text-sm font-semibold text-slate-800 shrink-0">
          {Number(appointment.price).toFixed(2)} {PRICE_CURRENCY}
        </span>
      </div>
    </div>
  );
}

// Duration in minutes derived from the appointment's start/end instants.
const durationMinutes = (appointment) =>
  Math.round((new Date(appointment.endTime) - new Date(appointment.startTime)) / 60000);
