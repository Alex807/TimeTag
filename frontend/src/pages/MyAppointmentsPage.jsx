import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getMyAppointments, cancelAppointment } from "../api/businessApi";
import { formatDateLong, formatTimeRange } from "../utils/format";
import { useLanguage } from "../context/LanguageContext";
import RescheduleModal from "../components/RescheduleModal";

const STATUS_BADGE = {
  CONFIRMED: "bg-blue-50 text-blue-700 border-blue-200",
  CANCELLED: "bg-rose-50 text-rose-700 border-rose-200",
  COMPLETED: "bg-slate-100 text-slate-600 border-slate-200",
};

// Clients may reschedule only while the appointment is still at least 6h away (mirrors the backend rule).
const RESCHEDULE_CUTOFF_MS = 6 * 60 * 60 * 1000;

export default function MyAppointmentsPage() {
  const navigate = useNavigate();
  const { token } = useAuth();
  const { t, language } = useLanguage();

  const [appointments, setAppointments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [cancellingId, setCancellingId] = useState(null);
  const [reschedulingAppt, setReschedulingAppt] = useState(null);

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

  const handleCancel = async (appointment) => {
    const confirmed = window.confirm(
      t("appt.cancelConfirm", {
        service: appointment.serviceName,
        date: formatDateLong(new Date(appointment.startTime), language),
      })
    );
    if (!confirmed) return;

    setCancellingId(appointment.id);
    setError("");
    try {
      await cancelAppointment(appointment.id);
      setAppointments((prev) =>
        prev.map((a) => (a.id === appointment.id ? { ...a, status: "CANCELLED" } : a))
      );
    } catch (err) {
      const status = err.response?.status;
      if (status === 409) setError("appt.err409");
      else if (status === 403) setError("appt.err403");
      else setError("appt.errGeneric");
    } finally {
      setCancellingId(null);
    }
  };

  const handleRescheduled = (updated) => {
    setAppointments((prev) => prev.map((a) => (a.id === updated.id ? updated : a)));
    setReschedulingAppt(null);
  };

  // Read "now" once at mount (a lazy initializer keeps render pure).
  const [now] = useState(() => Date.now());
  const isUpcoming = (a) => a.status === "CONFIRMED" && new Date(a.startTime).getTime() >= now;
  const upcoming = appointments
    .filter(isUpcoming)
    .sort((a, b) => new Date(a.startTime) - new Date(b.startTime));
  const past = appointments.filter((a) => !isUpcoming(a)); // backend already returns newest first

  if (!token) return null;

  return (
    <div className="min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      <div className="max-w-3xl mx-auto px-6 py-8">
        <button type="button" onClick={() => navigate("/")} className="text-sm text-slate-500 hover:text-slate-800 mb-4">
          ← {t("common.home")}
        </button>
        <h1 className="text-3xl font-bold text-slate-900 mb-5">{t("nav.myAppointments")}</h1>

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

        {!loading && !error && appointments.length > 0 && (
          <div className="space-y-8">
            <Section title={t("appt.upcoming")} appointments={upcoming} emptyText={t("appt.noUpcoming")}>
              {(a) => (
                <AppointmentCard
                  key={a.id}
                  appointment={a}
                  cancellable
                  cancelling={cancellingId === a.id}
                  onCancel={() => handleCancel(a)}
                  onReschedule={() => setReschedulingAppt(a)}
                />
              )}
            </Section>
            <Section title={t("appt.pastCancelled")} appointments={past} emptyText={t("appt.nothingHere")}>
              {(a) => <AppointmentCard key={a.id} appointment={a} />}
            </Section>
          </div>
        )}
      </div>

      {reschedulingAppt && (
        <RescheduleModal
          appointment={reschedulingAppt}
          onClose={() => setReschedulingAppt(null)}
          onRescheduled={handleRescheduled}
        />
      )}
    </div>
  );
}

function Section({ title, appointments, emptyText, children }) {
  return (
    <div>
      <h2 className="text-lg font-semibold text-slate-800 mb-3">{title}</h2>
      {appointments.length === 0 ? (
        <p className="text-sm text-slate-500">{emptyText}</p>
      ) : (
        <div className="space-y-3">{appointments.map(children)}</div>
      )}
    </div>
  );
}

function AppointmentCard({ appointment, cancellable = false, cancelling = false, onCancel, onReschedule }) {
  const { t, language } = useLanguage();
  // Hide "Reschedule" once we're inside the 6h window; the backend enforces the same rule.
  const canReschedule = new Date(appointment.startTime).getTime() - Date.now() >= RESCHEDULE_CUTOFF_MS;
  return (
    <div className="p-4 bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5">
      <div className="flex items-start justify-between gap-4">
        <div className="min-w-0">
          <div className="flex items-center gap-2 flex-wrap">
            <p className="font-bold text-slate-900">{appointment.serviceName}</p>
            <span
              className={`px-2 py-0.5 text-xs rounded-full border ${
                STATUS_BADGE[appointment.status] || STATUS_BADGE.COMPLETED
              }`}
            >
              {t(`status.${appointment.status}`)}
            </span>
          </div>
          <p className="text-sm text-slate-600 mt-0.5">
            {appointment.businessName} · {t("booking.withName", { name: appointment.employeeName })}
          </p>
          {appointment.professionalRemoved && (
            <p className="mt-1 inline-block px-2 py-0.5 text-xs rounded-full border bg-amber-50 text-amber-700 border-amber-200">
              {t("appt.professionalRemoved")}
            </p>
          )}
          <p className="text-sm text-slate-700 mt-1">
            {formatDateLong(new Date(appointment.startTime), language)} · {formatTimeRange(appointment.startTime, durationMinutes(appointment), language)}
          </p>
        </div>
        {cancellable && (
          <div className="shrink-0 flex flex-col gap-2">
            {canReschedule ? (
              <button
                type="button"
                onClick={onReschedule}
                className="px-3 py-1 text-sm bg-blue-50 text-blue-700 hover:bg-blue-100 rounded-md transition-colors"
              >
                {t("appt.reschedule")}
              </button>
            ) : (
              // Within 6h: show a disabled, explained "Reschedule". The tooltip title sits on the
              // wrapper because a disabled <button> doesn't fire hover events, so its own title
              // would never appear; a small always-visible caption covers mobile/touch too.
              <div title={t("resched.errTooLate")} className="flex flex-col gap-0.5">
                <button
                  type="button"
                  disabled
                  className="px-3 py-1 text-sm bg-slate-100 text-slate-400 rounded-md cursor-not-allowed"
                >
                  {t("appt.reschedule")}
                </button>
                <span className="text-[10px] text-slate-400 text-center leading-tight">
                  {t("resched.lockedHint")}
                </span>
              </div>
            )}
            <button
              type="button"
              onClick={onCancel}
              disabled={cancelling}
              className="px-3 py-1 text-sm bg-rose-50 text-rose-700 hover:bg-rose-100 rounded-md transition-colors disabled:opacity-50"
            >
              {cancelling ? t("appt.cancelling") : t("common.cancel")}
            </button>
          </div>
        )}
      </div>
    </div>
  );
}

// Duration in minutes derived from the appointment's start/end instants.
const durationMinutes = (appointment) =>
  Math.round((new Date(appointment.endTime) - new Date(appointment.startTime)) / 60000);
