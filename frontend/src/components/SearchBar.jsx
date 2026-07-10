import { useEffect, useRef, useState } from "react";
import { getCategories, getLocationNames } from "../api/businessApi";
import Autocomplete from "./Autocomplete";
import DateTimePicker from "./DateTimePicker";
import ServiceSearchField from "./ServiceSearchField";
import { useLanguage } from "../context/LanguageContext";
import {
  addDays,
  isSameDay,
  monthShort,
  PERIOD_WINDOWS,
  periodToWindow,
  toIsoDate,
  weekdayShort,
} from "../utils/format";

const parseIsoDate = (iso) => {
  const [y, m, d] = iso.split("-").map(Number);
  return new Date(y, m - 1, d);
};

const startOfToday = () => {
  const d = new Date();
  d.setHours(0, 0, 0, 0);
  return d;
};

// Map a from/to window back to a period chip (for prefilling from URL params).
const inferPeriod = (from, to) => {
  if (!from && !to) return "ANY";
  if (from === "00:00" && to === "23:59") return "ANY"; // full-day window = "any time" on a chosen date
  const match = Object.entries(PERIOD_WINDOWS).find(([, w]) => w.from === from && w.to === to);
  return match ? match[0] : "CUSTOM";
};

/**
 * The client search bar: three controls (service · location · time) plus a Search button. The
 * service control is combined — it lets the user pick a category (held as a chip) or type a free-text
 * service name (see ServiceSearchField). Category options and locality suggestions come from the
 * public API. On submit it hands a criteria object { q, category, location, date, from, to } to the
 * parent, which decides navigation. Used on both the landing page and the results page (prefilled
 * via `initial`). Category and free text are mutually exclusive, so only one of q / category is sent.
 */
