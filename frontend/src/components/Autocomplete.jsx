import { useEffect, useRef, useState } from "react";

/**
 * Type-to-search input with a suggestions dropdown — the shared typeahead used by both the client
 * search city box and the business-registration city/district fields. The caller supplies
 * `getSuggestions(term)` returning a list of strings (async for an API-backed field like the city,
 * sync for a local list like the counties). Plain typing fires `onChange(text)`; choosing an option
 * — a click, or Enter on the first suggestion — fires `onSelect(value)`.
 *
 * It is deliberately policy-free: it never forces a selection. A parent that needs "must pick from
 * the list" (the search bar) tracks that itself via onChange/onSelect; a parent that allows free text
 * (the forms) simply ignores it. Pass a STABLE `getSuggestions` reference (a module-level function or
 * a useCallback) so the debounce effect doesn't refire on every render. `icon` renders before the
 * input; `inputRef` lets the parent focus the field.
 */
export default function Autocomplete({
  value,
  onChange,
  onSelect,
  getSuggestions,
  placeholder,
  minChars = 2,
  debounceMs = 200,
  className = "",
  name,
  icon,
  inputRef,
}) {
  const [suggestions, setSuggestions] = useState([]);
  const [focused, setFocused] = useState(false);
  const internalRef = useRef(null);
  const ref = inputRef || internalRef;

  // Debounced suggestion lookup while the field is focused; works for sync or async getSuggestions.
  useEffect(() => {
    if (!focused) return;
    const term = (value || "").trim();
    if (term.length < minChars) {
      setSuggestions([]);
      return;
    }
    let ignore = false;
    const handle = setTimeout(async () => {
      try {
        const list = await Promise.resolve(getSuggestions(term));
        if (!ignore) setSuggestions(Array.isArray(list) ? list : []);
      } catch {
        if (!ignore) setSuggestions([]);
      }
    }, debounceMs);
    return () => {
      ignore = true;
      clearTimeout(handle);
    };
  }, [value, focused, minChars, debounceMs, getSuggestions]);

  const choose = (val) => {
    onSelect(val);
    setSuggestions([]);
    setFocused(false);
  };

  const input = (
    <input
      ref={ref}
      type="text"
      name={name}
      value={value}
      autoComplete="off"
      onChange={(e) => onChange(e.target.value)}
      onFocus={() => setFocused(true)}
      onBlur={() => setTimeout(() => setFocused(false), 120)}
      onKeyDown={(e) => {
        // Enter commits the first suggestion instead of submitting the form.
        if (e.key === "Enter" && focused && suggestions.length > 0) {
          e.preventDefault();
          choose(suggestions[0]);
        }
      }}
      placeholder={placeholder}
      className={className}
    />
  );

  return (
    <div className="relative">
      {icon ? (
        <div className="flex items-center gap-2">
          {icon}
          {input}
        </div>
      ) : (
        input
      )}
      {focused && suggestions.length > 0 && (
        <div className="absolute left-0 top-full mt-1 w-full max-h-60 overflow-auto bg-white border border-slate-200 rounded-lg shadow-lg z-50 py-1">
          {suggestions.map((s) => (
            <button
              key={s}
              type="button"
              onMouseDown={(e) => e.preventDefault()}
              onClick={() => choose(s)}
              className="w-full text-left px-4 py-2 text-sm text-slate-700 hover:bg-indigo-50"
            >
              {s}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
