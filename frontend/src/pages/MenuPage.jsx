import { useEffect, useState } from "react";
import { useNavigate, useSearchParams, useLocation } from "react-router-dom";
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
import PhoneVerificationModal from "../components/PhoneVerificationModal";
import Avatar from "../components/Avatar";

export default function MenuPage() {
  const { user, token, account, logout, markPhoneVerified } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams, setSearchParams] = useSearchParams();
  const [activeView, setActiveView] = useState(null);
  const [selectedBusiness, setSelectedBusiness] = useState(null);

  useEffect(() => {
    if (!token) {
      navigate("/");
    }
  }, [token, navigate]);

  // The owner workspace isn't for employees — send them to their own dashboard.
  useEffect(() => {
    if (account?.role === "EMPLOYEE") navigate("/employee", { replace: true });
  }, [account?.role, navigate]);

  useEffect(() => {
    const requestedView = searchParams.get("view");
    if (!requestedView) return;

    if (["register", "list", "services", "employees", "schedule", "calendar"].includes(requestedView)) {
      setActiveView(requestedView);
      setSearchParams({}, { replace: true });
    }
  }, [searchParams, setSearchParams]);

  const handleLogout = () => {
    logout();
    navigate("/");
  };

  if (!token) return null;

  // Clients and employees must verify a phone; owners come back phoneRequired=false.
  const needsPhoneVerification = account?.phoneRequired && !account.phoneVerified;

  return (
    <div className="flex min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      {/* Sidebar */}
      <aside className="w-64 bg-slate-950/95 border-r border-blue-200/30 p-4 flex flex-col shadow-2xl shadow-slate-900/10">
        <button
          type="button"
          onClick={() => navigate("/")}
          className="text-left mb-6"
        >
          <h2 className="text-xl font-bold text-white tracking-tight">
            Time<span className="text-blue-300">Tag</span>
          </h2>
          <p className="text-xs text-slate-300 mt-1">{t("menu.ownerWorkspace")}</p>
        </button>
        <nav className="flex flex-col gap-2">
          <button
            onClick={() => setActiveView("register")}
            className="text-left px-4 py-2 rounded-lg bg-white/5 hover:bg-white/10 text-slate-100 hover:text-white font-medium transition-colors border border-transparent hover:border-blue-300/20"
          >
            {t("menu.registerBusiness")}
          </button>
          <button
            onClick={() => setActiveView("list")}
            className="text-left px-4 py-2 rounded-lg bg-white/5 hover:bg-white/10 text-slate-100 hover:text-white font-medium transition-colors border border-transparent hover:border-blue-300/20"
          >
            {t("menu.myBusinesses")}
          </button>
          <button
            onClick={() => setActiveView("services")}
            className="text-left px-4 py-2 rounded-lg bg-white/5 hover:bg-white/10 text-slate-100 hover:text-white font-medium transition-colors border border-transparent hover:border-blue-300/20"
          >
            {t("menu.manageServices")}
          </button>
          <button
            onClick={() => setActiveView("employees")}
            className="text-left px-4 py-2 rounded-lg bg-white/5 hover:bg-white/10 text-slate-100 hover:text-white font-medium transition-colors border border-transparent hover:border-blue-300/20"
          >
            {t("menu.manageEmployees")}
          </button>
          <button
            onClick={() => setActiveView("schedule")}
            className="text-left px-4 py-2 rounded-lg bg-white/5 hover:bg-white/10 text-slate-100 hover:text-white font-medium transition-colors border border-transparent hover:border-blue-300/20"
          >
            {t("menu.workingHours")}
          </button>
          <button
            onClick={() => setActiveView("calendar")}
            className="text-left px-4 py-2 rounded-lg bg-white/5 hover:bg-white/10 text-slate-100 hover:text-white font-medium transition-colors border border-transparent hover:border-blue-300/20"
          >
            {t("menu.calendar")}
          </button>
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

        {/* Content area */}
        <main className="flex-1 p-6">
          {activeView === "list" && location.state?.flashMessage && (
            <div className="mb-4 p-3 bg-emerald-50 text-emerald-800 border border-emerald-200 rounded-lg text-sm shadow-sm">
              {location.state.flashMessage}
            </div>
          )}
          {activeView === "register" && <RegisterBusinessForm />}
          {activeView === "list" && (
            <BusinessList
              ownerEmail={user.email}
              onSelectBusiness={(business) => {
                setSelectedBusiness(business);
                setActiveView("edit");
              }}
              onDeleteSuccess={() => {
                setSelectedBusiness(null);
                setActiveView("list");
              }}
            />
          )}
          {activeView === "edit" && (
            <EditBusinessForm
              business={selectedBusiness}
              onSuccess={(updated) => setSelectedBusiness(updated)}
            />
          )}
          {activeView === "services" && <ManageServicesForm ownerEmail={user.email} />}
          {activeView === "employees" && <ManageEmployeesForm ownerEmail={user.email} />}
          {activeView === "schedule" && <EmployeeScheduleForm ownerEmail={user.email} />}
          {activeView === "calendar" && <OwnerCalendar ownerEmail={user.email} />}
          {!activeView && (
            <p className="text-gray-500">{t("menu.selectOption")}</p>
          )}
        </main>
      </div>

      {needsPhoneVerification && (
        <PhoneVerificationModal
          onVerified={markPhoneVerified}
        />
      )}
    </div>
  );
}
