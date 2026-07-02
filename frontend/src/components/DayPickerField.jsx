import { useEffect, useRef, useState } from "react";
import { useLanguage } from "../context/LanguageContext";
import {
  daysInMonth,
  isSameDay,
  mondayIndex,
  monthLong,
  monthShort,
  startOfMonth,
  toIsoDate,
  weekdayShort,
} from "../utils/format";

const WEEKDAY_KEYS = ["mon", "tue", "wed", "thu", "fri", "sat", "sun"];
const addMonths = (date, n) => new Date(date.getFullYear(), date.getMonth() + n, 1);

// Parse a local "YYYY-MM-DD" into a Date (avoids the UTC shift of new Date("YYYY-MM-DD")).
const parseYmd = (s) => {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s || "");
  return m ? new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3])) : null;
};

/**
 * A compact day picker: a button showing the chosen date that opens a small month calendar popover
 * (any day from today on — not limited to a single week). Mirrors the search date picker's style.
 * Controlled: `value` is a "YYYY-MM-DD" string, `onChange` receives the same.
 */
export default function DayPickerField({ value, onChange }) {
  const { t, language } = useLanguage();
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const selected = parseYmd(value);

  const [open, setOpen] = useState(false);
  const [viewMonth, setViewMonth] = useState(() => startOfMonth(selected || today));
  const ref = useRef(null);

  // Close the popover on an outside click.
  useEffect(() => {
    if (!open) return;
    const onDown = (e) => {
      if (ref.current && !ref.current.contains(e.target)) setOpen(false);
    };
    document.addEventListener("mousedown", onDown);
    return () => document.removeEventListener("mousedown", onDown);
  }, [open]);

  const openPopover = () => {
    setViewMonth(startOfMonth(selected || today)); // jump to the selected month each time it opens
    setOpen(true);
  };

  const pick = (day) => {
    onChange(toIsoDate(day));
    setOpen(false);
  };

  // Build the month grid: leading blanks for the Monday offset, then the days of the month.
  const monthStart = startOfMonth(viewMonth);
  const offset = mondayIndex(monthStart);
  const cells = [];
  for (let i = 0; i < offset; i++) cells.push(null);
  for (let d = 1; d <= daysInMonth(viewMonth); d++) {
    cells.push(new Date(viewMonth.getFullYear(), viewMonth.getMonth(), d));
  }
  const canGoPrev = toIsoDate(monthStart) > toIsoDate(startOfMonth(today));

  const label = selected
    ? `${weekdayShort(selected, language)} ${selected.getDate()} ${monthShort(selected, language)}`
    : t("empDash.pickDay");

  return (
    <div ref={ref} className="relative">
      <button
        type="button"
        onClick={() => (open ? setOpen(false) : openPopover())}
        className="w-full border border-blue-200 rounded-lg px-2 py-1.5 text-sm bg-white text-left flex items-center justify-between gap-2 focus:outline-none focus:ring-2 focus:ring-blue-400"
      >
        <span className={selected ? "text-slate-800" : "text-slate-400"}>{label}</span>
        <span className="text-slate-400" aria-hidden="true">▾</span>
      </button>

      {open && (
        <div className="absolute z-20 mt-1 w-64 rounded-2xl border border-blue-200/70 bg-white/95 backdrop-blur shadow-lg shadow-blue-950/10 p-3 text-slate-800">
          <div className="flex items-center justify-between mb-2">
            <button
              type="button"
              disabled={!canGoPrev}
              onClick={() => canGoPrev && setViewMonth(addMonths(viewMonth, -1))}
              className="w-7 h-7 rounded-full border border-slate-200 text-slate-600 disabled:opacity-30 hover:bg-slate-50"
              aria-label={t("datetime.prevMonth")}
            >
              ‹
            </button>
            <span className="text-sm font-semibold">{monthLong(viewMonth, language)}</span>
            <button
              type="button"
              onClick={() => setViewMonth(addMonths(viewMonth, 1))}
              className="w-7 h-7 rounded-full border border-slate-200 text-slate-600 hover:bg-slate-50"
              aria-label={t("datetime.nextMonth")}
            >
              ›
            </button>
          </div>

          <div className="grid grid-cols-7 text-center text-[11px] text-slate-400 mb-1">
            {WEEKDAY_KEYS.map((w) => (
              <div key={w}>{t(`cal.${w}`)}</div>
            ))}
          </div>

          <div className="grid grid-cols-7 gap-1">
            {cells.map((cell, i) => {
              if (!cell) return <div key={`blank-${i}`} />;
              const past = toIsoDate(cell) < toIsoDate(today);
              const isSel = selected && isSameDay(cell, selected);
              return (
                <button
                  key={toIsoDate(cell)}
                  type="button"
                  disabled={past}
                  onClick={() => pick(cell)}
                  className={`h-8 rounded-full text-sm transition-colors ${
                    isSel
                      ? "bg-indigo-600 text-white"
                      : past
                        ? "text-slate-300 cursor-not-allowed"
                        : "text-slate-700 hover:bg-indigo-50"
                  }`}
                >
                  {cell.getDate()}
                </button>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}
