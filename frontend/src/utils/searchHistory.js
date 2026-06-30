// Client-side search history for the landing page — purely front-end, stored in the browser's
// localStorage (no backend, no DB). Keeps the most recent searches the visitor ran, with all of
// their criteria (service / category + location + date + time window) so a click can re-run the
// exact same search. Capped and de-duplicated, most-recent first.
const KEY = "tt_search_history";
const LIMIT = 6;

// Keep only the criteria fields a search actually carries.
const normalize = (c = {}) => ({
  q: c.q || undefined,
  category: c.category || undefined,
  location: c.location || undefined,
  date: c.date || undefined,
  from: c.from || undefined,
  to: c.to || undefined,
});

// Identity of a search, used to de-duplicate repeats.
const keyOf = (c) =>
  [c.q || "", c.category || "", c.location || "", c.date || "", c.from || "", c.to || ""].join("|");

export const getSearchHistory = () => {
  try {
    const list = JSON.parse(localStorage.getItem(KEY) || "[]");
    return Array.isArray(list) ? list : [];
  } catch {
    return [];
  }
};

// Save a search to the top of the history (most-recent first, deduped, capped at LIMIT).
export const recordSearch = (criteria) => {
  const entry = normalize(criteria);
  // Ignore "empty" searches that carry no service, place or date.
  if (!entry.q && !entry.category && !entry.location && !entry.date) return;
  try {
    const next = [entry, ...getSearchHistory().filter((e) => keyOf(e) !== keyOf(entry))].slice(0, LIMIT);
    localStorage.setItem(KEY, JSON.stringify(next));
  } catch {
    // Storage unavailable (private mode / quota) — history is a nice-to-have, so ignore.
  }
};

export const clearSearchHistory = () => {
  try {
    localStorage.removeItem(KEY);
  } catch {
    // ignore
  }
};
