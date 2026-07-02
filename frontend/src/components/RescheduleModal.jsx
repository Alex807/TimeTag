import { useCallback, useEffect, useMemo, useState } from "react";
import { getAvailableSlots, rescheduleAppointment, rescheduleAppointmentAsOwner } from "../api/businessApi";
import { addDays, formatDateLong, formatSlotTime, isSameDay, monthShort, toIsoDate, weekdayShort } from "../utils/format";
import { useLanguage } from "../context/LanguageContext";

const STRIP_DAYS = 7;

/**
 * A lightweight modal to move an existing appointment to a new time (same service + employee). It
 * reuses the slot engine via getAvailableSlots; the backend excludes this appointment from the
 * conflict checks, so its current slot never blocks the move. Pass `asOwner` to use the owner
 * endpoint. On success it calls onRescheduled(updatedAppointment) with the server's response.
 */
export default function RescheduleModal({ appointment, asOwner = false, onClose, onRescheduled }) {
  const { t, language } = useLanguage();

  const today = useMemo(() => {
    const d = new Date();
    d.setHours(0, 0, 0, 0);
    return d;
  }, []);
  const initialDate = useMemo(() => {
    const d = new Date(appointment.startTime);
    d.setHours(0, 0, 0, 0);
    return d < today ? today : d;
  }, [appointment.startTime, today]);

  const [selectedDate, setSelectedDate] = useState(initialDate);
  const [stripStart, setStripStart] = useState(initialDate);
  const [slotsData, setSlotsData] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [selectedTime, setSelectedTime] = useState("");
  const [saving, setSaving] = useState(false);

  const loadSlots = useCallback(async () => {
    setLoading(true);
    setError("");
    setSelectedTime("");
    try {
      // Same service + employee as the existing appointment (reschedule is time-only). Exclude this
      // appointment so its own current slot and nearby times are offered as valid targets.
      const data = await getAvailableSlots(
        appointment.serviceId,
        toIsoDate(selectedDate),
        appointment.employeeId,
        15,
        appointment.id
      );
      setSlotsData(data);
    } catch {
      setError("resched.errLoad");
      setSlotsData(null);
    } finally {
      setLoading(false);
    }
  }, [appointment.serviceId, appointment.employeeId, selectedDate]);

  useEffect(() => {
    loadSlots();
  }, [loadSlots]);

  const times = useMemo(() => {
    if (!slotsData) return [];
    const set = new Set();
    slotsData.employees.forEach((es) => es.slots.forEach((iso) => set.add(iso)));
    return Array.from(set).sort();
  }, [slotsData]);

  const stripDays = Array.from({ length: STRIP_DAYS }, (_, i) => addDays(stripStart, i));
  const canGoPrev = toIsoDate(stripStart) > toIsoDate(today);

  const handleConfirm = async () => {
    if (!selectedTime) return;
    setSaving(true);
    setError("");
    try {
      const reschedule = asOwner ? rescheduleAppointmentAsOwner : rescheduleAppointment;
      const updated = await reschedule(appointment.id, selectedTime);
      onRescheduled(updated);
    } catch (err) {
      const status = err.response?.status;
      setError(status === 409 ? "resched.err409" : status === 422 ? "resched.errTooLate" : "resched.err");
      setSaving(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 backdrop-blur-sm p-4"
      onClick={onClose}
    >
      <div
        className="w-full max-w-md bg-white rounded-2xl shadow-xl p-5 max-h-[85vh] overflow-y-auto"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-3 mb-1">
          <h2 className="text-lg font-bold text-slate-900">{t("resched.title")}</h2>
          <button
            type="button"
            onClick={onClose}
            className="text-slate-400 hover:text-slate-700 text-2xl leading-none"
            aria-label={t("common.cancel")}
          >
            ×
          </button>
        </div>
        <p className="text-sm text-slate-500">{t("resched.subtitle", { service: appointment.serviceName })}</p>
        <p className="text-xs text-slate-400 mb-4">
          {t("resched.current", {
            datetime: `${formatDateLong(new Date(appointment.startTime), language)}, ${formatSlotTime(appointment.startTime)}`,
          })}
        </p>

        {/* Date strip */}
        <div className="flex items-center justify-between mb-2">
          <p className="font-semibold text-slate-800 text-sm">{t("booking.selectDate")}</p>
          <div className="flex gap-1">
            <button
              type="button"
              disabled={!canGoPrev}
              onClick={() => canGoPrev && setStripStart(addDays(stripStart, -STRIP_DAYS))}
              className="w-8 h-8 rounded-full border border-slate-200 text-slate-600 disabled:opacity-30 hover:bg-slate-50"
              aria-label={t("booking.prevDays")}
            >
              ‹
            </button>
            <button
              type="button"
              onClick={() => setStripStart(addDays(stripStart, STRIP_DAYS))}
              className="w-8 h-8 rounded-full border border-slate-200 text-slate-600 hover:bg-slate-50"
              aria-label={t("booking.nextDays")}
            >
              ›
            </button>
          </div>
        </div>
        <div className="flex gap-2 overflow-x-auto pb-2 mb-4">
          {stripDays.map((day) => {
            const past = toIsoDate(day) < toIsoDate(today);
            const selected = isSameDay(day, selectedDate);
            return (
              <button
                key={toIsoDate(day)}
                type="button"
                disabled={past}
                onClick={() => setSelectedDate(day)}
                className={`shrink-0 w-14 py-2 rounded-2xl border text-center transition-colors ${
                  selected
                    ? "bg-blue-600 border-blue-600 text-white"
                    : past
                      ? "border-slate-100 text-slate-300 cursor-not-allowed"
                      : "border-slate-200 text-slate-700 hover:border-blue-300"
                }`}
              >
                <div className="text-xs">{weekdayShort(day, language)}</div>
                <div className="text-base font-bold leading-tight">{day.getDate()}</div>
                <div className="text-xs">{monthShort(day, language)}</div>
              </button>
            );
          })}
        </div>

        {/* Times */}
        {loading && <p className="text-slate-600 text-sm">{t("booking.loadingTimes")}</p>}
        {!loading && error && (
          <div className="p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm mb-3">{t(error)}</div>
        )}
        {!loading && !error && times.length === 0 && (
          <p className="text-sm text-slate-500 py-4 text-center">{t("resched.noTimes")}</p>
        )}
        {!loading && times.length > 0 && (
          <div className="grid grid-cols-3 gap-2 mb-4">
            {times.map((iso) => {
              const selected = iso === selectedTime;
              return (
                <button
                  key={iso}
                  type="button"
                  onClick={() => setSelectedTime(iso)}
                  className={`rounded-xl border px-2 py-2 text-center text-sm transition-colors ${
                    selected ? "border-blue-500 ring-1 ring-blue-400 bg-blue-50" : "border-slate-200 hover:border-blue-300"
                  }`}
                >
                  {formatSlotTime(iso)}
                </button>
              );
            })}
          </div>
        )}

        <div className="flex justify-end gap-2 pt-3 border-t border-slate-100">
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 text-sm rounded-full text-slate-600 hover:bg-slate-100"
          >
            {t("common.cancel")}
          </button>
          <button
            type="button"
            onClick={handleConfirm}
            disabled={!selectedTime || saving}
            className="px-4 py-2 text-sm rounded-full bg-blue-600 text-white font-medium hover:bg-blue-700 disabled:opacity-40"
          >
            {saving ? t("resched.saving") : t("resched.confirm")}
          </button>
        </div>
      </div>
    </div>
  );
}
