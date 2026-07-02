import { forwardRef, useEffect, useImperativeHandle, useRef, useState } from "react";
import { useLanguage } from "../context/LanguageContext";

// Splits a stored "HH:mm" value into its two parts (blank when unset).
const split = (v) => {
  const match = /^(\d{2}):(\d{2})$/.exec(v || "");
  return match ? { h: match[1], m: match[2] } : { h: "", m: "" };
};

/**
 * A 24-hour time field shown as two boxed digit inputs (HH : MM) in the app palette — a lighter,
 * more polished replacement for the native <input type="time"> in forms.
 *
 * Controlled: `value` is a "HH:mm" string ("" when unset) and `onChange` receives the same; it emits
 * "" until both boxes hold a value. Keyboard: Enter moves hour → minute, and Enter on the minute box
 * calls `onComplete` so the parent can advance to the next field or submit. Exposes `focus()` via ref.
 */
const TimeField = forwardRef(function TimeField({ value, onChange, onComplete }, ref) {
  const { t } = useLanguage();
  const [hour, setHour] = useState(() => split(value).h);
  const [minute, setMinute] = useState(() => split(value).m);
  // Remember what we last emitted so the sync effect reacts only to *external* value changes
  // (e.g. the form clearing itself after a break is added) and never fights the user's typing.
  const lastEmitted = useRef(value);
  const hourRef = useRef(null);
  const minuteRef = useRef(null);

  useImperativeHandle(ref, () => ({ focus: () => hourRef.current?.focus() }), []);

  useEffect(() => {
    if (value !== lastEmitted.current) {
      const s = split(value);
      setHour(s.h);
      setMinute(s.m);
      lastEmitted.current = value;
    }
  }, [value]);

  const emit = (h, m) => {
    const next = h !== "" && m !== "" ? `${h.padStart(2, "0")}:${m.padStart(2, "0")}` : "";
    lastEmitted.current = next;
    onChange(next);
  };

  // Keep at most two digits and clamp to the field's max (23 for hours, 59 for minutes).
  const sanitize = (raw, max) => {
    const digits = raw.replace(/\D/g, "").slice(0, 2);
    return digits === "" ? "" : String(Math.min(Number(digits), max));
  };

  const changeHour = (raw) => { const h = sanitize(raw, 23); setHour(h); emit(h, minute); };
  const changeMinute = (raw) => { const m = sanitize(raw, 59); setMinute(m); emit(hour, m); };

  // Pad to two digits on blur so a lone "7" settles to "07".
  const blurHour = () => { if (hour) { const h = hour.padStart(2, "0"); setHour(h); emit(h, minute); } };
  const blurMinute = () => { if (minute) { const m = minute.padStart(2, "0"); setMinute(m); emit(hour, m); } };

  // Arrow up/down nudge the value, wrapping around like the native picker.
  const step = (part, delta) => {
    const max = part === "hour" ? 23 : 59;
    const cur = part === "hour" ? hour : minute;
    const n = (((cur === "" ? -1 : Number(cur)) + delta) % (max + 1) + (max + 1)) % (max + 1);
    const padded = String(n).padStart(2, "0");
    if (part === "hour") { setHour(padded); emit(padded, minute); }
    else { setMinute(padded); emit(hour, padded); }
  };

  const keyDown = (part) => (e) => {
    if (e.key === "ArrowUp") { e.preventDefault(); step(part, 1); }
    else if (e.key === "ArrowDown") { e.preventDefault(); step(part, -1); }
    else if (e.key === "Enter") {
      // Drive the flow instead of submitting the form: hour → minute, then hand off to onComplete.
      e.preventDefault();
      if (part === "hour") minuteRef.current?.focus();
      else onComplete?.();
    }
  };

  const boxClass =
    "w-12 h-11 rounded-xl border text-center text-lg font-semibold tabular-nums text-slate-800 " +
    "bg-slate-100 border-slate-200 placeholder:text-slate-300 transition-colors " +
    "focus:bg-indigo-50 focus:border-indigo-500 focus:text-indigo-700 focus:ring-2 focus:ring-indigo-400/40 focus:outline-none";

  return (
    <div className="inline-flex items-center gap-1.5">
      <input
        ref={hourRef}
        type="text"
        inputMode="numeric"
        maxLength={2}
        value={hour}
        placeholder="00"
        onChange={(e) => changeHour(e.target.value)}
        onBlur={blurHour}
        onFocus={(e) => e.target.select()}
        onKeyDown={keyDown("hour")}
        aria-label={t("time.hour")}
        className={boxClass}
      />
      <span className="text-lg font-semibold text-slate-400">:</span>
      <input
        ref={minuteRef}
        type="text"
        inputMode="numeric"
        maxLength={2}
        value={minute}
        placeholder="00"
        onChange={(e) => changeMinute(e.target.value)}
        onBlur={blurMinute}
        onFocus={(e) => e.target.select()}
        onKeyDown={keyDown("minute")}
        aria-label={t("time.minute")}
        className={boxClass}
      />
    </div>
  );
});

export default TimeField;
