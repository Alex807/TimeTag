import { useEffect, useState } from "react";
import { requestPhoneCode, confirmPhoneCode } from "../api/businessApi";
import { useLanguage } from "../context/LanguageContext";

// Mirrors the backend timetag.sms.resend-cooldown-seconds (default 60s).
const RESEND_SECONDS = 60;

/**
 * Blocking popup shown after login to clients/employees whose phone isn't
 * verified yet. Two steps (enter number -> enter code) plus a resend countdown,
 * then a short green success animation before it closes.
 */
export default function PhoneVerificationModal({ accountId, onVerified, onClose }) {
  const { t } = useLanguage();
  const [step, setStep] = useState("phone"); // "phone" | "code" | "done"
  const [phone, setPhone] = useState("");
  const [code, setCode] = useState("");
  const [maskedNumber, setMaskedNumber] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [secondsLeft, setSecondsLeft] = useState(0);

  // Tick the resend countdown down to zero.
  useEffect(() => {
    if (secondsLeft <= 0) return;
    const id = setInterval(() => setSecondsLeft((s) => (s > 0 ? s - 1 : 0)), 1000);
    return () => clearInterval(id);
  }, [secondsLeft]);

  const readError = (err) => {
    const data = err?.response?.data;
    if (data?.validationErrors?.length) return data.validationErrors.join(" ");
    if (data?.message) return data.message;
    return t("phone.genericError");
  };

  const sendCode = async () => {
    setError("");
    setLoading(true);
    try {
      const res = await requestPhoneCode(accountId, phone.trim());
      setMaskedNumber(res.maskedPhoneNumber);
      setStep("code");
      setCode("");
      setSecondsLeft(RESEND_SECONDS);
    } catch (err) {
      setError(readError(err));
    } finally {
      setLoading(false);
    }
  };

  const verifyCode = async (value = code) => {
    if (loading) return; // guard against a double submit (auto-submit racing Enter/click)
    setError("");
    setLoading(true);
    try {
      await confirmPhoneCode(accountId, value.trim());
      setStep("done");
      // Let the green animation play, then close and mark verified.
      setTimeout(() => onVerified(), 1600);
    } catch (err) {
      setError(readError(err));
      setCode(""); // clear so the user can retype and auto-submit again
    } finally {
      setLoading(false);
    }
  };

  const primaryBtn =
    "w-full px-4 py-2 rounded-lg bg-blue-600 text-white font-medium hover:bg-blue-700 transition-colors disabled:opacity-50 disabled:cursor-not-allowed";
  const input =
    "w-full px-3 py-2 rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-blue-400";

  return (
    <div className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50">
      <div className="relative bg-white rounded-xl shadow-2xl border border-slate-200 w-full max-w-sm p-7">
        {onClose && step !== "done" && (
          <button
            type="button"
            onClick={onClose}
            aria-label={t("common.cancel")}
            className="absolute top-3 right-3 text-slate-400 hover:text-slate-700 transition-colors cursor-pointer"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        )}
        {step !== "done" && (
          <>
            <h2 className="text-lg font-semibold text-slate-800">{t("phone.title")}</h2>
            <p className="text-sm text-slate-500 mt-1">
              {step === "phone"
                ? t("phone.subtitlePhone")
                : t("phone.subtitleCode", { number: maskedNumber })}
            </p>
          </>
        )}

        {error && (
          <div className="mt-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">
            {error}
          </div>
        )}

        {step === "phone" && (
          <form
            className="mt-5 flex flex-col gap-3"
            onSubmit={(e) => {
              e.preventDefault();
              sendCode();
            }}
          >
            <input
              type="tel"
              className={input}
              placeholder={t("phone.placeholder")}
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              autoFocus
            />
            <p className="text-xs text-slate-400">{t("phone.hint")}</p>
            <button type="submit" className={primaryBtn} disabled={loading || !phone.trim()}>
              {loading ? t("phone.sending") : t("phone.sendCode")}
            </button>
          </form>
        )}

        {step === "code" && (
          <form
            className="mt-5 flex flex-col gap-3"
            onSubmit={(e) => {
              e.preventDefault();
              verifyCode();
            }}
          >
            <input
              type="text"
              inputMode="numeric"
              maxLength={6}
              className={`${input} tracking-[0.5em] text-center text-lg`}
              placeholder="------"
              value={code}
              onChange={(e) => {
                const next = e.target.value.replace(/\D/g, "").slice(0, 6);
                setCode(next);
                if (next.length === 6) verifyCode(next); // auto-submit once all 6 digits are in
              }}
              autoFocus
            />
            <button type="submit" className={primaryBtn} disabled={loading || code.length < 6}>
              {loading ? t("phone.verifying") : t("phone.verify")}
            </button>

            <div className="flex items-center justify-between text-sm pt-1">
              <button
                type="button"
                className="text-slate-500 hover:text-slate-700"
                onClick={() => {
                  setStep("phone");
                  setError("");
                  setCode("");
                }}
              >
                {t("phone.differentNumber")}
              </button>
              {secondsLeft > 0 ? (
                <span className="text-slate-400">{t("phone.resendIn", { seconds: secondsLeft })}</span>
              ) : (
                <button
                  type="button"
                  className="text-blue-600 hover:text-blue-700 font-medium disabled:opacity-50"
                  onClick={sendCode}
                  disabled={loading}
                >
                  {t("phone.resend")}
                </button>
              )}
            </div>
          </form>
        )}

        {step === "done" && (
          <div className="flex flex-col items-center text-center py-4">
            <div className="success-pop w-16 h-16 rounded-full bg-emerald-500 flex items-center justify-center">
              <svg
                viewBox="0 0 24 24"
                className="w-9 h-9"
                fill="none"
                stroke="white"
                strokeWidth="3"
                strokeLinecap="round"
                strokeLinejoin="round"
              >
                <path className="check-draw" d="M5 13l4 4L19 7" />
              </svg>
            </div>
            <p className="mt-4 text-lg font-semibold text-emerald-700">{t("phone.verified")}</p>
            <p className="text-sm text-slate-500 mt-1">{t("phone.allSet")}</p>
          </div>
        )}
      </div>
    </div>
  );
}
