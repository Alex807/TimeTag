import { lazy, Suspense, useCallback, useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import {
  getAppointmentById,
  getBusinessProfile,
  getBusinessServices,
  cancelAppointment,
} from "../api/businessApi";
import { formatDateLong, formatTimeRange, PRICE_CURRENCY } from "../utils/format";
import { useLanguage } from "../context/LanguageContext";
import RescheduleModal from "../components/RescheduleModal";
import AppointmentReview from "../components/AppointmentReview";

// Lazy so the Leaflet map only loads when a detail page for a located business is opened.
const BusinessMap = lazy(() => import("../components/BusinessMap"));

const RESCHEDULE_CUTOFF_MS = 6 * 60 * 60 * 1000;

const STATUS_BADGE = {
  CONFIRMED: "bg-blue-50 text-blue-700 border-blue-200",
  CANCELLED: "bg-rose-50 text-rose-700 border-rose-200",
  COMPLETED: "bg-slate-100 text-slate-600 border-slate-200",
};

/**
 * Full-page detail for one of the client's own appointments. Fetches it by id, shows the service,
 * business contact block and contextual actions: reschedule/cancel while it's still upcoming (with
 * the same 6h rule as the list), or "Book again" once it's over/cancelled — the latter enabled only
 * if the service is still bookable (business + service still active).
 */
export default function AppointmentDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { token } = useAuth();
  const { t, language } = useLanguage();

  const [appointment, setAppointment] = useState(null);
  const [business, setBusiness] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [cancelling, setCancelling] = useState(false);
  const [showReschedule, setShowReschedule] = useState(false);
  const [rebookState, setRebookState] = useState("idle"); // idle | checking | available | unavailable
  const [now] = useState(() => Date.now()); // captured once so render stays pure

  useEffect(() => {
    if (!token) navigate("/");
  }, [token, navigate]);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const appt = await getAppointmentById(id);
      setAppointment(appt);

      // Business contact block — best-effort; a soft-deleted business 404s and we simply omit it.
      getBusinessProfile(appt.businessId).then(setBusiness).catch(() => setBusiness(null));

      // "Book again" only matters once the appointment is over/cancelled. Check the service is still
      // bookable: getBusinessServices gates on the business being active and returns active services,
      // so a 404 (business gone) or a missing serviceId (service gone) both mean "unavailable".
      const over = !(appt.status === "CONFIRMED" && new Date(appt.startTime).getTime() >= Date.now());
      if (over) {
        setRebookState("checking");
        getBusinessServices(appt.businessId)
          .then((services) =>
            setRebookState(services.some((s) => s.id === appt.serviceId) ? "available" : "unavailable"))
          .catch(() => setRebookState("unavailable"));
      }
    } catch (err) {
      const status = err.response?.status;
      setError(status === 404 || status === 403 ? "apptDetail.notFound" : "appt.loadError");
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    load();
  }, [load]);

  const handleCancel = async () => {
    const confirmed = window.confirm(
      t("appt.cancelConfirm", {
        service: appointment.serviceName,
        date: formatDateLong(new Date(appointment.startTime), language),
      })
    );
    if (!confirmed) return;
    setCancelling(true);
    setError("");
    try {
      await cancelAppointment(appointment.id);
      setAppointment((prev) => ({ ...prev, status: "CANCELLED" }));
    } catch (err) {
      const status = err.response?.status;
      if (status === 409) setError("appt.err409");
      else if (status === 403) setError("appt.err403");
      else setError("appt.errGeneric");
    } finally {
      setCancelling(false);
    }
  };

  const handleRescheduled = (updated) => {
    setAppointment(updated);
    setShowReschedule(false);
  };

  const isUpcoming =
    appointment &&
    appointment.status === "CONFIRMED" &&
    new Date(appointment.startTime).getTime() >= now;
  const canReschedule =
    isUpcoming && new Date(appointment.startTime).getTime() - now >= RESCHEDULE_CUTOFF_MS;
  const durationMin = appointment
    ? Math.round((new Date(appointment.endTime) - new Date(appointment.startTime)) / 60000)
    : 0;

  const directionsUrl = (() => {
    if (!business) return null;
    if (business.latitude != null && business.longitude != null) {
      return `https://www.google.com/maps/dir/?api=1&destination=${business.latitude},${business.longitude}`;
    }
    const a = business.address;
    if (!a) return null;
    return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(
      `${a.streetName} ${a.streetNumber}, ${a.city}`
    )}`;
  })();

  if (!token) return null;

  return (
    <div className="min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      <div className="max-w-7xl mx-auto px-6 py-8">
        <button
          type="button"
          onClick={() => navigate("/appointments")}
          className="text-sm text-slate-500 hover:text-slate-800 mb-4"
        >
          ← {t("nav.myAppointments")}
        </button>

        {loading && <p className="text-slate-600">{t("common.loading")}</p>}
        {!loading && error && (
          <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t(error)}</div>
        )}

        {!loading && appointment && (
          <div className="grid grid-cols-1 lg:grid-cols-[28rem_1fr] gap-6 items-start">
            <div className="space-y-5">
              <div className="rounded-2xl bg-white/85 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
              <span
                className={`inline-block px-2 py-0.5 text-xs rounded-full border ${
                  STATUS_BADGE[appointment.status] || STATUS_BADGE.COMPLETED
                }`}
              >
                {t(`status.${appointment.status}`)}
              </span>
              <h1 className="text-2xl font-bold text-slate-900 mt-2">
                {formatDateLong(new Date(appointment.startTime), language)}
              </h1>
              <p className="text-sm text-slate-500 mt-0.5">{t("appt.doesNotRepeat")}</p>

              <div className="mt-4 pt-4 border-t border-slate-100">
                <div className="flex items-start justify-between gap-3">
                  <div className="min-w-0">
                    <p className="font-semibold text-slate-900">{appointment.serviceName}</p>
                    <p className="text-sm text-slate-600 mt-0.5">
                      {appointment.businessName} · {t("booking.withName", { name: appointment.employeeName })}
                    </p>
                    <p className="text-sm text-slate-500 mt-0.5">
                      {formatTimeRange(appointment.startTime, durationMin, language)} ·{" "}
                      {t("svc.minutesShort", { count: durationMin })}
                    </p>
                    {appointment.professionalRemoved && (
                      <p className="mt-1 inline-block px-2 py-0.5 text-xs rounded-full border bg-amber-50 text-amber-700 border-amber-200">
                        {t("appt.professionalRemoved")}
                      </p>
                    )}
                  </div>
                  <span className="font-semibold text-slate-900 shrink-0">
                    {Number(appointment.price).toFixed(2)} {PRICE_CURRENCY}
                  </span>
                </div>
                {appointment.notes && (
                  <p className="text-sm text-slate-600 mt-3 bg-slate-50 rounded-lg p-3">{appointment.notes}</p>
                )}
              </div>

              <div className="mt-5 flex flex-col gap-2">
                {isUpcoming && (
                  <>
                    {canReschedule ? (
                      <button
                        type="button"
                        onClick={() => setShowReschedule(true)}
                        className="w-full py-2.5 px-4 bg-blue-600 hover:bg-blue-700 text-white font-medium rounded-xl transition-colors"
                      >
                        {t("appt.reschedule")}
                      </button>
                    ) : (
                      <div title={t("resched.errTooLate")}>
                        <button
                          type="button"
                          disabled
                          className="w-full py-2.5 px-4 bg-slate-100 text-slate-400 font-medium rounded-xl cursor-not-allowed"
                        >
                          {t("appt.reschedule")}
                        </button>
                        <p className="text-[11px] text-slate-400 text-center mt-1">{t("resched.errTooLate")}</p>
                      </div>
                    )}
                    <button
                      type="button"
                      onClick={handleCancel}
                      disabled={cancelling}
                      className="w-full py-2.5 px-4 bg-rose-50 text-rose-700 hover:bg-rose-100 font-medium rounded-xl transition-colors disabled:opacity-50"
                    >
                      {cancelling ? t("appt.cancelling") : t("common.cancel")}
                    </button>
                  </>
                )}

                {!isUpcoming && (
                  <>
                    {rebookState === "checking" && (
                      <p className="text-sm text-slate-500 text-center">{t("apptDetail.rebookChecking")}</p>
                    )}
                    {rebookState === "available" && (
                      <button
                        type="button"
                        onClick={() =>
                          navigate(`/book/${appointment.businessId}?serviceId=${appointment.serviceId}`)
                        }
                        className="w-full py-2.5 px-4 bg-blue-600 hover:bg-blue-700 text-white font-medium rounded-xl transition-colors"
                      >
                        {t("appt.bookAgain")}
                      </button>
                    )}
                    {rebookState === "unavailable" && (
                      <p className="text-sm text-slate-500 text-center bg-slate-50 rounded-lg p-3">
                        {t("apptDetail.rebookUnavailable")}
                      </p>
                    )}
                  </>
                )}
              </div>
            </div>

            {appointment.status === "COMPLETED" && (
              <AppointmentReview appointment={appointment} businessLogo={business?.businessLogo} />
            )}

            {business && (
              <div className="rounded-2xl bg-white/85 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
                <h2 className="font-bold text-slate-900">{business.businessName}</h2>
                {business.primaryPhoneNumber && (
                  <a
                    href={`tel:${business.primaryPhoneNumber}`}
                    className="block text-sm text-blue-700 hover:underline mt-2"
                  >
                    📞 {business.primaryPhoneNumber}
                  </a>
                )}
                {business.address && (
                  <p className="text-sm text-slate-600 mt-1">
                    📍 {business.address.streetName} {business.address.streetNumber}, {business.address.city}
                  </p>
                )}
                {directionsUrl && (
                  <a
                    href={directionsUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-block mt-3 text-sm font-medium text-blue-700 hover:underline"
                  >
                    {t("apptDetail.directions")}
                  </a>
                )}
              </div>
            )}
            </div>

            {business && business.latitude != null && business.longitude != null && (
              <aside className="lg:sticky lg:top-6">
                <Suspense fallback={<div className="h-80 lg:h-[70vh] w-full rounded-2xl bg-white/60 animate-pulse" />}>
                  <BusinessMap
                    points={[{ latitude: business.latitude, longitude: business.longitude, label: business.businessName }]}
                    heightClass="h-80 lg:h-[70vh]"
                  />
                </Suspense>
              </aside>
            )}
          </div>
        )}
      </div>

      {showReschedule && appointment && (
        <RescheduleModal
          appointment={appointment}
          onClose={() => setShowReschedule(false)}
          onRescheduled={handleRescheduled}
        />
      )}
    </div>
  );
}
