import { useEffect, useRef, useState } from "react";
import { getServiceSuggestions } from "../api/businessApi";
import { useLanguage } from "../context/LanguageContext";
import { categoryName } from "../utils/format";
import CategoryIcon from "./CategoryIcon";

const prevent = (e) => e.preventDefault();

/**
 * The combined "what" control of the search bar. The user EITHER picks a service category from the
 * dropdown (kept as a chip) OR types a free-text service name — the two are mutually exclusive:
 * typing clears a chosen category, and picking a category clears the typed text. While the box is
 * empty the dropdown lists every category (with an icon); while typing it shows the categories whose
 * label matches first (so "massage" surfaces the Massage category even when no service is named that)
 * then live name suggestions. Controlled — the parent owns `category` and `query` for the search.
 * `label` is the small field caption shown above the control in the search bar.
 */
export default function ServiceSearchField({ label, categories, category, query, onCategoryChange, onQueryChange }) {
  const { t } = useLanguage();
  const [open, setOpen] = useState(false);
  const [suggestions, setSuggestions] = useState([]);
  const inputRef = useRef(null);

  const term = (query || "").trim();
  const needle = term.toLowerCase();

  // Live, debounced name suggestions while typing (mirrors the old search bar).
  useEffect(() => {
    if (!open || term.length < 2) {
      setSuggestions([]);
      return;
    }
    const handle = setTimeout(async () => {
      try {
        setSuggestions(await getServiceSuggestions(term));
      } catch {
        setSuggestions([]);
      }
    }, 250);
    return () => clearTimeout(handle);
  }, [term, open]);

  // Categories whose localized label or raw value contains the typed term — the bridge that lets an
  // English "massage" reach a Romanian-named "Masaj" service (and vice-versa).
  const matchingCategories =
    needle.length >= 2
      ? categories.filter(
          (c) =>
            categoryName(c.value, t).toLowerCase().includes(needle) || c.value.toLowerCase().includes(needle)
        )
      : [];

  const chooseCategory = (value) => {
    onCategoryChange(value);
    onQueryChange("");
    setOpen(false);
  };

  const chooseSuggestion = (name) => {
    onQueryChange(name);
    setOpen(false);
  };

  const handleType = (e) => {
    if (category) onCategoryChange(""); // typing replaces a chosen category
    onQueryChange(e.target.value);
  };

  return (
    <div className="relative flex-1">
      <div className="px-5 py-2.5">
        <span className="block text-[10px] font-semibold uppercase tracking-wider text-slate-400 mb-0.5">{label}</span>
        <div className="flex items-center gap-2">
          <svg className="w-4 h-4 text-slate-400 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M21 21l-4.35-4.35M11 18a7 7 0 100-14 7 7 0 000 14z" />
          </svg>
          {category ? (
            <div className="flex items-center gap-1.5 min-w-0 flex-1">
              <button
                type="button"
                onClick={() => setOpen((o) => !o)}
                className="flex items-center gap-1.5 min-w-0 text-sm text-slate-700"
              >
                <CategoryIcon category={category} className="w-4 h-4 text-indigo-600 shrink-0" />
                <span className="truncate">{categoryName(category, t)}</span>
              </button>
              <button
                type="button"
                onClick={() => chooseCategory("")}
                aria-label={t("search.clearCategory")}
                className="ml-0.5 text-slate-400 hover:text-slate-700 shrink-0"
              >
                <svg className="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 6l12 12M18 6L6 18" />
                </svg>
              </button>
            </div>
          ) : (
            <input
              ref={inputRef}
              type="text"
              value={query}
              onChange={handleType}
              onFocus={() => setOpen(true)}
              onBlur={() => setTimeout(() => setOpen(false), 120)}
              onKeyDown={(e) => {
                if (e.key !== "Enter" || !open) return;
                if (matchingCategories.length > 0) {
                  e.preventDefault();
                  chooseCategory(matchingCategories[0].value);
                } else if (suggestions.length > 0) {
                  e.preventDefault();
                  chooseSuggestion(suggestions[0]);
                }
              }}
              placeholder={t("search.allTreatments")}
              className="w-full text-sm text-slate-700 placeholder-slate-400 focus:outline-none bg-transparent"
            />
          )}
        </div>
      </div>

      {open && (
        <>
          {/* Outside-click catcher — only needed in chip mode (there is no input blur to close it). */}
          {category && <div className="fixed inset-0 z-40" onClick={() => setOpen(false)} />}
          <div className="absolute left-0 top-full mt-1 w-72 max-h-80 overflow-auto bg-white border border-slate-200 rounded-xl shadow-lg z-50 py-1">
            {needle.length < 2 ? (
              <>
                <Row onMouseDown={prevent} onClick={() => chooseCategory("")} active={!category && !query}>
                  <CategoryIcon category="ALL" className="w-5 h-5 text-slate-500 shrink-0" />
                  <span>{t("search.allCategories")}</span>
                </Row>
                {categories.map((c) => (
                  <Row key={c.value} onMouseDown={prevent} onClick={() => chooseCategory(c.value)} active={category === c.value}>
                    <CategoryIcon category={c.value} className="w-5 h-5 text-indigo-600 shrink-0" />
                    <span>{categoryName(c.value, t)}</span>
                  </Row>
                ))}
              </>
            ) : (
              <>
                {matchingCategories.length > 0 && (
                  <>
                    <SectionLabel>{t("search.categories")}</SectionLabel>
                    {matchingCategories.map((c) => (
                      <Row key={c.value} onMouseDown={prevent} onClick={() => chooseCategory(c.value)}>
                        <CategoryIcon category={c.value} className="w-5 h-5 text-indigo-600 shrink-0" />
                        <span>{categoryName(c.value, t)}</span>
                      </Row>
                    ))}
                  </>
                )}
                {suggestions.length > 0 && (
                  <>
                    <SectionLabel>{t("search.suggestions")}</SectionLabel>
                    {suggestions.map((name) => (
                      <Row key={name} onMouseDown={prevent} onClick={() => chooseSuggestion(name)}>
                        <svg className="w-4 h-4 text-slate-400 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M21 21l-4.35-4.35M11 18a7 7 0 100-14 7 7 0 000 14z" />
                        </svg>
                        <span className="truncate">{name}</span>
                      </Row>
                    ))}
                  </>
                )}
                {matchingCategories.length === 0 && suggestions.length === 0 && (
                  <p className="px-4 py-2 text-sm text-slate-400">{t("search.noMatches")}</p>
                )}
              </>
            )}
          </div>
        </>
      )}
    </div>
  );
}

function Row({ active, onClick, onMouseDown, children }) {
  return (
    <button
      type="button"
      onMouseDown={onMouseDown}
      onClick={onClick}
      className={`w-full flex items-center gap-2.5 text-left px-4 py-2 text-sm transition-colors ${
        active ? "bg-indigo-50 text-indigo-700 font-medium" : "text-slate-700 hover:bg-indigo-50"
      }`}
    >
      {children}
    </button>
  );
}

function SectionLabel({ children }) {
  return (
    <p className="px-4 pt-2 pb-1 text-[11px] font-semibold uppercase tracking-wide text-slate-400">{children}</p>
  );
}
