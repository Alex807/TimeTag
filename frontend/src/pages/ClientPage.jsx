import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { GoogleLogin } from "@react-oauth/google";
import { useAuth } from "../context/AuthContext";

export default function ClientPage() {
  const { token, user, login, logout } = useAuth();
  const navigate = useNavigate();
  const [showLoginModal, setShowLoginModal] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);

  const handleSuccess = (credentialResponse) => {
    login(credentialResponse);
    navigate("/menu");
  };

  const handleError = () => {
    setShowLoginModal(false);
    alert("Login failed. Please try again.");
  };

  return (
    <div className="teams-gradient min-h-screen font-sans">
      <div className="orb3" />
      <div className="orb4" />

      <nav className="px-6 py-2 flex items-center justify-between border-b border-white/10" style={{ background: "rgba(30,28,55,0.30)", isolation: "isolate", zIndex: 10, position: "relative" }}>
        <div className="flex items-center gap-3">
          <img
            src="/logo.svg"
            alt="TimeTag logo"
            className="h-10 w-auto"
            style={{ transform: "translateZ(0)", willChange: "transform" }}
          />
          <span className="text-white font-semibold text-lg tracking-tight drop-shadow">TimeTag</span>
        </div>
        <div className="flex items-center gap-3">
          {token ? (
            <>
              <button
                onClick={() => navigate("/menu")}
                className="px-4 py-1.5 rounded-md bg-white/20 border border-white/25 text-white text-sm font-medium hover:bg-white/30 transition-colors cursor-pointer"
              >
                For business
              </button>

              <div className="relative">
                <div className="flex items-center gap-2">
                  {user?.picture && (
                    <img
                      src={user.picture}
                      alt={user.name || "Profile"}
                      referrerPolicy="no-referrer"
                      className="h-8 w-8 rounded-full border border-white/30 object-cover"
                    />
                  )}
                  <button
                    onClick={() => setMenuOpen((open) => !open)}
                    aria-label="Open account menu"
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
                        {user?.picture && (
                          <img
                            src={user.picture}
                            alt={user.name || "Profile"}
                            referrerPolicy="no-referrer"
                            className="h-10 w-10 rounded-full border border-white/30 object-cover"
                          />
                        )}
                        <div className="min-w-0">
                          <p className="text-white text-sm font-medium truncate">{user?.name}</p>
                          <p className="text-white/60 text-xs truncate">{user?.email}</p>
                        </div>
                      </div>
                      <button
                        onClick={() => {
                          setMenuOpen(false);
                          navigate("/appointments");
                        }}
                        className="w-full text-left px-4 py-2.5 text-sm text-white hover:bg-white/10 transition-colors cursor-pointer"
                      >
                        My appointments
                      </button>
                      <button
                        onClick={() => {
                          setMenuOpen(false);
                          logout();
                        }}
                        className="w-full text-left px-4 py-2.5 text-sm text-white hover:bg-white/10 transition-colors cursor-pointer"
                      >
                        Log out
                      </button>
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
                Log In
              </button>
              <button
                onClick={() => navigate("/business")}
                className="px-4 py-1.5 rounded-md bg-white/20 border border-white/25 text-white text-sm font-medium hover:bg-white/30 transition-colors cursor-pointer"
              >
                For business
              </button>
            </>
          )}
        </div>
      </nav>

      <main className="max-w-3xl mx-auto px-6 pt-10 pb-6">
        <div className="mb-12">
          <h1 className="text-5xl md:text-6xl font-bold text-white leading-[1.05] drop-shadow">
            <span className="brand-shine brand-word-time">Time</span> your day,<br />
            <span className="brand-shine brand-word-tag">Tag</span> the spot.
          </h1>
          <p className="mt-3 text-white/70 text-base font-normal">
            Find the service. Tag the spot. Free up your day.
          </p>
        </div>

        <div className="bg-white/10 backdrop-blur-md border border-white/20 rounded-lg shadow-lg overflow-hidden">
          <div className="flex items-stretch divide-x divide-white/15">
            <div className="flex items-center gap-2 px-5 py-4 flex-1 hover:bg-white/10 transition-colors cursor-pointer">
              <svg className="w-4 h-4 text-white/60 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M7 7h.01M7 3h5c.512 0 1.024.195 1.414.586l7 7a2 2 0 010 2.828l-7 7a2 2 0 01-2.828 0l-7-7A2 2 0 013 12V7a4 4 0 014-4z" />
              </svg>
              <span className="text-white/80 text-sm select-none">All treatments</span>
            </div>

            <div className="flex items-center gap-2 px-5 py-4 flex-1 hover:bg-white/10 transition-colors cursor-pointer">
              <svg className="w-4 h-4 text-white/60 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M12 2C8.686 2 6 4.686 6 8c0 4.5 6 12 6 12s6-7.5 6-12c0-3.314-2.686-6-6-6zm0 8a2 2 0 110-4 2 2 0 010 4z" />
              </svg>
              <span className="text-white/80 text-sm select-none">Current location</span>
            </div>

            <div className="flex items-center gap-2 px-5 py-4 flex-1 hover:bg-white/10 transition-colors cursor-pointer">
              <svg className="w-4 h-4 text-white/60 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
              </svg>
              <span className="text-white/80 text-sm select-none">Any time</span>
            </div>

            <div className="flex items-center px-4 py-3">
              <button
                onClick={() => (token ? navigate("/search") : setShowLoginModal(true))}
                className="bg-white text-[#464775] px-5 py-2 rounded-md text-sm font-semibold hover:bg-white/90 transition-colors cursor-pointer"
              >
                Search
              </button>
            </div>
          </div>
        </div>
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
                alt="TimeTag logo"
                className="h-7 w-auto"
              />
              <span className="text-white font-semibold text-base">TimeTag</span>
            </div>
            <p className="text-white/70 text-sm">Sign in to continue</p>
            <GoogleLogin onSuccess={handleSuccess} onError={handleError} />
            <button
              onClick={() => setShowLoginModal(false)}
              className="text-xs text-white/50 hover:text-white/80 transition-colors cursor-pointer"
            >
              Cancel
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
