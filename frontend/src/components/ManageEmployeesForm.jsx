import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  getMyBusinesses,
  generateRegistrationToken,
  getEmployeesForBusiness,
  updateEmployeeDescription,
  removeEmployee,
} from "../api/businessApi";
import { useLanguage } from "../context/LanguageContext";
import PendingEmployeeApprovals from "./PendingEmployeeApprovals";

const AUTO_CLOSE_SECONDS = 5;

/**
 * The employee management center: pick a business, manage staff (edit the role/description clients
 * see) and review join requests (filter by status, approve/reject). A "Generate registration link"
 * button opens a modal with the link-generation steps; once generated the link is auto-copied to the
 * clipboard, a Copy button is offered, and the modal auto-closes after a few seconds.
 */
export default function ManageEmployeesForm({ ownerEmail }) {
  const { t } = useLanguage();

  const [businesses, setBusinesses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [selectedBusinessId, setSelectedBusinessId] = useState("");

  // Staff (approved employees) + their client-facing role/description.
  const [employees, setEmployees] = useState([]);
  const [descDraft, setDescDraft] = useState({}); // employeeId -> description text
  const [savingEmpId, setSavingEmpId] = useState(null);
  const [empMsg, setEmpMsg] = useState("");

  // Generate-link modal.
  const [showGenerate, setShowGenerate] = useState(false);
  const [employeeCount, setEmployeeCount] = useState(1);
  const [generatedLink, setGeneratedLink] = useState("");
  const [generating, setGenerating] = useState(false);
  const [generateError, setGenerateError] = useState("");
  const [copied, setCopied] = useState(false);
  const [countdown, setCountdown] = useState(AUTO_CLOSE_SECONDS);
  const timerRef = useRef(null);

  const clearTimer = () => {
    if (timerRef.current) {
      clearInterval(timerRef.current);
      timerRef.current = null;
    }
  };
  // Stop the auto-close timer if the component unmounts mid-countdown.
  useEffect(() => clearTimer, []);

  useEffect(() => {
    const fetchBusinesses = async () => {
      setLoading(true);
      setError("");
      try {
        const data = await getMyBusinesses();
        setBusinesses(data);
        if (data.length > 0) setSelectedBusinessId((current) => current || String(data[0].id));
      } catch {
        setError("emp.loadBusinessesFailed");
      } finally {
        setLoading(false);
      }
    };
    if (ownerEmail) fetchBusinesses();
  }, [ownerEmail]);

  // Load the selected business's staff so the owner can edit each one's client-facing description.
  const loadEmployees = useCallback(async () => {
    if (!selectedBusinessId) {
      setEmployees([]);
      return;
    }
    setEmpMsg("");
    try {
      const data = await getEmployeesForBusiness(selectedBusinessId);
      setEmployees(data);
      setDescDraft(Object.fromEntries(data.map((emp) => [emp.id, emp.description || ""])));
    } catch {
      setEmployees([]);
    }
  }, [selectedBusinessId]);

  useEffect(() => {
    loadEmployees();
  }, [loadEmployees]);

  const selectedBusiness = useMemo(
    () => businesses.find((business) => String(business.id) === String(selectedBusinessId)),
    [businesses, selectedBusinessId]
  );

  const handleSaveDescription = async (employeeId) => {
    setSavingEmpId(employeeId);
    setEmpMsg("");
    try {
      await updateEmployeeDescription(employeeId, descDraft[employeeId]);
      setEmpMsg(t("emp.saved"));
    } catch {
      setEmpMsg(t("emp.saveFailed"));
    } finally {
      setSavingEmpId(null);
    }
  };

  const handleRemoveEmployee = async (emp) => {
    if (!window.confirm(t("emp.removeConfirm", { name: emp.name }))) return;
    setSavingEmpId(emp.id);
    setEmpMsg("");
    try {
      await removeEmployee(emp.id);
      await loadEmployees();
    } catch {
      setEmpMsg(t("emp.removeFailed"));
    } finally {
      setSavingEmpId(null);
    }
  };

  const copyToClipboard = async (text) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopied(true);
    } catch {
      setCopied(false); // clipboard blocked (insecure context) — the Copy button / manual select still work
    }
  };

  const openGenerate = () => {
    clearTimer();
    setEmployeeCount(1);
    setGeneratedLink("");
    setGenerateError("");
    setCopied(false);
    setCountdown(AUTO_CLOSE_SECONDS);
    setShowGenerate(true);
  };

  const closeGenerate = () => {
    clearTimer();
    setShowGenerate(false);
  };

  const handleGenerateLink = async () => {
    if (!selectedBusiness || !employeeCount) return;
    setGenerating(true);
    setGenerateError("");
    setGeneratedLink("");
    setCopied(false);
    try {
      const data = await generateRegistrationToken(selectedBusiness.id, Number(employeeCount));
      const link = `${window.location.origin}/employee-link?businessId=${encodeURIComponent(
        selectedBusiness.id
      )}&token=${encodeURIComponent(data.tokenValue)}`;
      setGeneratedLink(link);
      copyToClipboard(link); // copy immediately so it's on the clipboard well before auto-close
      // Tick down, then auto-close. setState lives in the interval callback (not the effect body),
      // so it does not trip the cascading-render lint rule.
      setCountdown(AUTO_CLOSE_SECONDS);
      clearTimer();
      timerRef.current = setInterval(() => {
        setCountdown((c) => {
          if (c <= 1) {
            clearTimer();
            setShowGenerate(false);
            return 0;
          }
          return c - 1;
        });
      }, 1000);
    } catch {
      setGenerateError("emp.generateFailed");
    } finally {
      setGenerating(false);
    }
  };

  if (!ownerEmail) return null;

  return (
    <div className="max-w-4xl mx-auto">
      <div className="mb-6 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
        <h2 className="text-2xl font-bold text-slate-900">{t("emp.title")}</h2>
        <p className="text-sm text-slate-600 mt-1">{t("emp.subtitle")}</p>
      </div>

      {loading && <p className="text-slate-600">{t("emp.loadingBusinesses")}</p>}
      {!loading && error && (
        <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">{t(error)}</div>
      )}
      {!loading && !error && businesses.length === 0 && (
        <p className="text-slate-600">{t("emp.needBusiness")}</p>
      )}

      {!loading && !error && businesses.length > 0 && (
        <div className="space-y-5">
          {/* Business selector */}
          <div className="bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-lg shadow-blue-950/5 p-5">
            <label className="block text-sm font-medium text-slate-700 mb-2">{t("emp.business")}</label>
            <div className="flex flex-wrap items-center justify-between gap-3">
              <select
                value={selectedBusinessId}
                onChange={(e) => setSelectedBusinessId(e.target.value)}
                className="w-full sm:w-auto border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
              >
                {businesses.map((business) => (
                  <option key={business.id} value={business.id}>{business.businessName}</option>
                ))}
              </select>
              <button
                type="button"
                onClick={openGenerate}
                className="shrink-0 inline-flex items-center justify-center gap-1.5 w-full sm:w-auto px-4 py-2 bg-slate-900 hover:bg-slate-700 text-white text-sm font-medium rounded-lg transition-colors shadow-lg shadow-slate-900/10"
              >
                <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M13.19 8.688a4.5 4.5 0 011.242 7.244l-4.5 4.5a4.5 4.5 0 01-6.364-6.364l1.757-1.757m13.35-.622l1.757-1.757a4.5 4.5 0 00-6.364-6.364l-4.5 4.5a4.5 4.5 0 001.242 7.244" />
                </svg>
                {t("emp.openGenerate")}
              </button>
            </div>
          </div>

          {/* Staff */}
          <div className="bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-lg shadow-blue-950/5 p-5">
            <h3 className="text-sm font-semibold text-slate-800">{t("emp.staffTitle")}</h3>
            <p className="text-xs text-slate-500 mt-0.5 mb-3">{t("emp.profilesHint")}</p>
            {empMsg && <p className="text-xs text-slate-600 mb-2">{empMsg}</p>}
            {employees.length === 0 ? (
              <p className="text-sm text-slate-500">{t("emp.noStaff")}</p>
            ) : (
              <div className="space-y-2">
                {employees.map((emp) => (
                  <div key={emp.id} className="flex items-center gap-2">
                    <span className="w-28 shrink-0 text-sm text-slate-700 truncate">{emp.name}</span>
                    <input
                      type="text"
                      value={descDraft[emp.id] ?? ""}
                      onChange={(e) => setDescDraft((prev) => ({ ...prev, [emp.id]: e.target.value }))}
                      placeholder={t("emp.rolePlaceholder")}
                      maxLength={255}
                      className="flex-1 border border-blue-200 rounded-lg px-3 py-1.5 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
                    />
                    <button
                      type="button"
                      onClick={() => handleSaveDescription(emp.id)}
                      disabled={savingEmpId === emp.id}
                      className="px-3 py-1.5 text-sm bg-slate-900 hover:bg-slate-700 text-white rounded-lg transition-colors disabled:opacity-50"
                    >
                      {savingEmpId === emp.id ? "..." : t("emp.save")}
                    </button>
                    <button
                      type="button"
                      onClick={() => handleRemoveEmployee(emp)}
                      disabled={savingEmpId === emp.id}
                      className="shrink-0 px-3 py-1.5 text-sm bg-rose-50 text-rose-700 hover:bg-rose-100 rounded-lg transition-colors disabled:opacity-50"
                    >
                      {t("emp.remove")}
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Join requests */}
          <div className="bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-lg shadow-blue-950/5 p-5">
            <h3 className="text-sm font-semibold text-slate-800 mb-3">{t("emp.requestsTitle")}</h3>
            <PendingEmployeeApprovals businessId={selectedBusinessId} onApproved={loadEmployees} />
          </div>
        </div>
      )}

      {/* Generate-link modal */}
      {showGenerate && (
        <div className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50" onClick={closeGenerate}>
          <div className="bg-white rounded-2xl shadow-2xl border border-blue-100 p-6 w-full max-w-md mx-4" onClick={(e) => e.stopPropagation()}>
            <h3 className="text-lg font-bold text-slate-900">{t("emp.openGenerate")}</h3>
            <p className="text-sm text-slate-500 mt-1">{t("emp.forBusiness", { business: selectedBusiness?.businessName ?? "" })}</p>

            {!generatedLink ? (
              <>
                <label className="block text-sm font-medium text-slate-700 mt-4 mb-2">{t("emp.howMany")}</label>
                <input
                  type="number"
                  min="1"
                  max="500"
                  value={employeeCount}
                  onChange={(e) => setEmployeeCount(e.target.value)}
                  className="w-full border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
                />
                {generateError && (
                  <div className="mt-3 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t(generateError)}</div>
                )}
                <div className="mt-5 flex gap-2">
                  <button type="button" onClick={closeGenerate} className="flex-1 py-2 px-4 border border-slate-300 text-slate-700 rounded-lg text-sm hover:bg-slate-50 transition-colors">
                    {t("common.cancel")}
                  </button>
                  <button type="button" onClick={handleGenerateLink} disabled={generating} className="flex-1 py-2 px-4 bg-slate-900 hover:bg-slate-700 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed">
                    {generating ? t("emp.generating") : t("emp.generateLink")}
                  </button>
                </div>
              </>
            ) : (
              <>
                <div className="mt-4 rounded-lg border border-blue-200 bg-blue-50/80 p-4 space-y-2">
                  <p className="text-xs font-semibold text-blue-700">{t("emp.generatedLink")}</p>
                  <div className="flex items-start gap-2">
                    <p className="break-all text-sm text-blue-900 flex-1">{generatedLink}</p>
                    <button
                      type="button"
                      onClick={() => copyToClipboard(generatedLink)}
                      className="shrink-0 inline-flex items-center gap-1 px-2.5 py-1 text-xs rounded-md border border-blue-300 text-blue-700 hover:bg-blue-100 transition-colors"
                    >
                      <svg className="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M15.75 17.25v3.375c0 .621-.504 1.125-1.125 1.125h-9.75a1.125 1.125 0 01-1.125-1.125V7.875c0-.621.504-1.125 1.125-1.125H6.75a9.06 9.06 0 011.5.124m7.5 10.376h3.375c.621 0 1.125-.504 1.125-1.125V11.25c0-4.46-3.243-8.161-7.5-8.876a9.06 9.06 0 00-1.5-.124H9.375c-.621 0-1.125.504-1.125 1.125v3.5m7.5 10.375H9.375a1.125 1.125 0 01-1.125-1.125v-9.25m12 6.625v-1.875a3.375 3.375 0 00-3.375-3.375h-1.5a1.125 1.125 0 01-1.125-1.125v-1.5a3.375 3.375 0 00-3.375-3.375H9.75" />
                      </svg>
                      {t("emp.copy")}
                    </button>
                  </div>
                  {copied && <p className="text-xs text-emerald-600">✓ {t("emp.copied")}</p>}
                  <p className="text-xs text-slate-500">{t("emp.shareHint", { count: employeeCount })}</p>
                </div>
                <div className="mt-4 flex items-center justify-between">
                  <span className="text-xs text-slate-400">{t("emp.closingIn", { seconds: countdown })}</span>
                  <button type="button" onClick={closeGenerate} className="px-4 py-1.5 rounded-lg bg-slate-900 hover:bg-slate-700 text-white text-sm transition-colors">
                    {t("emp.close")}
                  </button>
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
