import { createContext, useCallback, useContext, useMemo, useState } from "react";
import translations from "../i18n/translations.json";

// One combined dictionary: each key maps to an { en, ro } pair (see i18n/translations.json). Keeping both
// languages on the same key makes it impossible to add one without the other. English is the fallback when
// a key has no entry for the active language.
const STORAGE_KEY = "lang";

const LanguageContext = createContext(null);

// First visit: honour a Romanian browser, otherwise default to English. After that the saved choice wins.
function detectInitialLanguage() {
  const saved = localStorage.getItem(STORAGE_KEY);
  if (saved === "en" || saved === "ro") return saved;
  const browser = typeof navigator !== "undefined" ? navigator.language?.toLowerCase() : "";
  return browser?.startsWith("ro") ? "ro" : "en";
}

export function LanguageProvider({ children }) {
  const [language, setLanguageState] = useState(detectInitialLanguage);

  const setLanguage = useCallback((lang) => {
    setLanguageState(lang);
    localStorage.setItem(STORAGE_KEY, lang);
  }, []);

  // Translate a dot-namespaced key against the active dictionary, falling back to English, then to the
  // key itself (so a missing translation is visible but never crashes). `vars` fills {placeholder}s,
  // e.g. t("phone.resendIn", { seconds: 42 }).
  const t = useCallback(
    (key, vars) => {
      const entry = translations[key];
      const template = entry?.[language] ?? entry?.en ?? key;
      if (!vars) return template;
      return template.replace(/\{(\w+)\}/g, (match, name) =>
        vars[name] != null ? String(vars[name]) : match
      );
    },
    [language]
  );

  const value = useMemo(() => ({ language, setLanguage, t }), [language, setLanguage, t]);

  return <LanguageContext.Provider value={value}>{children}</LanguageContext.Provider>;
}

export function useLanguage() {
  const ctx = useContext(LanguageContext);
  if (!ctx) throw new Error("useLanguage must be used within a LanguageProvider");
  return ctx;
}
