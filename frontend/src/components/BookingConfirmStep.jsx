import { formatDateLong, formatTimeRange } from "../utils/format";

/**
 * Wizard step 4: review the booking and add optional notes. The actual "Confirm booking" button
 * lives in the summary card (consistent with the other steps).
 */
export default function BookingConfirmStep({
  service,
  professionalLabel,
  date,
  time,
  notes,
  onNotesChange,
  error,
  phoneRequired,
}) {
  return (
    <div>
      <h1 className="text-3xl font-bold text-slate-900 mb-5">Review and confirm</h1>

      <div className="rounded-2xl border border-blue-200/60 bg-white/85 p-5 space-y-2 text-sm text-slate-700">
        <p>
          <span className="text-slate-500">When: </span>
          {formatDateLong(date)}, {formatTimeRange(time, service.durationMinutes)}
        </p>
        <p>
          <span className="text-slate-500">Service: </span>
          {service.name}
        </p>
        <p>
          <span className="text-slate-500">With: </span>
          {professionalLabel}
        </p>
      </div>

      <div className="mt-5">
        <label className="block text-sm font-medium text-slate-700 mb-1">Notes (optional)</label>
        <textarea
          value={notes}
          onChange={(e) => onNotesChange(e.target.value)}
          rows={3}
          maxLength={500}
          placeholder="Anything the professional should know?"
          className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
        />
      </div>

      {phoneRequired && (
        <p className="mt-3 text-xs text-slate-500">
          You'll be asked to verify your phone number before the booking is placed.
        </p>
      )}

      {error && (
        <div className="mt-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{error}</div>
      )}
    </div>
  );
}
