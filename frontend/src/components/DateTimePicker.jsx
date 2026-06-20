import { useState } from "react";
import {
  addDays,
  daysInMonth,
  isSameDay,
  mondayIndex,
  monthLong,
  monthShort,
  startOfMonth,
  toIsoDate,
  weekdayShort,
} from "../utils/format";

const PERIODS = [
  { key: "ANY", label: "Any time" },
  { key: "MORNING", label: "Morning", hint: "9am – 12pm" },
  { key: "AFTERNOON", label: "Afternoon", hint: "12pm – 5pm" },
  { key: "EVENING", label: "Evening", hint: "5pm – 12am" },
  { key: "CUSTOM", label: "Custom" },
];

const WEEKDAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];

const addMonths = (date, n) => new Date(date.getFullYear(), date.getMonth() + n, 1);
const dayLabel = (date) => `${weekdayShort(date)} ${date.getDate()} ${monthShort(date)}`;

/**
 * Date + time-window picker for the search bar (mirrors the reference UI): Today/Tomorrow
 * shortcuts, a month calendar, and a time period (Any time / Morning / Afternoon / Evening /
 * Custom from–to). Selection only — it does not fetch availability; the search query carries the
 * chosen window. Controlled via `value` ({ date, period, from, to }) + `onChange`.
 */
export default function DateTimePicker({ value, onChange, onClose }) {
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const tomorrow = addDays(today, 1);

  const { date, period, from, to } = value;
  const [viewMonth, setViewMonth] = useState(startOfMonth(date || today));

  const setDate = (d) => onChange({ ...value, date: d });

  const setPeriod = (p) => {
    const next = { ...value, period: p };
    if (p !== "CUSTOM") {
      next.from = null;
      next.to = null;
    }
    // Choosing a concrete time implies a day; default to today if none picked yet.
    if (p !== "ANY" && !value.date) next.date = today;
    onChange(next);
  };

  const setCustom = (field, v) => onChange({ ...value, period: "CUSTOM", [field]: v });

  // Build the month grid: leading blanks for the Monday offset, then the days of the month.
  const monthStart = startOfMonth(viewMonth);
  const offset = mondayIndex(monthStart);
  const cells = [];
  for (let i = 0; i < offset; i++) cells.push(null);
  for (let d = 1; d <= daysInMonth(viewMonth); d++) {
    cells.push(new Date(viewMonth.getFullYear(), viewMonth.getMonth(), d));
  }
  const canGoPrevMonth = toIsoDate(monthStart) > toIsoDate(startOfMonth(today));

  return (
    <div className="w-[20rem] sm:w-[22rem] p-4 text-slate-800">
      {/* Quick day chips */}
      <div className="flex gap-2 mb-4">
        <DayChip selected={!!date && isSameDay(date, today)} onClick={() => setDate(today)} title="Today" sub={dayLabel(today)} />
        <DayChip selected={!!date && isSameDay(date, tomorrow)} onClick={() => setDate(tomorrow)} title="Tomorrow" sub={dayLabel(tomorrow)} />
      </div>

      {/* Month header */}
      <div className="flex items-center justify-between mb-2">
        <button
          type="button"
          disabled={!canGoPrevMonth}
          onClick={() => canGoPrevMonth && setViewMonth(addMonths(viewMonth, -1))}
          className="w-7 h-7 rounded-full border border-slate-200 text-slate-600 disabled:opacity-30 hover:bg-slate-50"
          aria-label="Previous month"
        >
          ‹
        </button>
        <span className="text-sm font-semibold">{monthLong(viewMonth)}</span>
        <button
          type="button"
          onClick={() => setViewMonth(addMonths(viewMonth, 1))}
          className="w-7 h-7 rounded-full border border-slate-200 text-slate-600 hover:bg-slate-50"
          aria-label="Next month"
        >
          ›
        </button>
      </div>

      {/* Weekday labels */}
      <div className="grid grid-cols-7 text-center text-[11px] text-slate-400 mb-1">
        {WEEKDAYS.map((w) => (
          <div key={w}>{w}</div>
        ))}
      </div>

      {/* Day grid */}
      <div className="grid grid-cols-7 gap-1 mb-4">
        {cells.map((cell, i) => {
          if (!cell) return <div key={`blank-${i}`} />;
          const past = toIsoDate(cell) < toIsoDate(today);
          const selected = !!date && isSameDay(cell, date);
          return (
            <button
              key={toIsoDate(cell)}
              type="button"
              disabled={past}
              onClick={() => setDate(cell)}
              className={`h-9 rounded-full text-sm transition-colors ${
                selected
                  ? "bg-blue-600 text-white"
                  : past
                    ? "text-slate-300 cursor-not-allowed"
                    : "text-slate-700 hover:bg-blue-50"
              }`}
            >
              {cell.getDate()}
            </button>
          );
        })}
      </div>

      {/* Time period */}
      <p className="text-sm font-semibold mb-2">Select time</p>
      <div className="flex flex-wrap gap-2 mb-3">
        {PERIODS.map((p) => (
          <button
            key={p.key}
            type="button"
            onClick={() => setPeriod(p.key)}
            className={`px-3 py-1.5 rounded-full text-xs border transition-colors ${
              period === p.key
                ? "bg-blue-600 border-blue-600 text-white"
                : "bg-white border-slate-200 text-slate-700 hover:border-blue-300"
            }`}
          >
            {p.label}
            {p.hint ? ` · ${p.hint}` : ""}
          </button>
        ))}
      </div>

      {period === "CUSTOM" && (
        <div className="flex items-center gap-2 mb-3">
          <input
            type="time"
            value={from || ""}
            onChange={(e) => setCustom("from", e.target.value)}
            className="flex-1 border border-slate-200 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
            aria-label="From time"
          />
          <span className="text-slate-400 text-sm">to</span>
          <input
            type="time"
            value={to || ""}
            onChange={(e) => setCustom("to", e.target.value)}
            className="flex-1 border border-slate-200 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
            aria-label="To time"
          />
        </div>
      )}

      <div className="flex justify-between items-center pt-1">
        <button
          type="button"
          onClick={() => onChange({ date: null, period: "ANY", from: null, to: null })}
          className="text-xs text-slate-500 hover:text-slate-800"
        >
          Clear
        </button>
        <button
          type="button"
          onClick={onClose}
          className="px-4 py-1.5 rounded-full bg-slate-900 text-white text-sm hover:bg-slate-700 transition-colors"
        >
          Done
        </button>
      </div>
    </div>
  );
}

function DayChip({ selected, onClick, title, sub }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`flex-1 rounded-xl border px-3 py-2 text-left transition-colors ${
        selected ? "border-blue-500 bg-blue-50" : "border-slate-200 hover:border-blue-300"
      }`}
    >
      <div className="text-sm font-semibold text-slate-800">{title}</div>
      <div className="text-xs text-slate-500">{sub}</div>
    </button>
  );
}
