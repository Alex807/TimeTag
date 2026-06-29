import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { GoogleLogin } from "@react-oauth/google";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";
import SearchBar from "../components/SearchBar";
import LanguageSwitcher from "../components/LanguageSwitcher";
import DeleteSystemDataModal from "../components/DeleteSystemDataModal";
import Avatar from "../components/Avatar";

export default function ClientPage() {
  const { token, user, account, login, logout } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();
  const [showLoginModal, setShowLoginModal] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [showDeleteModal, setShowDeleteModal] = useState(false);

  // Prefer the edited profile name/avatar; fall back to the Google identity.
  const displayName = (account?.firstName || account?.lastName)
    ? `${account?.firstName ?? ""} ${account?.lastName ?? ""}`.trim()
    : user?.name;

  const handleSuccess = (credentialResponse) => {
    login(credentialResponse);
    navigate("/menu");
  };

  const handleError = () => {
    setShowLoginModal(false);
    alert(t("common.loginFailed"));
  };

  // Anonymous search: carry the criteria in the query string to the results page.
  const handleSearch = (criteria) => {
    const params = new URLSearchParams();
    Object.entries(criteria).forEach(([key, value]) => {
      if (value) params.set(key, value);
    });
    const qs = params.toString();
    navigate(qs ? `/search?${qs}` : "/search");
  };

  return (
    <div className="teams-gradient min-h-screen font-sans">
      <div className="orb3" />
      <div className="orb4" />

      <nav className="px-6 py-2 flex items-center justify-between border-b border-white/10" style={{ background: "rgba(30,28,55,0.30)", isolation: "isolate", zIndex: 10, position: "relative" }}>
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
          <LanguageSwitcher variant="onDark" />
          {token ? (
            <>
              <button
                onClick={() => navigate("/menu")}
                className="px-4 py-1.5 rounded-md bg-white/20 border border-white/25 text-white text-sm font-medium hover:bg-white/30 transition-colors cursor-pointer"
              >
                {t("common.forBusiness")}
              </button>

              <div className="relative">
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => navigate("/account")}
                    aria-label={t("account.title")}
                    className="rounded-full focus:outline-none cursor-pointer"
                  >
                    <Avatar
                      imageUrl={account?.imageUrl || user?.picture}
                      firstName={account?.firstName}
                      lastName={account?.lastName}
                      alt={user?.name}
                      className="h-8 w-8 rounded-full border border-white/30 text-xs"
                    />
                  </button>
                  <button
                    onClick={() => setMenuOpen((open) => !open)}
                    aria-label={t("nav.openAccountMenu")}
                    aria-expanded={menuOpen}
                    className="p-1.5 rounded-md border border-white/30 text-white hover:bg-white/15 transition-colors cursor-pointer"
                  >
                    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6h16M4 12h16M4 18h16" />
                    </svg>
                  </button>
                </div>

                {menuOpen && (
                  <>
                    {/* Click-away catcher closes the menu when clicking elsewhere. */}
                    <div className="fixed inset-0 z-40" onClick={() => setMenuOpen(false)} />
                    <div
                      className="absolute right-0 mt-2 w-60 rounded-lg border border-white/15 shadow-2xl z-50 overflow-hidden"
                      style={{ background: "rgba(30,28,55,0.95)", backdropFilter: "blur(12px)" }}
                    >
                      <div className="flex items-center gap-3 px-4 py-3 border-b border-white/10">
                        <Avatar
                          imageUrl={account?.imageUrl || user?.picture}
                          firstName={account?.firstName}
                          lastName={account?.lastName}
                          alt={user?.name}
                          className="h-10 w-10 rounded-full border border-white/30 text-sm"
                        />
                        <div className="min-w-0">
                          <p className="text-white text-sm font-medium truncate">{displayName}</p>
                          <p className="text-white/60 text-xs truncate">{user?.email}</p>
                          {account?.role && (
                            <span className="inline-block mt-1 px-2 py-0.5 rounded-full text-[10px] font-semibold bg-white/15 text-blue-200 border border-white/15">
                              {t(`role.${account.role.toLowerCase()}`)}
                            </span>
                          )}
                        </div>
                      </div>
                      <button
                        onClick={() => {
                          setMenuOpen(false);
                          navigate("/appointments");
                        }}
                        className="w-full text-left px-4 py-2.5 text-sm text-white hover:bg-white/10 transition-colors cursor-pointer"
                      >
                        {t("nav.myAppointments")}
                      </button>
                      <button
                        onClick={() => {
                          setMenuOpen(false);
                          logout();
                        }}
                        className="w-full text-left px-4 py-2.5 text-sm text-white hover:bg-white/10 transition-colors cursor-pointer"
                      >
                        {t("common.logOut")}
                      </button>
                      {account?.role === "ADMIN" && (
                        <button
                          onClick={() => {
                            setMenuOpen(false);
                            setShowDeleteModal(true);
                          }}
                          className="w-full text-left px-4 py-2.5 text-sm font-medium text-rose-300 hover:bg-rose-500/20 border-t border-white/10 transition-colors cursor-pointer"
                        >
                          {t("admin.deleteSystemData")}
                        </button>
                      )}
                    </div>
                  </>
                )}
              </div>
            </>
          ) : (
            <>
              <button
                onClick={() => setShowLoginModal(true)}
                className="px-4 py-1.5 rounded-md border border-white/30 text-white text-sm font-medium hover:bg-white/15 transition-colors cursor-pointer"
              >
                {t("common.logIn")}
              </button>
              <button
                onClick={() => navigate("/business")}
                className="px-4 py-1.5 rounded-md bg-white/20 border border-white/25 text-white text-sm font-medium hover:bg-white/30 transition-colors cursor-pointer"
              >
                {t("common.forBusiness")}
              </button>
            </>
          )}
        </div>
      </nav>

      <main className="max-w-[52.8rem] mx-auto px-6 pt-10 pb-6">
        <div className="mb-12">
          <h1 className="text-5xl md:text-6xl font-bold text-white leading-[1.05] drop-shadow">
            <span className="brand-shine brand-word-time">Time</span>{t("client.heroSuffix1")}<br />
            <span className="brand-shine brand-word-tag">Tag</span>{t("client.heroSuffix2")}
          </h1>
          <p className="mt-3 text-white/70 text-base font-normal">
            {t("client.subtitle")}
          </p>
        </div>

        <SearchBar onSubmit={handleSearch} />
      </main>

      {showLoginModal && (
        <div
          className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50"
          onClick={() => setShowLoginModal(false)}
        >
          <div
            className="bg-white/10 backdrop-blur-xl rounded-lg border border-white/20 shadow-2xl px-10 py-10 flex flex-col items-center gap-5 min-w-72"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center gap-2 mb-1">
              <img
                src="/logo.svg"
                alt={t("client.logoAlt")}
                className="h-7 w-auto"
              />
              <span className="text-white font-semibold text-base">TimeTag</span>
            </div>
            <p className="text-white/70 text-sm">{t("common.signInToContinue")}</p>
            <GoogleLogin onSuccess={handleSuccess} onError={handleError} />
            <button
              onClick={() => setShowLoginModal(false)}
              className="text-xs text-white/50 hover:text-white/80 transition-colors cursor-pointer"
            >
              {t("common.cancel")}
            </button>
          </div>
        </div>
      )}
      {showDeleteModal && <DeleteSystemDataModal onClose={() => setShowDeleteModal(false)} />}
    </div>
  );
}
