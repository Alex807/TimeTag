// Inline SVG icons for the service categories shown in the search dropdown. Hand-written stroke
// paths keyed by the ServiceCategory enum value (no icon library — consistent with the rest of the
// app, which uses inline SVGs). "ALL" is the "All categories" row; unknown values fall back to OTHER.
const PATHS = {
  ALL: (
    <>
      <rect x="3.5" y="3.5" width="7" height="7" rx="1.5" />
      <rect x="13.5" y="3.5" width="7" height="7" rx="1.5" />
      <rect x="3.5" y="13.5" width="7" height="7" rx="1.5" />
      <rect x="13.5" y="13.5" width="7" height="7" rx="1.5" />
    </>
  ),
  BEAUTY: <path d="M12 3l1.8 4.7L18.5 9l-4.7 1.3L12 15l-1.8-4.7L5.5 9l4.7-1.3z" />,
  HAIR: (
    <>
      <circle cx="6" cy="7" r="2.2" />
      <circle cx="6" cy="17" r="2.2" />
      <path d="M7.9 8.2L19 16.5M7.9 15.8L19 7.5" />
    </>
  ),
  BARBER: <path d="M4 8h16M6 8v4M9 8v4M12 8v4M15 8v4M18 8v4" />,
  NAILS: (
    <>
      <rect x="9" y="9" width="6" height="11" rx="2.5" />
      <path d="M10.5 9V6h3v3M12 3.2V6" />
    </>
  ),
  SKINCARE: <path d="M12 3.5s5 5.2 5 8.6a5 5 0 11-10 0c0-3.4 5-8.6 5-8.6z" />,
  MASSAGE: (
    <>
      <circle cx="12" cy="6" r="2" />
      <path d="M4 19c1.5-3 4.5-5 8-5s6.5 2 8 5" />
    </>
  ),
  WELLNESS: (
    <path d="M12 20C7 16.5 4 13.2 4 9.6 4 7.1 6 5 8.5 5c1.5 0 2.8.8 3.5 2 .7-1.2 2-2 3.5-2C18 5 20 7.1 20 9.6c0 3.6-3 6.9-8 10.4z" />
  ),
  FITNESS: <path d="M4 9.5v5M7 7.5v9M17 7.5v9M20 9.5v5M7 12h10" />,
  MEDICAL: (
    <>
      <rect x="4" y="4" width="16" height="16" rx="3.5" />
      <path d="M12 8.5v7M8.5 12h7" />
    </>
  ),
  DENTAL: (
    <path d="M7 4.5c-1.7 0-3 1.6-2.7 3.6.2 1.4.7 2.3.9 4 .2 1.7.4 4.4 1.6 4.4 1 0 1-2 1.5-3.4.3-.9.6-1.6 1.2-1.6s.9.7 1.2 1.6c.5 1.4.5 3.4 1.5 3.4 1.2 0 1.4-2.7 1.6-4.4.2-1.7.7-2.6.9-4C16.5 6.1 15.2 4.5 13.5 4.5c-1 0-1.2.6-1.5.6s-.5-.6-1.5-.6z" />
  ),
  PET: (
    <>
      <circle cx="7.5" cy="9.5" r="1.4" />
      <circle cx="11" cy="7.5" r="1.4" />
      <circle cx="14.5" cy="9.5" r="1.4" />
      <path d="M11 12c-2.2 0-4 1.8-4 3.6 0 1.3 1.1 2.1 2.3 1.8.6-.15 1.1-.4 1.7-.4s1.1.25 1.7.4c1.2.3 2.3-.5 2.3-1.8 0-1.8-1.8-3.6-4-3.6z" />
    </>
  ),
  HOME_SERVICES: <path d="M4 11l8-6 8 6M6.5 9.5V19h11V9.5" />,
  AUTO: (
    <>
      <path d="M4 13l1.6-4.4A2 2 0 017.5 7.3h9a2 2 0 011.9 1.3L20 13M4 13h16v4H4zM5 17v1.5M19 17v1.5" />
      <path d="M7 15h.01M17 15h.01" />
    </>
  ),
  EDUCATION: <path d="M3 9l9-4 9 4-9 4-9-4zM7 11v4c0 1.1 2.2 2 5 2s5-.9 5-2v-4" />,
  LEGAL: <path d="M12 4v16M7.5 20h9M4 7.5h16M7 7.5L4.5 13a2.5 2.5 0 005 0L7 7.5zM17 7.5L14.5 13a2.5 2.5 0 005 0L17 7.5z" />,
  OTHER: (
    <>
      <circle cx="6" cy="12" r="1.2" />
      <circle cx="12" cy="12" r="1.2" />
      <circle cx="18" cy="12" r="1.2" />
    </>
  ),
};

export default function CategoryIcon({ category, className = "w-5 h-5" }) {
  return (
    <svg
      className={className}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.7}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {PATHS[category] || PATHS.OTHER}
    </svg>
  );
}
