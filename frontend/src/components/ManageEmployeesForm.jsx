import { useEffect, useMemo, useState } from "react";
import { getMyBusinesses, generateRegistrationToken } from "../api/businessApi";

export default function ManageEmployeesForm({ ownerEmail }) {
  const [businesses, setBusinesses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [selectedBusinessId, setSelectedBusinessId] = useState("");
  const [employeeCount, setEmployeeCount] = useState(1);
  const [generatedLink, setGeneratedLink] = useState("");
  const [generating, setGenerating] = useState(false);
  const [generateError, setGenerateError] = useState("");

  useEffect(() => {
    const fetchBusinesses = async () => {
      setLoading(true);
      setError("");
      try {
        const data = await getMyBusinesses(ownerEmail);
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

  const selectedBusiness = useMemo(
    () => businesses.find((business) => String(business.id) === String(selectedBusinessId)),
    [businesses, selectedBusinessId]
  );

  const handleGenerateLink = async () => {
    if (!selectedBusiness || !employeeCount) return;
    setGenerating(true);
    setGenerateError("");
    setGeneratedLink("");
    try {
      const data = await generateRegistrationToken(
        selectedBusiness.id,
        ownerEmail,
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
        </div>
      )}
    </div>
  );
}
