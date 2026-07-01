import { useCallback, useEffect, useMemo, useState } from "react";
import { getAvailableSlots } from "../api/businessApi";
import { addDays, formatSlotTime, isSameDay, monthShort, toIsoDate, weekdayShort } from "../utils/format";
import { useLanguage } from "../context/LanguageContext";

const STRIP_DAYS = 8;
const SCAN_LIMIT_DAYS = 30;

/**
 * Wizard step 3: choose a date and a time. A professional dropdown re-filters the slots, a
 * horizontal date strip moves week by week, and the time list comes from the slot engine. When
 * a professional is "any", a time shows if any qualified employee is free and we remember one to
 * book. Shows a "fully booked" empty state with a forward scan to the next free day.
 */
export default function BookingTimeStep({
  serviceId,
  professionals,
  selectedProfessionalId,
  onProfessionalChange,
  selectedDate,
  onDateChange,
  selectedTime,
  onTimeSelect,
}) {
  const { t, language } = useLanguage();
  const today = useMemo(() => {
    const d = new Date();
    d.setHours(0, 0, 0, 0);
    return d;
  }, []);

  const [stripStart, setStripStart] = useState(selectedDate);
  const [slotsData, setSlotsData] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [scanning, setScanning] = useState(false);
  // How far apart offered start times are (minutes). A coarser grid = fewer, calendar-style cards.
  const [granularity, setGranularity] = useState(15);

  const employeeId = selectedProfessionalId === "any" ? undefined : selectedProfessionalId;

  const loadSlots = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const data = await getAvailableSlots(serviceId, toIsoDate(selectedDate), employeeId, granularity);
      setSlotsData(data);
    } catch {
      setError("booking.errLoadTimes");
      setSlotsData(null);
    } finally {
      setLoading(false);
    }
  }, [serviceId, employeeId, selectedDate, granularity]);

  useEffect(() => {
    loadSlots();
  }, [loadSlots]);

  // Merge employee slot lists into a unique, sorted time list; remember an employee per time.
  const { times, employeeByTime } = useMemo(() => {
    if (!slotsData) return { times: [], employeeByTime: {} };
    const map = {};
    slotsData.employees.forEach((es) => {
      es.slots.forEach((iso) => {
        if (!map[iso]) map[iso] = es.employeeId;
      });
    });
    return { times: Object.keys(map).sort(), employeeByTime: map };
  }, [slotsData]);

  const stripDays = Array.from({ length: STRIP_DAYS }, (_, i) => addDays(stripStart, i));
  const canGoPrev = toIsoDate(stripStart) > toIsoDate(today);

  const findNextAvailable = async () => {
    setScanning(true);
    setError("");
    try {
      for (let i = 1; i <= SCAN_LIMIT_DAYS; i++) {
        const day = addDays(selectedDate, i);
        const data = await getAvailableSlots(serviceId, toIsoDate(day), employeeId, granularity);
        if (data.employees.some((es) => es.slots.length > 0)) {
          setStripStart(day);
          onDateChange(day);
          return;
        }
      }
      setError("booking.noAvailabilityDays");
    } finally {
      setScanning(false);
    }
  };

  const proLabel = selectedProfessionalId === "any"
    ? t("booking.noPreference")
    : professionals.find((p) => p.employeeId === selectedProfessionalId)?.name || t("booking.professional");

  return (
    <div>
      <h1 className="text-3xl font-bold text-slate-900 mb-5">{t("booking.selectDateTime")}</h1>

      {/* Professional selector + date jump */}
      <div className="flex items-center justify-between gap-3 mb-5">
        <select
          value={selectedProfessionalId}
          onChange={(e) => onProfessionalChange(e.target.value)}
          className="rounded-full border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-800 focus:outline-none focus:ring-2 focus:ring-blue-400"
          aria-label={t("booking.professional")}
        >
          <option value="any">{t("booking.noPreference")}</option>
          {professionals.map((p) => (
            <option key={p.employeeId} value={p.employeeId}>{p.name}</option>
          ))}
        </select>

        <label className="rounded-full border border-slate-200 bg-white px-3 py-2 text-sm text-slate-700 cursor-pointer">
          📅
          <input
            type="date"
            className="sr-only"
            min={toIsoDate(today)}
            value={toIsoDate(selectedDate)}
            onChange={(e) => {
              if (!e.target.value) return;
              const [y, m, d] = e.target.value.split("-").map(Number);
              const picked = new Date(y, m - 1, d);
              setStripStart(picked);
              onDateChange(picked);
            }}
          />
        </label>
      </div>

      {/* Date strip */}
      <div className="flex items-center justify-between mb-2">
        <p className="font-semibold text-slate-800">{t("booking.selectDate")}</p>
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

      <div className="flex gap-2 overflow-x-auto pb-2 mb-6">
        {stripDays.map((day) => {
          const past = toIsoDate(day) < toIsoDate(today);
          const selected = isSameDay(day, selectedDate);
          return (
            <button
              key={toIsoDate(day)}
              type="button"
              disabled={past}
              onClick={() => onDateChange(day)}
              className={`shrink-0 w-16 py-2 rounded-2xl border text-center transition-colors ${
                selected
                  ? "bg-blue-600 border-blue-600 text-white"
                  : past
                    ? "border-slate-100 text-slate-300 cursor-not-allowed"
                    : "border-slate-200 text-slate-700 hover:border-blue-300"
              }`}
            >
              <div className="text-xs">{weekdayShort(day, language)}</div>
              <div className="text-lg font-bold leading-tight">{day.getDate()}</div>
              <div className="text-xs">{monthShort(day, language)}</div>
            </button>
          );
        })}
      </div>

      {/* Times */}
      {loading && <p className="text-slate-600">{t("booking.loadingTimes")}</p>}
      {!loading && error && (
        <div className="p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">
          {error === "booking.noAvailabilityDays" ? t(error, { days: SCAN_LIMIT_DAYS }) : t(error)}
        </div>
      )}

      {!loading && !error && times.length === 0 && (
        <div className="text-center py-10">
          <div className="text-3xl mb-2" aria-hidden>📅</div>
          <p className="font-semibold text-slate-800">{t("booking.fullyBooked", { name: proLabel })}</p>
          <p className="text-sm text-slate-500 mt-1">{t("booking.tryAnotherDay")}</p>
          <button
            type="button"
            onClick={findNextAvailable}
            disabled={scanning}
            className="mt-4 px-4 py-2 rounded-full border border-slate-300 text-sm text-slate-700 hover:bg-slate-50 disabled:opacity-50"
          >
            {scanning ? t("searchpage.searching") : t("booking.goNextAvailable")}
          </button>
        </div>
      )}

      {!loading && !error && times.length > 0 && (
        <div>
          <div className="flex items-center justify-between mb-3 gap-3">
            <p className="font-semibold text-slate-800">{t("booking.pickTime")}</p>
            <div
              role="group"
              aria-label={t("booking.slotSpacing")}
              className="inline-flex rounded-full border border-slate-200 bg-white overflow-hidden text-sm"
            >
              {[15, 30, 60].map((g) => (
                <button
                  key={g}
                  type="button"
                  onClick={() => setGranularity(g)}
                  aria-pressed={granularity === g}
                  className={`px-3 py-1.5 font-medium transition-colors cursor-pointer ${
                    granularity === g ? "bg-blue-600 text-white" : "text-slate-600 hover:bg-slate-50"
                  }`}
                >
                  {t(g === 15 ? "booking.gran15" : g === 30 ? "booking.gran30" : "booking.gran60")}
                </button>
              ))}
            </div>
          </div>

          {granularity === 15 ? (
            // Fine grid: keep the compact list of time rows (heights trimmed ~30%).
            <div className="space-y-2">
              {times.map((iso) => {
                const selected = iso === selectedTime;
                return (
                  <button
                    key={iso}
                    type="button"
                    onClick={() => onTimeSelect(iso, employeeByTime[iso])}
                    className={`w-full text-left rounded-2xl border px-5 py-2 transition-colors ${
                      selected
                        ? "border-blue-500 ring-1 ring-blue-400 bg-blue-50/40"
                        : "border-blue-200/60 bg-white/85 hover:border-blue-300"
                    }`}
                  >
                    <span className="font-medium text-slate-900">{formatSlotTime(iso)}</span>
                  </button>
                );
              })}
            </div>
          ) : (
            // Coarser grid: fewer slots shown as calendar-style rectangular cards.
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
              {times.map((iso) => {
                const selected = iso === selectedTime;
                return (
                  <button
                    key={iso}
                    type="button"
                    onClick={() => onTimeSelect(iso, employeeByTime[iso])}
                    className={`rounded-2xl border px-3 py-6 text-center transition-colors ${
                      selected
                        ? "border-blue-500 ring-1 ring-blue-400 bg-blue-50/40"
                        : "border-blue-200/60 bg-white/85 hover:border-blue-300"
                    }`}
                  >
                    <span className="text-base font-semibold text-slate-900">{formatSlotTime(iso)}</span>
                  </button>
                );
              })}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
