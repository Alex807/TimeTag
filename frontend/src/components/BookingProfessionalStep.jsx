import { useLanguage } from "../context/LanguageContext";

/**
 * Wizard step 2: pick a professional. The first card is "No preference" (book any free
 * employee), then one card per qualified employee. Ratings are a later feature, so a muted
 * "No reviews yet" stands in for the stars.
 */
export default function BookingProfessionalStep({ professionals, selectedProfessionalId, onSelect }) {
  const { t } = useLanguage();
  return (
    <div>
      <h1 className="text-3xl font-bold text-slate-900 mb-5">{t("booking.selectProfessional")}</h1>

      <div className="space-y-3">
        <ProCard selected={selectedProfessionalId === "any"} onClick={() => onSelect("any")}>
          <div className="flex items-center gap-3">
            <span className="w-12 h-12 rounded-full bg-blue-50 border border-blue-100 flex items-center justify-center text-blue-500 text-lg">
              ⇄
            </span>
            <div>
              <p className="font-semibold text-slate-900">{t("booking.noPreference")}</p>
              <p className="text-sm text-slate-500">{t("booking.maxAvailability")}</p>
            </div>
          </div>
        </ProCard>

        {professionals.map((p) => (
          <ProCard
            key={p.employeeId}
            selected={selectedProfessionalId === p.employeeId}
            onClick={() => onSelect(p.employeeId)}
          >
            <div className="flex items-center gap-3 min-w-0">
              {p.imageUrl ? (
                <img
                  src={p.imageUrl}
                  alt={p.name}
                  className="w-12 h-12 rounded-full object-cover"
                  referrerPolicy="no-referrer"
                />
              ) : (
                <span className="w-12 h-12 rounded-full bg-slate-100 flex items-center justify-center text-slate-500 font-semibold">
                  {initials(p.name)}
                </span>
              )}
              <div className="min-w-0">
                <p className="font-semibold text-slate-900 truncate">{p.name}</p>
                {p.description && <p className="text-sm text-slate-500 truncate">{p.description}</p>}
                <p className="text-xs text-slate-400 mt-0.5">{t("biz.noReviews")}</p>
              </div>
            </div>
          </ProCard>
        ))}

        {professionals.length === 0 && (
          <p className="text-slate-600">{t("booking.noProfessionals")}</p>
        )}
      </div>
    </div>
  );
}

function ProCard({ selected, onClick, children }) {
  const { t } = useLanguage();
  return (
    <button
      type="button"
      onClick={onClick}
      className={`w-full text-left rounded-2xl border p-4 transition-colors flex items-center justify-between gap-4 ${
        selected
          ? "border-blue-500 bg-blue-50/40 ring-1 ring-blue-400"
          : "border-blue-200/60 bg-white/85 hover:border-blue-300"
      }`}
    >
      {children}
      <span
        className={
          selected
            ? "shrink-0 w-9 h-9 rounded-full bg-blue-600 text-white flex items-center justify-center"
            : "shrink-0 px-4 py-1.5 rounded-full border border-slate-300 text-sm text-slate-700"
        }
      >
        {selected ? "✓" : t("booking.select")}
      </span>
    </button>
  );
}

const initials = (name) =>
  (name || "")
    .split(" ")
    .filter(Boolean)
    .map((part) => part[0])
    .slice(0, 2)
    .join("")
    .toUpperCase();
