import { useState } from "react";
import { deleteSystemData } from "../api/businessApi";
import { useLanguage } from "../context/LanguageContext";

// Compare the typed phrase ignoring diacritics, so the (Romanian) phrase can be entered with or
// without them — e.g. "șterge toate datele aplicației" and "sterge toate datele aplicatiei" both pass.
const stripDiacritics = (s) => s.normalize("NFD").replace(/\p{Diacritic}/gu, "");

/**
 * Admin-only destructive confirmation: lists the consequences, requires the admin to type the exact
 * (localized) confirmation phrase, then wipes all system data and hard-reloads to the client page for
 * a clean fresh state. Non-dismissable while the wipe is in flight.
 */
export default function DeleteSystemDataModal({ onClose }) {
  const { t } = useLanguage();
  const [typed, setTyped] = useState("");
  const [status, setStatus] = useState("warn"); // "warn" | "processing" | "done" | "error"

  const phrase = t("admin.confirmPhrase");
  const canDelete = stripDiacritics(typed.trim()) === stripDiacritics(phrase);
  const busy = status === "processing" || status === "done";

  const handleDelete = async () => {
    if (!canDelete || busy) return;
    setStatus("processing");
    try {
      await deleteSystemData();
      setStatus("done");
      // Full reload to the client page: cleanest reset. The admin stays signed in (Google token is
      // still valid; their account is recreated as ADMIN from the config list on the next resolve).
      setTimeout(() => window.location.assign("/"), 1200);
    } catch {
      setStatus("error");
    }
  };

  return (
    <div
      className="fixed inset-0 bg-black/50 backdrop-blur-sm flex items-center justify-center z-50 p-4"
      onClick={busy ? undefined : onClose}
    >
      <div className="bg-white rounded-2xl shadow-2xl border border-rose-200 w-full max-w-md p-6" onClick={(e) => e.stopPropagation()}>
        {status === "done" ? (
          <div className="flex flex-col items-center text-center py-4">
            <div className="success-pop w-16 h-16 rounded-full bg-emerald-500 flex items-center justify-center">
              <svg viewBox="0 0 24 24" className="w-9 h-9" fill="none" stroke="white" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round">
                <path className="check-draw" d="M5 13l4 4L19 7" />
              </svg>
            </div>
            <p className="mt-4 text-lg font-semibold text-emerald-700">{t("admin.success")}</p>
          </div>
        ) : status === "processing" ? (
          <div className="flex flex-col items-center text-center py-8">
            <div className="w-12 h-12 rounded-full border-4 border-rose-200 border-t-rose-600 animate-spin" />
            <p className="mt-4 text-sm font-medium text-slate-700">{t("admin.deleting")}</p>
          </div>
        ) : (
          <>
            <div className="flex items-center gap-2">
              <svg className="w-6 h-6 text-rose-600 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M12 9v3.75m-9.303 3.376c-.866 1.5.217 3.374 1.948 3.374h14.71c1.73 0 2.813-1.874 1.948-3.374L13.949 3.378c-.866-1.5-3.032-1.5-3.898 0L2.697 16.126zM12 15.75h.007v.008H12v-.008z" />
              </svg>
              <h3 className="text-lg font-bold text-slate-900">{t("admin.confirmTitle")}</h3>
            </div>

            <p className="text-sm text-slate-600 mt-3">{t("admin.warningLead")}</p>
            <ul className="mt-2 text-sm text-slate-600 list-disc list-inside space-y-1">
              <li>{t("admin.bullet1")}</li>
              <li>{t("admin.bullet2")}</li>
              <li>{t("admin.bullet3")}</li>
              <li>{t("admin.bullet4")}</li>
            </ul>

            {status === "error" && (
              <div className="mt-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t("admin.error")}</div>
            )}

            <label className="block text-sm font-medium text-slate-700 mt-4 mb-2">{t("admin.typeToConfirm", { phrase })}</label>
            <input
              type="text"
              value={typed}
              onChange={(e) => setTyped(e.target.value)}
              onPaste={(e) => e.preventDefault()} // force the admin to type it by hand
              onDrop={(e) => e.preventDefault()}
              onKeyDown={(e) => {
                if (e.key === "Enter" && canDelete) handleDelete();
              }}
              placeholder={phrase}
              autoFocus
              className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-rose-400"
            />

            <div className="mt-5 flex gap-2">
              <button
                type="button"
                onClick={onClose}
                className="flex-1 py-2 px-4 border border-slate-300 text-slate-700 rounded-lg text-sm hover:bg-slate-50 transition-colors"
              >
                {t("common.cancel")}
              </button>
              <button
                type="button"
                onClick={handleDelete}
                disabled={!canDelete}
                className="flex-1 py-2 px-4 bg-rose-600 hover:bg-rose-700 text-white text-sm font-semibold rounded-lg transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
              >
                {t("admin.deleteButton")}
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
