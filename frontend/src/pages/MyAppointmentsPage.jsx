import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { getMyAppointments, cancelAppointment } from "../api/businessApi";
import { formatDateLong, formatTimeRange } from "../utils/format";

const STATUS_BADGE = {
  CONFIRMED: "bg-blue-50 text-blue-700 border-blue-200",
  CANCELLED: "bg-rose-50 text-rose-700 border-rose-200",
  COMPLETED: "bg-slate-100 text-slate-600 border-slate-200",
};

const statusLabel = (status) => status.charAt(0) + status.slice(1).toLowerCase();

export default function MyAppointmentsPage() {
  const navigate = useNavigate();
  const { token } = useAuth();

  const [appointments, setAppointments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [cancellingId, setCancellingId] = useState(null);

  useEffect(() => {
    if (!token) navigate("/");
  }, [token, navigate]);

  const loadAppointments = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      setAppointments(await getMyAppointments());
    } catch {
      setError("Could not load your appointments.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAppointments();
  }, [loadAppointments]);

  const handleCancel = async (appointment) => {
    const confirmed = window.confirm(
      `Cancel your ${appointment.serviceName} appointment on ${formatDateLong(new Date(appointment.startTime))}?`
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
      if (status === 409) setError("This appointment can no longer be cancelled.");
      else if (status === 403) setError("You can only cancel your own appointments.");
      else setError("Could not cancel. Please try again.");
    } finally {
      setCancellingId(null);
    }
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
          ← Home
        </button>
        <h1 className="text-3xl font-bold text-slate-900 mb-5">My appointments</h1>

        {loading && <p className="text-slate-600">Loading...</p>}
        {!loading && error && (
          <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{error}</div>
        )}

        {!loading && !error && appointments.length === 0 && (
          <div className="text-slate-600">
            <p>You have no appointments yet.</p>
            <button
              type="button"
              onClick={() => navigate("/search")}
              className="mt-4 py-2 px-5 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-full transition-colors"
            >
              Find a service
            </button>
          </div>
        )}

        {!loading && !error && appointments.length > 0 && (
          <div className="space-y-8">
            <Section title="Upcoming" appointments={upcoming} emptyText="No upcoming appointments.">
              {(a) => (
                <AppointmentCard
                  key={a.id}
                  appointment={a}
                  cancellable
                  cancelling={cancellingId === a.id}
                  onCancel={() => handleCancel(a)}
                />
              )}
            </Section>
            <Section title="Past & cancelled" appointments={past} emptyText="Nothing here yet.">
              {(a) => <AppointmentCard key={a.id} appointment={a} />}
            </Section>
          </div>
        )}
      </div>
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

function AppointmentCard({ appointment, cancellable = false, cancelling = false, onCancel }) {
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
              {statusLabel(appointment.status)}
            </span>
          </div>
          <p className="text-sm text-slate-600 mt-0.5">
            {appointment.businessName} · with {appointment.employeeName}
          </p>
          <p className="text-sm text-slate-700 mt-1">
            {formatDateLong(new Date(appointment.startTime))} · {formatTimeRange(appointment.startTime, durationMinutes(appointment))}
          </p>
        </div>
        {cancellable && (
          <button
            type="button"
            onClick={onCancel}
            disabled={cancelling}
            className="shrink-0 px-3 py-1 text-sm bg-rose-50 text-rose-700 hover:bg-rose-100 rounded-md transition-colors disabled:opacity-50"
          >
            {cancelling ? "Cancelling..." : "Cancel"}
          </button>
        )}
      </div>
    </div>
  );
}

// Duration in minutes derived from the appointment's start/end instants.
const durationMinutes = (appointment) =>
  Math.round((new Date(appointment.endTime) - new Date(appointment.startTime)) / 60000);
