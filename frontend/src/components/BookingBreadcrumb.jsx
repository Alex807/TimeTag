const STEPS = [
  { key: "services", label: "Services" },
  { key: "professional", label: "Professional" },
  { key: "time", label: "Time" },
  { key: "confirm", label: "Confirm" },
];

/**
 * The "Services › Professional › Time › Confirm" wizard breadcrumb. Completed steps are
 * clickable to jump back; the current step is bold; later steps are muted and disabled.
 */
export default function BookingBreadcrumb({ current, completed, onNavigate }) {
  return (
    <nav className="flex items-center gap-2 text-sm mb-4 flex-wrap">
      {STEPS.map((step, i) => {
        const isCurrent = step.key === current;
        const isDone = completed.includes(step.key);
        const clickable = isDone && !isCurrent;
        return (
          <span key={step.key} className="flex items-center gap-2">
            {i > 0 && <span className="text-slate-300" aria-hidden>›</span>}
            <button
              type="button"
              disabled={!clickable}
              onClick={() => clickable && onNavigate(step.key)}
              className={
                isCurrent
                  ? "font-semibold text-slate-900"
                  : isDone
                    ? "text-slate-600 hover:text-slate-900"
                    : "text-slate-300 cursor-default"
              }
            >
              {step.label}
            </button>
          </span>
        );
      })}
    </nav>
  );
}
