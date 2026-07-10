import { useEffect, useState } from "react";
import { useNavigate, useParams, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";
import LanguageSwitcher from "../components/LanguageSwitcher";
import RegisterBusinessForm from "../components/RegisterBusinessForm";
import BusinessList from "../components/BusinessList";
import EditBusinessForm from "../components/EditBusinessForm";
import ManageServicesForm from "../components/ManageServicesForm";
import ManageEmployeesForm from "../components/ManageEmployeesForm";
import EmployeeScheduleForm from "../components/EmployeeScheduleForm";
import OwnerCalendar from "../components/OwnerCalendar";
import ManageReviewsForm from "../components/ManageReviewsForm";
import PhoneVerificationModal from "../components/PhoneVerificationModal";
import Avatar from "../components/Avatar";

const iconProps = {
  className: "w-5 h-5 shrink-0",
  viewBox: "0 0 24 24",
  fill: "none",
  stroke: "currentColor",
  strokeWidth: 1.8,
  strokeLinecap: "round",
  strokeLinejoin: "round",
};

// Owner-workspace sections. Each is its own route (/owner/<key>) so the browser back/forward buttons
// move between sections. "edit" is reached from the businesses list (not a sidebar item).
const SECTIONS = [
  {
    key: "register",
    labelKey: "menu.registerBusiness",
    icon: (
      <svg {...iconProps}><rect x="3" y="3" width="18" height="18" rx="4" /><path d="M12 8v8M8 12h8" /></svg>
    ),
  },
  {
    key: "businesses",
    labelKey: "menu.myBusinesses",
    icon: (
      <svg {...iconProps}><path d="M3 21h18" /><path d="M5 21V7l7-4 7 4v14" /><path d="M9 21v-5h6v5" /></svg>
    ),
  },
  {
    key: "services",
    labelKey: "menu.manageServices",
    icon: (
      <svg {...iconProps}><path d="M8 6h13M8 12h13M8 18h13" /><path d="M3 6h.01M3 12h.01M3 18h.01" /></svg>
    ),
  },
  {
    key: "employees",
    labelKey: "menu.manageEmployees",
    icon: (
      <svg {...iconProps}><path d="M17 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" /><circle cx="9" cy="7" r="4" /><path d="M22 21v-2a4 4 0 0 0-3-3.87" /><path d="M16 3.13a4 4 0 0 1 0 7.75" /></svg>
    ),
  },
  {
    key: "schedule",
    labelKey: "menu.workingHours",
    icon: (
      <svg {...iconProps}><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></svg>
    ),
  },
  {
    key: "calendar",
    labelKey: "menu.calendar",
    icon: (
      <svg {...iconProps}><rect x="3" y="4" width="18" height="18" rx="2" /><path d="M16 2v4M8 2v4M3 10h18" /></svg>
    ),
  },
  {
    key: "reviews",
    labelKey: "menu.reviews",
    icon: (
      <svg {...iconProps}><path d="M12 3l2.7 5.5 6 .9-4.3 4.2 1 6L12 17.8 6.6 19.6l1-6L3.3 9.4l6-.9z" /></svg>
    ),
  },
];

export default function OwnerPage() {
  const { user, token, account, logout, markPhoneVerified } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();
  const location = useLocation();
  const { section } = useParams();
  const [selectedBusiness, setSelectedBusiness] = useState(null);

  useEffect(() => {
    if (!token) navigate("/");
  }, [token, navigate]);

  // The owner workspace isn't for employees, admins, or clients — send each to their own home.
  // A client keeps only the register section: that's how a client creates a first business and
  // becomes an owner; every other section bounces them to the simple business page.
  useEffect(() => {
    if (account?.role === "EMPLOYEE") navigate("/employee", { replace: true });
    else if (account?.role === "ADMIN") navigate("/admin", { replace: true });
    else if (account?.role === "CLIENT" && section !== "register") navigate("/business", { replace: true });
  }, [account?.role, section, navigate]);

  // Editing needs a business picked from the list; a direct hit on /owner/edit falls back to the list.
  useEffect(() => {
    if (section === "edit" && !selectedBusiness) navigate("/owner/businesses", { replace: true });
  }, [section, selectedBusiness, navigate]);

  const handleLogout = () => {
    logout();
    navigate("/");
  };

  if (!token) return null;

  // Clients and employees must verify a phone; owners come back phoneRequired=false.
  const needsPhoneVerification = account?.phoneRequired && !account.phoneVerified;
  const isActive = (key) => section === key || (key === "businesses" && section === "edit");

  return (
    <div className="flex min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      {/* Sidebar */}
      <aside className="w-64 bg-slate-950/95 border-r border-blue-200/30 p-4 flex flex-col shadow-2xl shadow-slate-900/10">
        <button type="button" onClick={() => navigate("/")} className="text-left mb-6">
          <h2 className="text-xl font-bold text-white tracking-tight">
            Time<span className="text-blue-300">Tag</span>
          </h2>
          <p className="text-xs text-slate-300 mt-1">{t("menu.ownerWorkspace")}</p>
        </button>
        <nav className="flex flex-col gap-2">
          {SECTIONS.map((s) => (
            <button
              key={s.key}
              onClick={() => navigate(`/owner/${s.key}`)}
              className={`flex items-center gap-3 text-left px-4 py-2 rounded-lg font-medium transition-colors border ${
                isActive(s.key)
                  ? "bg-blue-500/20 text-white border-blue-300/30"
                  : "bg-white/5 hover:bg-white/10 text-slate-100 hover:text-white border-transparent hover:border-blue-300/20"
              }`}
            >
              <span className={isActive(s.key) ? "text-blue-200" : "text-blue-300/70"}>{s.icon}</span>
              {t(s.labelKey)}
            </button>
          ))}
        </nav>
      </aside>

      {/* Main content */}
      <div className="flex-1 flex flex-col">
        {/* Top bar */}
        <header className="flex items-center justify-end gap-3 px-6 py-3 bg-white/80 backdrop-blur border-b border-blue-200/50 shadow-sm">
          <LanguageSwitcher />
          {user && (
            <>
              <button type="button" onClick={() => navigate("/account")} aria-label={t("account.title")} className="cursor-pointer rounded-full">
                <Avatar
                  imageUrl={account?.imageUrl || user.picture}
                  firstName={account?.firstName}
                  lastName={account?.lastName}
                  alt={user.name}
                  className="w-8 h-8 rounded-full"
                />
              </button>
              <span className="text-sm text-slate-700 font-medium">
                {(account?.firstName || account?.lastName) ? `${account?.firstName ?? ""} ${account?.lastName ?? ""}`.trim() : user.name}
              </span>
            </>
          )}
          <button
            onClick={() => navigate("/")}
            className="ml-2 px-3 py-1 text-sm border border-slate-300 text-slate-700 hover:bg-slate-100 rounded-md transition-colors"
          >
            {t("menu.forClient")}
          </button>
          <button
            onClick={handleLogout}
            className="px-3 py-1 text-sm bg-slate-900 text-white hover:bg-slate-700 rounded-md transition-colors"
          >
            {t("common.logOut")}
          </button>
        </header>

        {/* Content area — driven by the URL section */}
        <main className="flex-1 p-6">
          {section === "businesses" && location.state?.flashMessage && (
            <div className="mb-4 p-3 bg-emerald-50 text-emerald-800 border border-emerald-200 rounded-lg text-sm shadow-sm">
              {location.state.flashMessage}
            </div>
          )}
          {section === "register" && <RegisterBusinessForm />}
          {section === "businesses" && (
            <BusinessList
              ownerEmail={user.email}
              onSelectBusiness={(business) => {
                setSelectedBusiness(business);
                navigate("/owner/edit");
              }}
              onDeleteSuccess={() => {
                setSelectedBusiness(null);
                navigate("/owner/businesses");
              }}
            />
          )}
          {section === "edit" && selectedBusiness && (
            <EditBusinessForm
              business={selectedBusiness}
              onSuccess={(updated) => setSelectedBusiness(updated)}
            />
          )}
          {section === "services" && <ManageServicesForm ownerEmail={user.email} />}
          {section === "employees" && <ManageEmployeesForm ownerEmail={user.email} />}
          {section === "schedule" && <EmployeeScheduleForm ownerEmail={user.email} />}
          {section === "calendar" && <OwnerCalendar ownerEmail={user.email} />}
          {section === "reviews" && <ManageReviewsForm ownerEmail={user.email} />}
          {!section && <p className="text-gray-500">{t("menu.selectOption")}</p>}
        </main>
      </div>

      {needsPhoneVerification && <PhoneVerificationModal onVerified={markPhoneVerified} />}
    </div>
  );
}
