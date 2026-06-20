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

// "Saturday 20 June"
export const formatDateLong = (date) =>
  date.toLocaleDateString("en-GB", { weekday: "long", day: "numeric", month: "long" });

export const weekdayShort = (date) => date.toLocaleDateString("en-GB", { weekday: "short" }); // "Sat"
export const monthShort = (date) => date.toLocaleDateString("en-GB", { month: "short" }); // "Jun"
export const monthLong = (date) => date.toLocaleDateString("en-GB", { month: "long", year: "numeric" }); // "June 2026"

// Calendar helpers for the month-grid date picker.
export const startOfMonth = (date) => new Date(date.getFullYear(), date.getMonth(), 1);
export const daysInMonth = (date) => new Date(date.getFullYear(), date.getMonth() + 1, 0).getDate();
// Monday-first weekday index (0 = Mon ... 6 = Sun) of a date — for laying out the calendar grid.
export const mondayIndex = (date) => (date.getDay() + 6) % 7;

// minutes -> "1 hour 30 min" / "45 min"
export const formatDuration = (minutes) => {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  const parts = [];
  if (h) parts.push(`${h} hour${h > 1 ? "s" : ""}`);
  if (m) parts.push(`${m} min`);
  return parts.join(" ") || "0 min";
};

// "13:00-14:00 (1 hour)" for a start instant + duration
export const formatTimeRange = (startIso, durationMinutes) => {
  const end = new Date(new Date(startIso).getTime() + durationMinutes * 60000).toISOString();
  return `${formatSlotTime(startIso)}-${formatSlotTime(end)} (${formatDuration(durationMinutes)})`;
};

// "HOME_SERVICES" -> "Home services". Categories themselves come from GET /categories (the backend
// enum is the single source of truth); this is just a fallback label formatter for a raw value.
export const categoryLabel = (category) =>
  category ? category.charAt(0) + category.slice(1).toLowerCase().replace(/_/g, " ") : "";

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

// "50.00 RON" or "50.00 – 120.00 RON" from a list of service prices.
export const formatPriceRange = (prices, currency) => {
  const nums = (prices || []).map(Number).filter((n) => !Number.isNaN(n));
  if (nums.length === 0) return "";
  const min = Math.min(...nums);
  const max = Math.max(...nums);
  return min === max
    ? `${min.toFixed(2)} ${currency}`
    : `${min.toFixed(2)} – ${max.toFixed(2)} ${currency}`;
};
