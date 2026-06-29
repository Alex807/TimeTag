// Reusable account avatar: shows the uploaded/Google image if present, otherwise an initials
// placeholder (first + last initial, uppercased) on a stable per-name color. Sizing and shape
// (e.g. "w-24 h-24 rounded-full text-2xl") come from the caller via `className`.

const COLORS = ["#3b82f6", "#8b5cf6", "#ec4899", "#f59e0b", "#10b981", "#06b6d4", "#6366f1", "#ef4444"];

const initialsOf = (firstName, lastName) => {
  const a = (firstName || "").trim()[0] || "";
  const b = (lastName || "").trim()[0] || "";
  return (a + b).toUpperCase() || "?";
};

const colorFor = (seed) => {
  let h = 0;
  for (let i = 0; i < (seed || "").length; i++) h = (h * 31 + seed.charCodeAt(i)) >>> 0;
  return COLORS[h % COLORS.length];
};

export default function Avatar({ imageUrl, firstName, lastName, alt, className = "", style }) {
  if (imageUrl) {
    return (
      <img
        src={imageUrl}
        alt={alt || `${firstName || ""} ${lastName || ""}`.trim()}
        referrerPolicy="no-referrer"
        className={`object-cover ${className}`}
        style={style}
      />
    );
  }
  return (
    <span
      role="img"
      aria-label={alt || `${firstName || ""} ${lastName || ""}`.trim()}
      className={`inline-flex items-center justify-center font-semibold text-white select-none ${className}`}
      style={{ backgroundColor: colorFor(`${firstName || ""}${lastName || ""}`), ...style }}
    >
      {initialsOf(firstName, lastName)}
    </span>
  );
}
