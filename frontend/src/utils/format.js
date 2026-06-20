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

// Mirrors the backend ServiceCategory enum.
export const SERVICE_CATEGORIES = [
  "HAIR",
  "NAILS",
  "MASSAGE",
  "MEDICAL_CONSULT",
  "DENTAL",
  "FITNESS_SESSION",
  "LEGAL_CONSULT",
  "OTHER",
];

// "MEDICAL_CONSULT" -> "Medical consult"
export const categoryLabel = (category) =>
  category ? category.charAt(0) + category.slice(1).toLowerCase().replace(/_/g, " ") : "";
