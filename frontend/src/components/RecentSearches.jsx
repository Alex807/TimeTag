import { useState } from "react";
import { useLanguage } from "../context/LanguageContext";
import { addDays, categoryName, isSameDay, monthShort, weekdayShort } from "../utils/format";
import { clearSearchHistory, getSearchHistory } from "../utils/searchHistory";
import CategoryIcon from "./CategoryIcon";

const parseIso = (iso) => {
  const [y, m, d] = iso.split("-").map(Number);
  return new Date(y, m - 1, d);
};

/**
 * "Recent searches" under the landing search bar: the last few searches the visitor ran — each
 * holding the full criteria (service / category + location + date + time window) read from
 * client-side history (utils/searchHistory). Clicking one re-runs that whole search via
 * `onSelect(criteria)`. Hidden until there is at least one saved search.
 */
export default function RecentSearches({ onSelect }) {
  const { t, language } = useLanguage();
  const [history, setHistory] = useState(getSearchHistory);

  if (history.length === 0) return null;

  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const tomorrow = addDays(today, 1);

  const serviceLabel = (e) =>
    e.category ? categoryName(e.category, t) : e.q ? e.q : t("search.allTreatments");

  const timeLabel = (e) => {
    if (!e.date) return null;
    const d = parseIso(e.date);
    const day = isSameDay(d, today)
      ? t("datetime.today")
      : isSameDay(d, tomorrow)
        ? t("datetime.tomorrow")
        : `${weekdayShort(d, language)} ${d.getDate()} ${monthShort(d, language)}`;
    const fullDay = (!e.from && !e.to) || (e.from === "00:00" && e.to === "23:59");
    return fullDay ? `${day} · ${t("period.ANY")}` : `${day} · ${e.from}–${e.to}`;
  };

  const clear = () => {
    clearSearchHistory();
    setHistory([]);
  };

  return (
    <div className="mt-7">
      <div className="flex items-center justify-center gap-3 mb-3">
        <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">{t("client.recentSearches")}</p>
        <button
          type="button"
          onClick={clear}
          className="inline-flex items-center gap-1 rounded-full border border-slate-300/80 bg-white/60 px-2.5 py-1 text-xs font-medium text-slate-600 hover:bg-white hover:text-slate-800 hover:border-slate-400 transition-colors cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-400"
        >
          <svg className="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.7} d="M4 7h16M10 11v6M14 11v6M6 7l1 13a2 2 0 002 2h6a2 2 0 002-2l1-13M9 7V4a1 1 0 011-1h4a1 1 0 011 1v3" />
          </svg>
          {t("client.clearHistory")}
        </button>
      </div>
      <div className="flex flex-wrap justify-center gap-2.5">
        {history.map((e) => {
          const sub = [e.location, timeLabel(e)].filter(Boolean).join(" · ");
          const key = `${e.category || e.q || "all"}|${e.location || ""}|${e.date || ""}|${e.from || ""}|${e.to || ""}`;
          return (
            <button
              key={key}
              type="button"
              onClick={() => onSelect(e)}
              className="group flex items-center gap-2.5 rounded-2xl border border-white/70 bg-white/80 backdrop-blur pl-2 pr-3.5 py-1.5 text-left shadow-sm hover:bg-white hover:border-indigo-200 transition-colors cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-400"
            >
              <span className="grid place-items-center w-8 h-8 rounded-full bg-indigo-50 text-indigo-600 shrink-0">
                {e.category ? (
                  <CategoryIcon category={e.category} className="w-4 h-4" />
                ) : (
                  <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M21 21l-4.35-4.35M11 18a7 7 0 100-14 7 7 0 000 14z" />
                  </svg>
                )}
              </span>
              <span className="min-w-0">
                <span className="block text-sm font-medium text-slate-800 truncate">{serviceLabel(e)}</span>
                {sub && <span className="block text-xs text-slate-500 truncate">{sub}</span>}
              </span>
            </button>
          );
        })}
      </div>
    </div>
  );
}
