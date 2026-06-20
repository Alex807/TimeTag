import { useEffect, useRef, useState } from "react";
import { getCategories, getLocations, getServiceSuggestions } from "../api/businessApi";
import DateTimePicker from "./DateTimePicker";
import {
  addDays,
  categoryLabel,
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
 * The client search bar: four controls (category · service name · location · time) plus a Search
 * button, mirroring the reference UI. Category options, service-name suggestions and locality
 * suggestions are all fetched from the public API (debounced for the two text inputs). On submit it
 * hands a criteria object { q, category, location, date, from, to } to the parent, which decides
 * navigation. Used on both the landing page and the results page (prefilled via `initial`).
 */
export default function SearchBar({ initial, onSubmit }) {
  const [categories, setCategories] = useState([]);
  const [category, setCategory] = useState(initial?.category || "");
  const [categoryOpen, setCategoryOpen] = useState(false);

  const [q, setQ] = useState(initial?.q || "");
  const [serviceSuggestions, setServiceSuggestions] = useState([]);
  const [serviceFocused, setServiceFocused] = useState(false);

  const [location, setLocation] = useState(initial?.location || "");
  const [locationSuggestions, setLocationSuggestions] = useState([]);
  const [locationFocused, setLocationFocused] = useState(false);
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

  // Debounced service-name suggestions (only while the field is focused).
  useEffect(() => {
    if (!serviceFocused) return;
    const term = q.trim();
    if (term.length < 2) {
      setServiceSuggestions([]);
      return;
    }
    const handle = setTimeout(async () => {
      try {
        setServiceSuggestions(await getServiceSuggestions(term, category || undefined));
      } catch {
        setServiceSuggestions([]);
      }
    }, 250);
    return () => clearTimeout(handle);
  }, [q, category, serviceFocused]);

  // Debounced locality suggestions.
  useEffect(() => {
    if (!locationFocused) return;
    const term = location.trim();
    if (term.length < 2) {
      setLocationSuggestions([]);
      return;
    }
    const handle = setTimeout(async () => {
      try {
        setLocationSuggestions(await getLocations(term));
      } catch {
        setLocationSuggestions([]);
      }
    }, 250);
    return () => clearTimeout(handle);
  }, [location, locationFocused]);

  const categoryText = category ? categoryLabel(category) : "All categories";

  const today = startOfToday();
  const tomorrow = addDays(today, 1);

  const dayText = (d) => {
    if (isSameDay(d, today)) return "Today";
    if (isSameDay(d, tomorrow)) return "Tomorrow";
    return `${weekdayShort(d)} ${d.getDate()} ${monthShort(d)}`;
  };

  // Always reflect a chosen date in the control — even for "Any time" (this is the bug where picking
  // only Today left the label stuck on "Any time").
  const timeText = () => {
    if (!time.date) return "Any time";
    const periodText =
      time.period === "ANY"
        ? "Any time"
        : time.period === "CUSTOM"
          ? time.from && time.to
            ? `${time.from}–${time.to}`
            : "Custom"
          : time.period.charAt(0) + time.period.slice(1).toLowerCase();
    return `${dayText(time.date)} · ${periodText}`;
  };

  // Commit a service-name choice (from a click or the Enter key): fill the box and close the list.
  const selectService = (name) => {
    setQ(name);
    setServiceSuggestions([]);
    setServiceFocused(false);
  };

  // Commit a city choice (from a click or the Enter key): fill the box and mark it valid.
  const selectLocation = (name) => {
    setLocation(name);
    setLocationValid(true);
    setShowLocationError(false);
    setLocationSuggestions([]);
    setLocationFocused(false);
  };

  const submit = () => {
    // A valid city must be selected from the dropdown before searching.
    if (!locationValid) {
      setShowLocationError(true);
      setLocationFocused(true);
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
      className="bg-white rounded-2xl sm:rounded-full shadow-xl border border-slate-200 flex flex-col sm:flex-row sm:items-stretch sm:divide-x divide-slate-200"
    >
      {/* 1. Category */}
      <div className="relative flex-1">
        <button
          type="button"
          onClick={() => setCategoryOpen((o) => !o)}
          className="w-full flex items-center gap-2 px-5 py-3.5 text-left hover:bg-slate-50 transition-colors"
        >
          <svg className="w-4 h-4 text-slate-400 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M4 6h16M4 12h10M4 18h6" />
          </svg>
          <span className="truncate text-sm text-slate-700">{categoryText}</span>
        </button>
        {categoryOpen && (
          <>
            <div className="fixed inset-0 z-40" onClick={() => setCategoryOpen(false)} />
            <div className="absolute left-0 top-full mt-1 w-60 max-h-72 overflow-auto bg-white border border-slate-200 rounded-xl shadow-lg z-50 py-1">
              <CategoryItem active={category === ""} onClick={() => { setCategory(""); setCategoryOpen(false); }}>
                All categories
              </CategoryItem>
              {categories.map((c) => (
                <CategoryItem key={c.value} active={category === c.value} onClick={() => { setCategory(c.value); setCategoryOpen(false); }}>
                  {c.label}
                </CategoryItem>
              ))}
            </div>
          </>
        )}
      </div>

      {/* 2. Service name + live suggestions */}
      <div className="relative flex-1">
        <div className="flex items-center gap-2 px-5 py-3.5">
          <svg className="w-4 h-4 text-slate-400 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M21 21l-4.35-4.35M11 18a7 7 0 100-14 7 7 0 000 14z" />
          </svg>
          <input
            type="text"
            value={q}
            onChange={(e) => setQ(e.target.value)}
            onKeyDown={(e) => {
              // Enter picks the first suggestion (instead of submitting the form).
              if (e.key === "Enter" && serviceFocused && serviceSuggestions.length > 0) {
                e.preventDefault();
                selectService(serviceSuggestions[0]);
              }
            }}
            onFocus={() => setServiceFocused(true)}
            onBlur={() => setTimeout(() => setServiceFocused(false), 120)}
            placeholder="All treatments"
            className="w-full text-sm text-slate-700 placeholder-slate-400 focus:outline-none bg-transparent"
          />
        </div>
        {serviceFocused && serviceSuggestions.length > 0 && (
          <div className="absolute left-0 top-full mt-1 w-72 max-h-72 overflow-auto bg-white border border-slate-200 rounded-xl shadow-lg z-50 py-1">
            {serviceSuggestions.map((name) => (
              <button
                key={name}
                type="button"
                onMouseDown={(e) => e.preventDefault()}
                onClick={() => selectService(name)}
                className="w-full text-left px-4 py-2 text-sm text-slate-700 hover:bg-blue-50"
              >
                {name}
              </button>
            ))}
          </div>
        )}
      </div>

      {/* 3. Location + locality autocomplete */}
      <div className="relative flex-1">
        <div className="flex items-center gap-2 px-5 py-3.5">
          <svg className="w-4 h-4 text-slate-400 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M12 2C8.686 2 6 4.686 6 8c0 4.5 6 12 6 12s6-7.5 6-12c0-3.314-2.686-6-6-6zm0 8a2 2 0 110-4 2 2 0 010 4z" />
          </svg>
          <input
            ref={locationInputRef}
            type="text"
            value={location}
            onChange={(e) => {
              setLocation(e.target.value);
              setLocationValid(false); // re-typing invalidates until a city is re-picked
              setShowLocationError(false);
            }}
            onKeyDown={(e) => {
              // Enter picks the first suggestion (instead of submitting the form).
              if (e.key === "Enter" && locationFocused && locationSuggestions.length > 0) {
                e.preventDefault();
                selectLocation(locationSuggestions[0].name);
              }
            }}
            onFocus={() => setLocationFocused(true)}
            onBlur={() => setTimeout(() => setLocationFocused(false), 120)}
            placeholder="City or village"
            className={`w-full text-sm focus:outline-none bg-transparent ${
              showLocationError ? "text-rose-600 placeholder-rose-400" : "text-slate-700 placeholder-slate-400"
            }`}
          />
        </div>
        {locationFocused && locationSuggestions.length > 0 && (
          <div className="absolute left-0 top-full mt-1 w-64 max-h-72 overflow-auto bg-white border border-slate-200 rounded-xl shadow-lg z-50 py-1">
            {locationSuggestions.map((loc) => (
              <button
                key={loc.name}
                type="button"
                onMouseDown={(e) => e.preventDefault()}
                onClick={() => selectLocation(loc.name)}
                className="w-full text-left px-4 py-2 text-sm text-slate-700 hover:bg-blue-50"
              >
                {loc.name}
              </button>
            ))}
          </div>
        )}
      </div>

      {/* 4. Date / time */}
      <div className="relative flex-1">
        <button
          type="button"
          onClick={() => setTimeOpen((o) => !o)}
          className="w-full flex items-center gap-2 px-5 py-3.5 text-left hover:bg-slate-50 transition-colors"
        >
          <svg className="w-4 h-4 text-slate-400 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
          </svg>
          <span className="truncate text-sm text-slate-700">{timeText()}</span>
        </button>
        {timeOpen && (
          <>
            <div className="fixed inset-0 z-40" onClick={() => setTimeOpen(false)} />
            <div className="absolute right-0 top-full mt-1 bg-white border border-slate-200 rounded-2xl shadow-xl z-50">
              <DateTimePicker value={time} onChange={setTime} onClose={() => setTimeOpen(false)} />
            </div>
          </>
        )}
      </div>

      {/* Search */}
      <div className="flex items-center p-2">
        <button
          type="submit"
          className="w-full sm:w-auto bg-slate-900 text-white px-6 py-2.5 rounded-full text-sm font-semibold hover:bg-slate-700 transition-colors"
        >
          Search
        </button>
      </div>
    </form>
    {showLocationError && (
      <p className="mt-2 px-3 text-sm text-rose-600">Please select a city from the list.</p>
    )}
    </div>
  );
}

function CategoryItem({ active, onClick, children }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`w-full text-left px-4 py-2 text-sm transition-colors ${
        active ? "bg-blue-50 text-blue-800 font-medium" : "text-slate-700 hover:bg-blue-50"
      }`}
    >
      {children}
    </button>
  );
}
