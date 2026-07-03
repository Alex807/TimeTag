import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";
import LanguageSwitcher from "../components/LanguageSwitcher";
import Avatar from "../components/Avatar";
import DeleteSystemDataModal from "../components/DeleteSystemDataModal";
import { getAdminStats } from "../api/businessApi";

/**
 * The administrator's home: where an ADMIN lands after login (mirrors the employee dashboard flow).
 * A small platform overview (counts) plus a "danger zone" that hard-wipes all app data. Guarded to
 * admins only — the backend also enforces ROLE_ADMIN on every /api/v1/admin/** call.
 */
export default function AdminPage() {
  const navigate = useNavigate();
  const { token, user, account, logout } = useAuth();
  const { t } = useLanguage();

  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [showDelete, setShowDelete] = useState(false);

  const isAdmin = account?.role === "ADMIN";

  // Only signed-in admins; everyone else goes home. `account` is null for a tick while it resolves.
  useEffect(() => {
    if (!token) navigate("/", { replace: true });
    else if (account && account.role !== "ADMIN") navigate("/", { replace: true });
  }, [token, account, navigate]);

  useEffect(() => {
    if (!isAdmin) return;
    let cancelled = false;
    setLoading(true);
    setError("");
    getAdminStats()
      .then((data) => { if (!cancelled) setStats(data); })
      .catch(() => { if (!cancelled) setError("admin.statsError"); })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, [isAdmin]);

  if (!token || (account && !isAdmin)) return null;

  const displayName = (account?.firstName || account?.lastName)
    ? `${account?.firstName ?? ""} ${account?.lastName ?? ""}`.trim()
    : user?.name;

  const cards = stats
    ? [
        {
          label: t("admin.statBusinesses"),
          value: stats.businessesTotal,
          sub: `${stats.businessesActive} ${t("admin.statActive")}`,
        },
        {
          label: t("admin.statUsers"),
          value: stats.usersTotal,
          sub: `${stats.owners} ${t("admin.statOwners")} · ${stats.employees} ${t("admin.statEmployees")} · ${stats.clients} ${t("admin.statClients")}`,
        },
        {
          label: t("admin.statAppointments"),
          value: stats.appointmentsTotal,
          sub: `${stats.appointmentsConfirmed} ${t("status.CONFIRMED")} · ${stats.appointmentsCompleted} ${t("status.COMPLETED")} · ${stats.appointmentsCancelled} ${t("status.CANCELLED")}`,
        },
        { label: t("admin.statServices"), value: stats.servicesTotal, sub: null },
        { label: t("admin.statReviews"), value: stats.reviewsTotal, sub: null },
      ]
    : [];

  return (
    <div className="min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      {/* Top bar */}
      <div className="bg-white/80 backdrop-blur border-b border-blue-200/60">
        <div className="max-w-5xl mx-auto px-6 py-3 flex flex-wrap items-center justify-between gap-3">
          <h1 className="text-lg font-bold text-slate-900 truncate">
            Time<span className="text-blue-600">Tag</span> · {t("admin.title")}
          </h1>
          <div className="flex items-center gap-2">
            <LanguageSwitcher />
            <button type="button" onClick={() => navigate("/account")} aria-label={t("nav.account")} className="rounded-full">
              <Avatar
                imageUrl={account?.imageUrl || user?.picture}
                firstName={account?.firstName}
                lastName={account?.lastName}
                alt={displayName}
                className="h-8 w-8 rounded-full border border-slate-300 text-xs"
              />
            </button>
            <button
              type="button"
              onClick={() => { logout(); navigate("/"); }}
              className="px-3 py-1.5 text-sm rounded-lg text-slate-700 hover:bg-slate-100 transition-colors"
            >
              {t("common.logOut")}
            </button>
          </div>
        </div>
      </div>

      <div className="max-w-5xl mx-auto px-6 py-6">
        <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500 mb-3">{t("admin.overview")}</h2>

        {error && <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t(error)}</div>}
        {loading && <p className="text-slate-600">{t("common.loading")}</p>}

        {!loading && stats && (
          <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-5 gap-4">
            {cards.map((c) => (
              <div key={c.label} className="rounded-2xl bg-white/85 backdrop-blur border border-blue-200/60 shadow-md shadow-blue-950/5 p-4">
                <p className="text-xs font-medium uppercase tracking-wide text-slate-500">{c.label}</p>
                <p className="mt-1 text-3xl font-bold text-slate-900 tabular-nums">{c.value}</p>
                {c.sub && <p className="mt-1 text-xs text-slate-500">{c.sub}</p>}
              </div>
            ))}
          </div>
        )}

        {/* Danger zone */}
        <div className="mt-10 rounded-2xl border border-rose-200 bg-rose-50/60 p-5">
          <h2 className="text-lg font-bold text-rose-800">{t("admin.dangerZone")}</h2>
          <p className="mt-1 text-sm text-rose-700/90">{t("admin.dangerZoneDesc")}</p>
          <button
            type="button"
            onClick={() => setShowDelete(true)}
            className="mt-4 px-4 py-2 bg-rose-600 hover:bg-rose-700 text-white text-sm font-semibold rounded-lg transition-colors"
          >
            {t("admin.deleteSystemData")}
          </button>
        </div>
      </div>

      {showDelete && <DeleteSystemDataModal onClose={() => setShowDelete(false)} />}
    </div>
  );
}
