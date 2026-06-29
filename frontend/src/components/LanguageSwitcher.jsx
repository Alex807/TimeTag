import { useLanguage } from "../context/LanguageContext";

const LANGS = [
  { code: "en", short: "EN" },
  { code: "ro", short: "RO" },
];

/**
 * Small EN | RO segmented toggle for the interface language. `variant="onDark"` styles it for the
 * dark glass nav (white text); the default suits light backgrounds. The choice is persisted by the
 * LanguageContext, so it sticks across pages and reloads.
 */
export default function LanguageSwitcher({ variant = "onLight" }) {
  const { language, setLanguage, t } = useLanguage();
  const onDark = variant === "onDark";

  return (
    <div
      role="group"
      aria-label={t("lang.label")}
      className={`inline-flex items-center rounded-md border overflow-hidden text-xs font-semibold ${
        onDark ? "border-white/30" : "border-slate-300"
      }`}
    >
      {LANGS.map((l) => {
        const active = language === l.code;
        return (
          <button
            key={l.code}
            type="button"
            onClick={() => setLanguage(l.code)}
            aria-pressed={active}
            className={`px-2.5 py-1 transition-colors cursor-pointer ${
              active
                ? onDark
                  ? "bg-white/25 text-white"
                  : "bg-slate-900 text-white"
                : onDark
                  ? "text-white/70 hover:bg-white/10"
                  : "text-slate-600 hover:bg-slate-100"
            }`}
          >
            {l.short}
          </button>
        );
      })}
    </div>
  );
}
