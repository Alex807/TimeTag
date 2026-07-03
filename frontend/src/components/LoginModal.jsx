import { GoogleLogin } from "@react-oauth/google";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";

/**
 * Reusable Google sign-in popup. Signs the user in via AuthContext, then calls `onSuccess` so the
 * caller can continue an interrupted action (e.g. proceed into booking). The backdrop and Cancel call
 * `onClose`. Same look as the landing-page sign-in modal.
 */
export default function LoginModal({ onClose, onSuccess }) {
  const { login } = useAuth();
  const { t } = useLanguage();

  const handleSuccess = (credentialResponse) => {
    login(credentialResponse);
    onSuccess?.(credentialResponse);
  };

  const handleError = () => {
    onClose?.();
    alert(t("common.loginFailed"));
  };

  return (
    <div
      className="fixed inset-0 bg-slate-900/40 backdrop-blur-sm flex items-center justify-center p-4"
      style={{ zIndex: 60 }}
      onClick={onClose}
    >
      <div
        className="bg-white rounded-2xl border border-slate-200 shadow-2xl px-10 py-10 flex flex-col items-center gap-5 min-w-72"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center gap-2 mb-1">
          <img src="/logo.svg" alt={t("client.logoAlt")} className="h-7 w-auto" />
          <span className="text-slate-800 font-semibold text-base">TimeTag</span>
        </div>
        <p className="text-slate-500 text-sm">{t("common.signInToContinue")}</p>
        <GoogleLogin onSuccess={handleSuccess} onError={handleError} />
        <button
          onClick={onClose}
          className="text-xs text-slate-400 hover:text-slate-600 transition-colors cursor-pointer"
        >
          {t("common.cancel")}
        </button>
      </div>
    </div>
  );
}
