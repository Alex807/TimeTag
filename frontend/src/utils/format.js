// Shared formatting helpers for the booking flow. The app is single-timezone (Europe/Bucharest).

const ZONE = "Europe/Bucharest";

// "YYYY-MM-DD" for a Date (local), the format the slots API expects.
export const toIsoDate = (date) => {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, "0");
  const d = String(date.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
};

export const addDays = (date, days) => {
  const next = new Date(date);
  next.setDate(next.getDate() + days);
  return next;
};

export const isSameDay = (a, b) => toIsoDate(a) === toIsoDate(b);

// 24-hour time of an ISO instant, rendered in Bucharest (e.g. "09:00").
export const formatSlotTime = (iso) =>
  new Date(iso).toLocaleTimeString("ro-RO", {
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
    timeZone: ZONE,
  });

// Map a UI language ("en" / "ro") to the locale used for date formatting.
export const localeFor = (lang) => (lang === "ro" ? "ro-RO" : "en-GB");

// "Saturday 20 June" (localized to the active language)
export const formatDateLong = (date, lang = "en") =>
  date.toLocaleDateString(localeFor(lang), { weekday: "long", day: "numeric", month: "long" });

export const weekdayShort = (date, lang = "en") => date.toLocaleDateString(localeFor(lang), { weekday: "short" }); // "Sat"
export const monthShort = (date, lang = "en") => date.toLocaleDateString(localeFor(lang), { month: "short" }); // "Jun"
export const monthLong = (date, lang = "en") => date.toLocaleDateString(localeFor(lang), { month: "long", year: "numeric" }); // "June 2026"

// Calendar helpers for the month-grid date picker.
export const startOfMonth = (date) => new Date(date.getFullYear(), date.getMonth(), 1);
export const daysInMonth = (date) => new Date(date.getFullYear(), date.getMonth() + 1, 0).getDate();
// Monday-first weekday index (0 = Mon ... 6 = Sun) of a date — for laying out the calendar grid.
export const mondayIndex = (date) => (date.getDay() + 6) % 7;

// minutes -> "1 hour 30 min" / "1 oră 30 min"
export const formatDuration = (minutes, lang = "en") => {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  const parts = [];
  if (h) parts.push(`${h} ${lang === "ro" ? (h > 1 ? "ore" : "oră") : h > 1 ? "hours" : "hour"}`);
  if (m) parts.push(`${m} min`);
  return parts.join(" ") || "0 min";
};

// "13:00-14:00 (1 hour)" for a start instant + duration
export const formatTimeRange = (startIso, durationMinutes, lang = "en") => {
  const end = new Date(new Date(startIso).getTime() + durationMinutes * 60000).toISOString();
  return `${formatSlotTime(startIso)}-${formatSlotTime(end)} (${formatDuration(durationMinutes, lang)})`;
};

// "HOME_SERVICES" -> "Home services". Categories themselves come from GET /categories (the backend
// enum is the single source of truth); this is just a fallback label formatter for a raw value.
export const categoryLabel = (category) =>
  category ? category.charAt(0) + category.slice(1).toLowerCase().replace(/_/g, " ") : "";

// Localized category name for a raw enum value (e.g. "HAIR" -> "Hair" / "Coafură"), falling back to
// the English-style label when the active dictionary has no entry. `t` is the translate fn from
// useLanguage(); keeping it as an argument lets this stay a plain helper outside React.
export const categoryName = (value, t) => {
  if (!value) return "";
  const key = `cat.${value}`;
  const translated = t(key);
  return translated === key ? categoryLabel(value) : translated;
};

// Time-period chips -> a [from, to] "HH:mm" window for the search API. ANY omits the window so the
// backend takes the "any time" path. Evening ends at 23:59 because LocalTime 24:00 is invalid.
export const PERIOD_WINDOWS = {
  ANY: { from: null, to: null },
  MORNING: { from: "09:00", to: "12:00" },
  AFTERNOON: { from: "12:00", to: "17:00" },
  EVENING: { from: "17:00", to: "23:59" },
};

export const periodToWindow = (period, customFrom, customTo) =>
  period === "CUSTOM"
    ? { from: customFrom || null, to: customTo || null }
    : PERIOD_WINDOWS[period] || PERIOD_WINDOWS.ANY;

// The single, app-wide display currency. TimeTag is Romania-only (district = județ), so prices are
// shown in RON; a business no longer stores its own currency.
export const PRICE_CURRENCY = "RON";

// "50.00 RON" or "50.00 – 120.00 RON" from a list of service prices.
export const formatPriceRange = (prices) => {
  const nums = (prices || []).map(Number).filter((n) => !Number.isNaN(n));
  if (nums.length === 0) return "";
  const min = Math.min(...nums);
  const max = Math.max(...nums);
  return min === max
    ? `${min.toFixed(2)} ${PRICE_CURRENCY}`
    : `${min.toFixed(2)} – ${max.toFixed(2)} ${PRICE_CURRENCY}`;
};

// Great-circle distance between two lat/lng points, in metres (Haversine). Used to rank and annotate
// search results by how far they are from the client's current location — computed on the client, since
// the search response already carries each business's coordinates.
export const haversineMeters = (lat1, lng1, lat2, lng2) => {
  const R = 6371000; // Earth radius in metres
  const toRad = (deg) => (deg * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLng = toRad(lng2 - lng1);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2;
  return 2 * R * Math.asin(Math.sqrt(a));
};

// A short human distance: at/above 1 km → "2.4 km" (one decimal); under 1 km → metres rounded to the
// nearest 100 m with a 100 m floor ("300 m", "900 m") so a very-close result never reads "0 m".
export const formatDistance = (meters) => {
  if (meters == null) return "";
  if (meters >= 1000) return `${(meters / 1000).toFixed(1)} km`;
  const rounded = Math.max(100, Math.round(meters / 100) * 100);
  return `${rounded} m`;
};
