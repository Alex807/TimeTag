import { useEffect, useMemo, useState } from "react";
import {
  getMyBusinesses,
  generateRegistrationToken,
  getEmployeesForBusiness,
  updateEmployeeDescription,
} from "../api/businessApi";

export default function ManageEmployeesForm({ ownerEmail }) {
  const [businesses, setBusinesses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [selectedBusinessId, setSelectedBusinessId] = useState("");
  const [employeeCount, setEmployeeCount] = useState(1);
  const [generatedLink, setGeneratedLink] = useState("");
  const [generating, setGenerating] = useState(false);
  const [generateError, setGenerateError] = useState("");

  // Employee profiles (descriptions shown to clients on the professional cards)
  const [employees, setEmployees] = useState([]);
  const [descDraft, setDescDraft] = useState({}); // employeeId -> description text
  const [savingEmpId, setSavingEmpId] = useState(null);
  const [empMsg, setEmpMsg] = useState("");

  useEffect(() => {
    const fetchBusinesses = async () => {
      setLoading(true);
      setError("");
      try {
        const data = await getMyBusinesses();
        setBusinesses(data);
        if (data.length > 0) {
          setSelectedBusinessId((current) => current || String(data[0].id));
        }
      } catch {
        setError("Failed to load businesses.");
      } finally {
        setLoading(false);
      }
    };

    if (ownerEmail) {
      fetchBusinesses();
    }
  }, [ownerEmail]);

  // Load the selected business's employees so the owner can edit their client-facing description.
  useEffect(() => {
    if (!selectedBusinessId) return;
    let cancelled = false;
    const fetchEmployees = async () => {
      setEmpMsg("");
      try {
        const data = await getEmployeesForBusiness(selectedBusinessId);
        if (cancelled) return;
        setEmployees(data);
        setDescDraft(Object.fromEntries(data.map((emp) => [emp.id, emp.description || ""])));
      } catch {
        if (!cancelled) setEmployees([]);
      }
    };
    fetchEmployees();
    return () => {
      cancelled = true;
    };
  }, [selectedBusinessId]);

  const selectedBusiness = useMemo(
    () => businesses.find((business) => String(business.id) === String(selectedBusinessId)),
    [businesses, selectedBusinessId]
  );

  const handleSaveDescription = async (employeeId) => {
    setSavingEmpId(employeeId);
    setEmpMsg("");
    try {
      await updateEmployeeDescription(employeeId, descDraft[employeeId]);
      setEmpMsg("Saved.");
    } catch {
      setEmpMsg("Could not save. Please try again.");
    } finally {
      setSavingEmpId(null);
    }
  };

  const handleGenerateLink = async () => {
    if (!selectedBusiness || !employeeCount) return;
    setGenerating(true);
    setGenerateError("");
    setGeneratedLink("");
    try {
      const data = await generateRegistrationToken(
        selectedBusiness.id,
        Number(employeeCount)
      );
      const link = `${window.location.origin}/employee-link?businessId=${encodeURIComponent(
        selectedBusiness.id
      )}&token=${encodeURIComponent(data.tokenValue)}`;
      setGeneratedLink(link);
    } catch {
      setGenerateError("Failed to generate link. Please try again.");
    } finally {
      setGenerating(false);
    }
  };

  return (
    <div className="max-w-3xl mx-auto">
      <div className="mb-6 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
        <h2 className="text-2xl font-bold text-slate-900">Manage Employees</h2>
        <p className="text-sm text-slate-600 mt-1">
          Select a business, define how many employees you want to assign, then generate a link.
        </p>
      </div>

      {loading && <p className="text-slate-600">Loading businesses...</p>}

      {!loading && error && (
        <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">{error}</div>
      )}

      {!loading && !error && businesses.length === 0 && (
        <p className="text-slate-600">You need at least one business before managing employees.</p>
      )}

      {!loading && !error && businesses.length > 0 && (
        <div className="bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-lg shadow-blue-950/5 p-6 space-y-6">
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-2">Business</label>
            <select
              value={selectedBusinessId}
              onChange={(e) => setSelectedBusinessId(e.target.value)}
              className="w-full border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
            >
              {businesses.map((business) => (
                <option key={business.id} value={business.id}>
                  {business.businessName}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700 mb-2">How many employees?</label>
            <input
              type="number"
              min="1"
              max="500"
              value={employeeCount}
              onChange={(e) => setEmployeeCount(e.target.value)}
              className="w-full border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
            />
          </div>

          <button
            type="button"
            onClick={handleGenerateLink}
            disabled={!selectedBusiness || generating}
            className="w-full py-2 px-4 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-lg shadow-slate-900/10"
          >
            {generating ? "Generating..." : "Generate Link"}
          </button>

          {generateError && (
            <div className="p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{generateError}</div>
          )}

          {generatedLink && (
            <div className="rounded-lg border border-blue-200 bg-blue-50/80 p-4 space-y-2">
              <p className="text-xs font-semibold text-blue-700">Generated link</p>
              <p className="break-all text-sm text-blue-900">{generatedLink}</p>
              <p className="text-xs text-slate-500">
                Share this link with up to {employeeCount} employee(s). Each submission will require your approval before the employee gains access.
              </p>
            </div>
          )}

          {employees.length > 0 && (
            <div className="pt-5 border-t border-blue-100">
              <h3 className="text-sm font-semibold text-slate-800 mb-1">Employee profiles</h3>
              <p className="text-xs text-slate-500 mb-3">
                The description shows on the client's "Select professional" cards (e.g. "Nails Artist").
              </p>
              {empMsg && <p className="text-xs text-slate-600 mb-2">{empMsg}</p>}
              <div className="space-y-2">
                {employees.map((emp) => (
                  <div key={emp.id} className="flex items-center gap-2">
                    <span className="w-28 shrink-0 text-sm text-slate-700 truncate">{emp.name}</span>
                    <input
                      type="text"
                      value={descDraft[emp.id] ?? ""}
                      onChange={(e) => setDescDraft((prev) => ({ ...prev, [emp.id]: e.target.value }))}
                      placeholder="Role / description"
                      maxLength={255}
                      className="flex-1 border border-blue-200 rounded-lg px-3 py-1.5 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
                    />
                    <button
                      type="button"
                      onClick={() => handleSaveDescription(emp.id)}
                      disabled={savingEmpId === emp.id}
                      className="px-3 py-1.5 text-sm bg-slate-900 hover:bg-slate-700 text-white rounded-lg transition-colors disabled:opacity-50"
                    >
                      {savingEmpId === emp.id ? "..." : "Save"}
                    </button>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
