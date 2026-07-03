import { useState } from "react";
import { useLanguage } from "../context/LanguageContext";

/**
 * Reusable image carousel for a business gallery. Shows the gallery photos with hover-revealed prev/next
 * arrows and dot indicators, an always-on round logo badge, and a gradient placeholder when the business
 * has no gallery yet. Purely presentational: navigation between businesses is handled by the parent, and
 * the carousel's own controls call stopPropagation so they never trigger the parent's onClick.
 *
 * Props: images (string[] URLs), logo (string URL | null), name (business name), and frameClass (Tailwind
 * sizing for the image frame). Prefer an aspect ratio like "aspect-[16/9]" so every card frames its photo
 * identically; gallery photos are standardized to 16:9 at upload, so object-cover fills the frame with no
 * visible crop and no letterbox bars.
 */
export default function BusinessGalleryCarousel({ images = [], logo, name = "", frameClass = "aspect-[16/9]", showLogo = true }) {
  const { t } = useLanguage();
  const [index, setIndex] = useState(0);

  const count = images.length;
  // Guard the index in case the image list is shorter than a stale index.
  const safeIndex = count > 0 ? Math.min(index, count - 1) : 0;

  const prev = (e) => {
    e.stopPropagation();
    setIndex((safeIndex - 1 + count) % count);
  };
  const next = (e) => {
    e.stopPropagation();
    setIndex((safeIndex + 1) % count);
  };
  const goTo = (e, i) => {
    e.stopPropagation();
    setIndex(i);
  };

  return (
    <div className={`group relative w-full ${frameClass} overflow-hidden bg-gradient-to-br from-blue-50 to-indigo-100`}>
      {count > 0 && (
        <img
          src={images[safeIndex]}
          alt={name}
          className="block h-full w-full object-cover object-center"
          referrerPolicy="no-referrer"
        />
      )}

      {count > 1 && (
        <>
          <button
            type="button"
            onClick={prev}
            aria-label={t("gallery.prev")}
            className="absolute left-2 top-1/2 flex h-8 w-8 -translate-y-1/2 items-center justify-center rounded-full bg-white/90 text-slate-800 shadow opacity-0 transition-opacity hover:bg-white group-hover:opacity-100 focus-visible:opacity-100"
          >
            <svg className="h-4 w-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="m15 18-6-6 6-6" /></svg>
          </button>
          <button
            type="button"
            onClick={next}
            aria-label={t("gallery.next")}
            className="absolute right-2 top-1/2 flex h-8 w-8 -translate-y-1/2 items-center justify-center rounded-full bg-white/90 text-slate-800 shadow opacity-0 transition-opacity hover:bg-white group-hover:opacity-100 focus-visible:opacity-100"
          >
            <svg className="h-4 w-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="m9 18 6-6-6-6" /></svg>
          </button>

          <div className="absolute bottom-2 left-1/2 flex -translate-x-1/2 gap-1.5">
            {images.map((_, i) => (
              <button
                key={i}
                type="button"
                onClick={(e) => goTo(e, i)}
                aria-label={t("gallery.photoAlt", { n: i + 1 })}
                className={`h-1.5 rounded-full transition-all ${i === safeIndex ? "w-4 bg-white" : "w-1.5 bg-white/60 hover:bg-white/80"}`}
              />
            ))}
          </div>
        </>
      )}

      {/* Round logo badge (falls back to the business initial when there is no logo). Disabled on the
          search card, where the logo is shown next to the business name instead. */}
      {showLogo && (
        <div className="absolute bottom-2 right-2 h-12 w-12 overflow-hidden rounded-full bg-white shadow-md ring-2 ring-white">
          {logo ? (
            <img src={logo} alt={name} className="h-full w-full object-cover" referrerPolicy="no-referrer" />
          ) : (
            <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-blue-500 to-indigo-600 text-sm font-bold text-white">
              {name?.trim()?.charAt(0)?.toUpperCase() || "?"}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
