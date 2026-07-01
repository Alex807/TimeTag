import { useMemo, useState } from "react";
import { categoryName, formatDuration, PRICE_CURRENCY } from "../utils/format";
import { useLanguage } from "../context/LanguageContext";

/**
 * Wizard step 1: pick exactly one service from the business's catalog, with category chips
 * to filter. Single-select — choosing a card replaces the previous choice.
 */
export default function BookingServicesStep({ services, selectedServiceId, onSelect }) {
  const { t, language } = useLanguage();
  const categories = useMemo(() => {
    const seen = [];
    services.forEach((s) => {
      if (!seen.includes(s.category)) seen.push(s.category);
    });
    return seen;
  }, [services]);

  const [activeCategory, setActiveCategory] = useState("ALL");
  const visible =
    activeCategory === "ALL" ? services : services.filter((s) => s.category === activeCategory);

  return (
    <div>
      <h1 className="text-3xl font-bold text-slate-900 mb-5">{t("booking.selectServices")}</h1>

      <div className="flex flex-wrap gap-2 mb-5">
        <Chip active={activeCategory === "ALL"} onClick={() => setActiveCategory("ALL")}>
          {t("biz.all")}
        </Chip>
        {categories.map((c) => (
          <Chip key={c} active={activeCategory === c} onClick={() => setActiveCategory(c)}>
            {categoryName(c, t)}
          </Chip>
        ))}
      </div>

      <div className="space-y-3">
        {visible.length === 0 && <p className="text-slate-600">{t("booking.noServicesInCategory")}</p>}
        {visible.map((service) => {
          const selected = service.id === selectedServiceId;
          return (
            <button
              key={service.id}
              type="button"
              onClick={() => onSelect(service)}
              className={`w-full text-left rounded-2xl border p-4 transition-colors ${
                selected
                  ? "border-blue-500 bg-blue-50/40 ring-1 ring-blue-400"
                  : "border-blue-200/60 bg-white/85 hover:border-blue-300"
              }`}
            >
              <div className="flex justify-between gap-4">
                <div className="min-w-0">
                  <p className="font-semibold text-slate-900">{service.name}</p>
                  <p className="text-sm text-slate-500 mt-0.5">{formatDuration(service.durationMinutes, language)}</p>
                  {service.description && (
                    <p className="text-sm text-slate-500 mt-2 line-clamp-2">{service.description}</p>
                  )}
                  <p className="font-semibold text-slate-900 mt-3">
                    {Number(service.price).toFixed(2)} {PRICE_CURRENCY}
                  </p>
                </div>
                <span
                  className={`shrink-0 w-9 h-9 rounded-full flex items-center justify-center border text-lg ${
                    selected
                      ? "bg-blue-600 border-blue-600 text-white"
                      : "border-slate-300 text-slate-500"
                  }`}
                >
                  {selected ? "✓" : "+"}
                </span>
              </div>
            </button>
          );
        })}
      </div>
    </div>
  );
}

function Chip({ active, onClick, children }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`px-4 py-1.5 rounded-full text-sm border transition-colors ${
        active
          ? "bg-slate-900 text-white border-slate-900"
          : "bg-white text-slate-700 border-slate-200 hover:border-slate-300"
      }`}
    >
      {children}
    </button>
  );
}
