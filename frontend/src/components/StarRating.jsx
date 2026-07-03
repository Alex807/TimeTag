import { useState } from "react";

/**
 * A 1–5 star rating. Read-only by default (shows filled stars for `value`, plus an optional
 * "(count)"); pass `editable` + `onChange` to let the user pick a rating by clicking a star.
 * Kept dependency-free — just spans/buttons styled with Tailwind.
 */
export default function StarRating({
  value = 0,
  count,
  editable = false,
  onChange,
  size = "text-base",
  showValue = false,
}) {
  const [hover, setHover] = useState(0);
  const active = editable ? hover || value : value;
  const stars = [1, 2, 3, 4, 5];

  return (
    <span className={`inline-flex items-center gap-0.5 ${size}`}>
      {stars.map((n) => {
        const filled = n <= Math.round(active);
        const colorClass = filled ? "text-amber-400" : "text-slate-300";
        if (!editable) {
          return (
            <span key={n} className={colorClass} aria-hidden>
              ★
            </span>
          );
        }
        return (
          <button
            key={n}
            type="button"
            onClick={() => onChange?.(n)}
            onMouseEnter={() => setHover(n)}
            onMouseLeave={() => setHover(0)}
            className={`leading-none transition-colors hover:text-amber-400 ${colorClass}`}
            aria-label={String(n)}
          >
            ★
          </button>
        );
      })}
      {showValue && value > 0 && (
        <span className="ml-1 text-sm font-medium text-slate-600">{value.toFixed(1)}</span>
      )}
      {typeof count === "number" && count > 0 && (
        <span className="ml-1 text-xs text-slate-400">({count})</span>
      )}
    </span>
  );
}
