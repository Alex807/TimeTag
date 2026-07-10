import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { GoogleLogin } from "@react-oauth/google";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";
import SearchBar from "../components/SearchBar";
import RecentSearches from "../components/RecentSearches";
import LanguageSwitcher from "../components/LanguageSwitcher";
import DeleteSystemDataModal from "../components/DeleteSystemDataModal";
import Avatar from "../components/Avatar";
import { recordSearch } from "../utils/searchHistory";

export default function ClientPage() {
  const { token, user, account, login, logout } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();
  const [showLoginModal, setShowLoginModal] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [showDeleteModal, setShowDeleteModal] = useState(false);

  // Employees have their own dashboard as their home; send them there from the client landing.
  useEffect(() => {
    if (account?.role === "EMPLOYEE") navigate("/employee", { replace: true });
  }, [account?.role, navigate]);

  // Prefer the edited profile name/avatar; fall back to the Google identity.
  const displayName = (account?.firstName || account?.lastName)
    ? `${account?.firstName ?? ""} ${account?.lastName ?? ""}`.trim()
    : user?.name;

  const handleSuccess = (credentialResponse) => {
    login(credentialResponse);
    setShowLoginModal(false);
    navigate("/");
  };

  const handleError = () => {
    setShowLoginModal(false);
    alert(t("common.loginFailed"));
  };

  // Anonymous search: carry the criteria in the query string to the results page.
  const handleSearch = (criteria) => {
    recordSearch(criteria);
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

      <nav
        className="nav-glass px-6 py-2.5 flex items-center justify-between"
        style={{ position: "relative", zIndex: 20 }}
      >
        <div className="flex items-center gap-2.5">
          <img src="/logo.svg" alt={t("client.logoAlt")} className="h-9 w-auto" />
          <span className="text-slate-800 font-semibold text-lg tracking-tight">TimeTag</span>
        </div>
        <div className="flex items-center gap-3">
          <LanguageSwitcher />
          {token ? (
            <>
              <button
                onClick={() => navigate(account?.role === "OWNER" ? "/owner" : "/business")}
                className="btn-indigo px-4 py-1.5 rounded-lg text-sm font-medium cursor-pointer"
              >
                {t("common.forBusiness")}
              </button>

              <div className="relative">
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => navigate("/account")}
                    aria-label={t("account.title")}
                    className="rounded-full focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-400 cursor-pointer"
                  >
                    <Avatar
                      imageUrl={account?.imageUrl || user?.picture}
                      firstName={account?.firstName}
                      lastName={account?.lastName}
                      alt={user?.name}
                      className="h-8 w-8 rounded-full border border-slate-300 text-xs"
                    />
                  </button>
                  <button
                    onClick={() => setMenuOpen((open) => !open)}
                    aria-label={t("nav.openAccountMenu")}
                    aria-expanded={menuOpen}
                    className="p-1.5 rounded-lg border border-slate-300 text-slate-600 hover:bg-slate-100 transition-colors cursor-pointer"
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
                    <div className="absolute right-0 mt-2 w-60 rounded-xl border border-slate-200 bg-white shadow-xl z-50 overflow-hidden">
                      <div className="flex items-center gap-3 px-4 py-3 border-b border-slate-100">
                        <Avatar
                          imageUrl={account?.imageUrl || user?.picture}
                          firstName={account?.firstName}
                          lastName={account?.lastName}
                          alt={user?.name}
                          className="h-10 w-10 rounded-full border border-slate-300 text-sm"
                        />
                        <div className="min-w-0">
                          <p className="text-slate-800 text-sm font-medium truncate">{displayName}</p>
                          <p className="text-slate-500 text-xs truncate">{user?.email}</p>
                          {account?.role && (
                            <span className="inline-block mt-1 px-2 py-0.5 rounded-full text-[10px] font-semibold bg-indigo-50 text-indigo-700 border border-indigo-100">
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
                        className="w-full text-left px-4 py-2.5 text-sm text-slate-700 hover:bg-slate-50 transition-colors cursor-pointer"
                      >
                        {t("nav.myAppointments")}
                      </button>
                      <button
                        onClick={() => {
                          setMenuOpen(false);
                          logout();
                        }}
                        className="w-full text-left px-4 py-2.5 text-sm text-slate-700 hover:bg-slate-50 transition-colors cursor-pointer"
                      >
                        {t("common.logOut")}
                      </button>
                      {account?.role === "ADMIN" && (
                        <button
                          onClick={() => {
                            setMenuOpen(false);
                            setShowDeleteModal(true);
                          }}
                          className="w-full text-left px-4 py-2.5 text-sm font-medium text-rose-600 hover:bg-rose-50 border-t border-slate-100 transition-colors cursor-pointer"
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
                className="px-4 py-1.5 rounded-lg border border-slate-300 text-slate-700 text-sm font-medium hover:bg-slate-100 transition-colors cursor-pointer"
              >
                {t("common.logIn")}
              </button>
              <button
                onClick={() => navigate("/business")}
                className="btn-indigo px-4 py-1.5 rounded-lg text-sm font-medium cursor-pointer"
              >
                {t("common.forBusiness")}
              </button>
            </>
          )}
        </div>
      </nav>

      <main className="max-w-[52.8rem] mx-auto px-6 pt-16 pb-12">
        <div className="text-center mb-10">
          <h1 className="text-5xl md:text-6xl font-bold leading-[1.05] text-[#211d52]">
            <span className="brand-shine-indigo">Time</span>{t("client.heroSuffix1")}<br />
            <span className="brand-shine-indigo">Tag</span>{t("client.heroSuffix2")}
          </h1>
          <p className="mt-4 text-slate-600 text-base md:text-lg font-normal">
            {t("client.subtitle")}
          </p>
        </div>

        <SearchBar onSubmit={handleSearch} />
        <RecentSearches onSelect={handleSearch} />
      </main>

      {showLoginModal && (
        <div
          className="fixed inset-0 bg-slate-900/40 backdrop-blur-sm flex items-center justify-center p-4"
          style={{ zIndex: 60 }}
          onClick={() => setShowLoginModal(false)}
        >
          <div
            className="bg-white rounded-2xl border border-slate-200 shadow-2xl px-10 py-10 flex flex-col items-center gap-5 min-w-72"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center gap-2 mb-1">
              <img
                src="/logo.svg"
                alt={t("client.logoAlt")}
                className="h-7 w-auto"
              />
              <span className="text-slate-800 font-semibold text-base">TimeTag</span>
            </div>
            <p className="text-slate-500 text-sm">{t("common.signInToContinue")}</p>
            <GoogleLogin onSuccess={handleSuccess} onError={handleError} />
            <button
              onClick={() => setShowLoginModal(false)}
              className="text-xs text-slate-400 hover:text-slate-600 transition-colors cursor-pointer"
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