export default function SearchBar({ initial, onSubmit }) {
  const { t, language } = useLanguage();
  const [categories, setCategories] = useState([]);
  const [category, setCategory] = useState(initial?.category || "");
  const [q, setQ] = useState(initial?.q || "");

  const [location, setLocation] = useState(initial?.location || "");
  // A search is only allowed once a city is picked from the dropdown (a prefilled value counts).
  const [locationValid, setLocationValid] = useState(!!initial?.location);
  const [showLocationError, setShowLocationError] = useState(false);
  const locationInputRef = useRef(null);

  const [time, setTime] = useState({
    // Default to "Today · Any time" (unless a date is carried in from the URL on the results page).
    date: initial?.date ? parseIsoDate(initial.date) : startOfToday(),
    period: inferPeriod(initial?.from || null, initial?.to || null),
    from: initial?.from || null,
    to: initial?.to || null,
  });
  const [timeOpen, setTimeOpen] = useState(false);

  useEffect(() => {
    let ignore = false;
    getCategories()
      .then((list) => {
        if (!ignore) setCategories(list);
      })
      .catch(() => {});
    return () => {
      ignore = true;
    };
  }, []);

  const today = startOfToday();
  const tomorrow = addDays(today, 1);

  const dayText = (d) => {
    if (isSameDay(d, today)) return t("datetime.today");
    if (isSameDay(d, tomorrow)) return t("datetime.tomorrow");
    return `${weekdayShort(d, language)} ${d.getDate()} ${monthShort(d, language)}`;
  };

  // Always reflect a chosen date in the control — even for "Any time" (this is the bug where picking
  // only Today left the label stuck on "Any time").
  const timeText = () => {
    if (!time.date) return t("period.ANY");
    const periodText =
      time.period === "ANY"
        ? t("period.ANY")
        : time.period === "CUSTOM"
          ? time.from && time.to
            ? `${time.from}–${time.to}`
            : t("period.CUSTOM")
          : t(`period.${time.period}`);
    return `${dayText(time.date)} · ${periodText}`;
  };

  const submit = () => {
    // A valid city must be selected from the dropdown before searching.
    if (!locationValid) {
      setShowLocationError(true);
      locationInputRef.current?.focus();
      return;
    }

    // Carry the date whenever one is picked. "Any time" on a chosen day means that whole day
    // (00:00–23:59), so the working-hours filter still applies to that weekday.
    let date;
    let from;
    let to;
    if (time.date) {
      date = toIsoDate(time.date);
      if (time.period === "ANY") {
        from = "00:00";
        to = "23:59";
      } else {
        const win = periodToWindow(time.period, time.from, time.to);
        from = win.from || undefined;
        to = win.to || undefined;
      }
    }

    onSubmit({
      // Category chip and free text are mutually exclusive; send whichever the user set.
      q: q.trim() || undefined,
      category: category || undefined,
      location: location.trim() || undefined,
      date,
      from,
      to,
    });
  };

  return (
    <div className="w-full">
    <form
      onSubmit={(e) => {
        e.preventDefault();
        submit();
      }}
      className="bg-white rounded-2xl sm:rounded-full shadow-[0_16px_44px_-12px_rgba(40,36,90,0.28)] border border-slate-200/80 flex flex-col sm:flex-row sm:items-stretch divide-y divide-slate-200/70 sm:divide-y-0 sm:divide-x sm:divide-slate-200/70"
    >
      {/* 1. Service (category chip or free-text name) */}
      <ServiceSearchField
        label={t("search.labelService")}
        categories={categories}
        category={category}
        query={q}
        onCategoryChange={setCategory}
        onQueryChange={setQ}
      />

      {/* 2. Location + locality autocomplete (shared typeahead; the search requires a picked city) */}
      <div className="relative flex-1">
        <div className="px-5 py-2.5">
          <span className="block text-[10px] font-semibold uppercase tracking-wider text-slate-400 mb-0.5">
            {t("search.labelLocation")}
          </span>
          <Autocomplete
            inputRef={locationInputRef}
            value={location}
            onChange={(v) => {
              setLocation(v);
              setLocationValid(false); // re-typing invalidates until a city is re-picked
              setShowLocationError(false);
            }}
            onSelect={(v) => {
              setLocation(v);
              setLocationValid(true);
              setShowLocationError(false);
            }}
            getSuggestions={getLocationNames}
            minChars={2}
            placeholder={t("search.cityOrVillage")}
            icon={
              <svg className="w-4 h-4 text-slate-400 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M12 2C8.686 2 6 4.686 6 8c0 4.5 6 12 6 12s6-7.5 6-12c0-3.314-2.686-6-6-6zm0 8a2 2 0 110-4 2 2 0 010 4z" />
              </svg>
            }
            className={`w-full text-sm focus:outline-none bg-transparent ${
              showLocationError ? "text-rose-600 placeholder-rose-400" : "text-slate-700 placeholder-slate-400"
            }`}
          />
        </div>
      </div>

      {/* 3. Date / time */}
      <div className="relative flex-1">
        <button
          type="button"
          onClick={() => setTimeOpen((o) => !o)}
          className="w-full px-5 py-2.5 text-left hover:bg-slate-50/70 transition-colors"
        >
          <span className="block text-[10px] font-semibold uppercase tracking-wider text-slate-400 mb-0.5">
            {t("search.labelWhen")}
          </span>
          <span className="flex items-center gap-2">
            <svg className="w-4 h-4 text-slate-400 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
            </svg>
            <span className="truncate text-sm text-slate-700">{timeText()}</span>
          </span>
        </button>
        {timeOpen && (
          <>
            <div className="fixed inset-0 z-40" onClick={() => setTimeOpen(false)} />
            <div className="absolute right-0 top-full mt-1 bg-white border border-slate-200 rounded-2xl shadow-xl z-50 max-h-[80vh] overflow-y-auto">
              <DateTimePicker value={time} onChange={setTime} onClose={() => setTimeOpen(false)} />
            </div>
          </>
        )}
      </div>

      {/* Search */}
      <div className="flex items-center p-2">
        <button
          type="submit"
          className="btn-indigo w-full sm:w-auto px-6 py-2.5 rounded-full text-sm font-semibold inline-flex items-center justify-center gap-2 cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-400 focus-visible:ring-offset-2"
        >
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M21 21l-4.35-4.35M11 18a7 7 0 100-14 7 7 0 000 14z" />
          </svg>
          {t("common.search")}
        </button>
      </div>
    </form>
    {showLocationError && (
      <p className="mt-2 px-3 text-sm text-rose-600">{t("search.selectCity")}</p>
    )}
    </div>
  );
}
