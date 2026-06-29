import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { GoogleLogin } from "@react-oauth/google";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";

export default function BusinessPage() {
  const { token, login } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();
  const [showLoginModal, setShowLoginModal] = useState(false);

  const goToRegister = () => {
    navigate("/menu?view=register");
  };

  const handleRegisterClick = () => {
    if (token) {
      goToRegister();
      return;
    }
    setShowLoginModal(true);
  };

  const handleSuccess = (credentialResponse) => {
    login(credentialResponse);
    setShowLoginModal(false);
    goToRegister();
  };

  const handleError = () => {
    setShowLoginModal(false);
    alert(t("common.loginFailed"));
  };

  return (
    <div className="business-gradient min-h-screen font-sans">
      <div className="office-orb1" />
      <div className="office-orb2" />

      <nav className="px-6 py-2 flex items-center justify-between border-b border-white/15" style={{ background: "rgba(20,40,86,0.32)", isolation: "isolate", zIndex: 10, position: "relative" }}>
        <div className="flex items-center gap-3">
          <img
            src="/logo.svg"
            alt={t("client.logoAlt")}
            className="h-10 w-auto"
            style={{ transform: "translateZ(0)", willChange: "transform" }}
          />
          <span className="text-white font-semibold text-lg tracking-tight drop-shadow">TimeTag</span>
        </div>
        <div className="flex items-center gap-3">
          <button
            onClick={() => navigate("/")}
            className="px-4 py-1.5 rounded-md border border-white/30 text-white text-sm font-medium hover:bg-white/15 transition-colors cursor-pointer"
          >
            {t("loginPage.forClient")}
          </button>
        </div>
      </nav>

      <main className="max-w-4xl mx-auto px-6 pt-16 pb-10">
        <section className="office-card rounded-2xl border border-white/25 p-8 md:p-12 shadow-2xl">
          <p className="text-4xl md:text-5xl font-bold text-white leading-[1.12] drop-shadow">
            {t("loginPage.hero")}
          </p>

          <div className="mt-10 flex justify-start">
            <button
              onClick={handleRegisterClick}
              className="px-8 py-3 rounded-md bg-[#1f57d6] border border-[#7fb0ff66] text-white text-base font-semibold hover:bg-[#2c66e8] transition-colors cursor-pointer shadow-lg"
            >
              {t("loginPage.registerBusiness")}
            </button>
          </div>
        </section>
      </main>

      {showLoginModal && (
        <div
          className="fixed inset-0 bg-black/45 backdrop-blur-sm flex items-center justify-center z-50"
          onClick={() => setShowLoginModal(false)}
        >
          <div
            className="office-card rounded-xl border border-white/25 shadow-2xl px-10 py-10 flex flex-col items-center gap-5 min-w-72"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center gap-2 mb-1">
              <img src="/logo.svg" alt={t("client.logoAlt")} className="h-7 w-auto" />
              <span className="text-white font-semibold text-base">TimeTag</span>
            </div>
            <p className="text-white/80 text-sm">{t("loginPage.signInToRegister")}</p>
            <GoogleLogin onSuccess={handleSuccess} onError={handleError} />
            <button
              onClick={() => setShowLoginModal(false)}
              className="text-xs text-white/60 hover:text-white/90 transition-colors cursor-pointer"
            >
              {t("common.cancel")}
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
