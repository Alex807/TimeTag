import { useEffect, useMemo, useState, useCallback } from "react";
import {
  getMyBusinesses,
  getPendingRegistrations,
  approveRegistration,
  rejectRegistration,
  bulkApproveRegistrations,
  bulkRejectRegistrations,
} from "../api/businessApi";

export default function PendingEmployeeApprovals({ ownerEmail }) {
  const [businesses, setBusinesses] = useState([]);
  const [loadingBusinesses, setLoadingBusinesses] = useState(true);
  const [businessError, setBusinessError] = useState("");
  const [selectedBusinessId, setSelectedBusinessId] = useState("");

  const [registrations, setRegistrations] = useState([]);
  const [loadingRegistrations, setLoadingRegistrations] = useState(false);
  const [registrationsError, setRegistrationsError] = useState("");

  const [selectedIds, setSelectedIds] = useState(new Set());
  const [actionLoading, setActionLoading] = useState(null); // registrationId or "bulk"
  const [actionResult, setActionResult] = useState(null); // { type: "success"|"error", message }

  // Load businesses
  useEffect(() => {
    const fetch = async () => {
      setLoadingBusinesses(true);
      setBusinessError("");
      try {
        const data = await getMyBusinesses(ownerEmail);
        setBusinesses(data);
        if (data.length > 0) {
          setSelectedBusinessId((current) => current || String(data[0].id));
        }
      } catch {
        setBusinessError("Failed to load businesses.");
      } finally {
        setLoadingBusinesses(false);
      }
    };
    if (ownerEmail) fetch();
  }, [ownerEmail]);

  const selectedBusiness = useMemo(
    () => businesses.find((b) => String(b.id) === String(selectedBusinessId)),
    [businesses, selectedBusinessId]
  );

  // Load pending registrations whenever the selected business changes
  const loadRegistrations = useCallback(async () => {
    if (!selectedBusinessId) return;
    setLoadingRegistrations(true);
    setRegistrationsError("");
    setSelectedIds(new Set());
    setActionResult(null);
    try {
      const data = await getPendingRegistrations(selectedBusinessId, ownerEmail);
      setRegistrations(data);
    } catch {
      setRegistrationsError("Failed to load pending registrations.");
    } finally {
      setLoadingRegistrations(false);
    }
  }, [selectedBusinessId, ownerEmail]);

  useEffect(() => {
    loadRegistrations();
  }, [loadRegistrations]);

  // --- Selection helpers ---
  const pendingOnly = registrations.filter((r) => r.status === "PENDING");
  const allSelected = pendingOnly.length > 0 && pendingOnly.every((r) => selectedIds.has(r.id));

  const toggleSelectAll = () => {
    if (allSelected) {
      setSelectedIds(new Set());
    } else {
      setSelectedIds(new Set(pendingOnly.map((r) => r.id)));
    }
  };

  const toggleSelect = (id) => {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      next.has(id) ? next.delete(id) : next.add(id);
      return next;
    });
  };

  // --- Actions ---
  const handleApprove = async (id) => {
    setActionLoading(id);
    setActionResult(null);
    try {
      await approveRegistration(id, ownerEmail);
      setRegistrations((prev) =>
        prev.map((r) => (r.id === id ? { ...r, status: "APPROVED" } : r))
      );
      setSelectedIds((prev) => {
        const next = new Set(prev);
        next.delete(id);
        return next;
      });
      setActionResult({ type: "success", message: "Employee approved." });
    } catch {
      setActionResult({ type: "error", message: "Failed to approve. Please try again." });
    } finally {
      setActionLoading(null);
    }
  };

  const handleReject = async (id) => {
    setActionLoading(id);
    setActionResult(null);
    try {
      await rejectRegistration(id, ownerEmail);
      setRegistrations((prev) =>
        prev.map((r) => (r.id === id ? { ...r, status: "REJECTED" } : r))
      );
      setSelectedIds((prev) => {
        const next = new Set(prev);
        next.delete(id);
        return next;
      });
      setActionResult({ type: "success", message: "Registration rejected." });
    } catch {
      setActionResult({ type: "error", message: "Failed to reject. Please try again." });
    } finally {
      setActionLoading(null);
    }
  };

  const handleBulkApprove = async () => {
    const ids = Array.from(selectedIds);
    if (ids.length === 0) return;
    setActionLoading("bulk-approve");
    setActionResult(null);
    try {
      const result = await bulkApproveRegistrations(selectedBusinessId, ids, ownerEmail);
      const approvedIds = new Set(
        (result.results ?? []).filter((item) => item.success).map((item) => item.id)
      );
      setRegistrations((prev) =>
        prev.map((r) => (approvedIds.has(r.id) ? { ...r, status: "APPROVED" } : r))
      );
      setSelectedIds(new Set());
      const approvedCount = result.approved ?? approvedIds.size;
      const failedCount = (result.results ?? []).filter((item) => !item.success).length;
      if (failedCount > 0) {
        setActionResult({
          type: "error",
          message: `${approvedCount} approved. ${failedCount} could not be processed.`,
        });
      } else {
        setActionResult({
          type: "success",
          message: `${approvedCount} employee(s) approved successfully.`,
        });
      }
    } catch {
      setActionResult({ type: "error", message: "Bulk approve failed. Please try again." });
    } finally {
      setActionLoading(null);
    }
  };

  const handleBulkReject = async () => {
    const ids = Array.from(selectedIds);
    if (ids.length === 0) return;
    setActionLoading("bulk-reject");
    setActionResult(null);
    try {
      const result = await bulkRejectRegistrations(selectedBusinessId, ids, ownerEmail);
      const rejectedIds = new Set(
        (result.results ?? []).filter((item) => item.success).map((item) => item.id)
      );
      setRegistrations((prev) =>
        prev.map((r) => (rejectedIds.has(r.id) ? { ...r, status: "REJECTED" } : r))
      );
      setSelectedIds(new Set());
      const rejectedCount = result.rejected ?? rejectedIds.size;
      const failedCount = (result.results ?? []).filter((item) => !item.success).length;
      if (failedCount > 0) {
        setActionResult({
          type: "error",
          message: `${rejectedCount} rejected. ${failedCount} could not be processed.`,
        });
      } else {
        setActionResult({
          type: "success",
          message: `${rejectedCount} registration(s) rejected.`,
        });
      }
    } catch {
      setActionResult({ type: "error", message: "Bulk reject failed. Please try again." });
    } finally {
      setActionLoading(null);
    }
  };

  // --- Render helpers ---
  const statusBadge = (status) => {
    const map = {
      PENDING: "bg-amber-100 text-amber-800 border-amber-200",
      APPROVED: "bg-emerald-100 text-emerald-800 border-emerald-200",
      REJECTED: "bg-rose-100 text-rose-800 border-rose-200",
    };
    return (
      <span className={`text-xs font-medium px-2 py-0.5 rounded-full border ${map[status] ?? "bg-slate-100 text-slate-600 border-slate-200"}`}>
        {status}
      </span>
    );
  };

  return (
    <div className="max-w-4xl mx-auto">
      {/* Header card */}
      <div className="mb-6 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
        <h2 className="text-2xl font-bold text-slate-900">Pending Approvals</h2>
        <p className="text-sm text-slate-600 mt-1">
          Review employee registration requests and approve or reject them.
        </p>
      </div>

      {loadingBusinesses && <p className="text-slate-600">Loading businesses...</p>}
      {!loadingBusinesses && businessError && (
        <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">{businessError}</div>
      )}
      {!loadingBusinesses && !businessError && businesses.length === 0 && (
        <p className="text-slate-600">You need at least one business to manage employee approvals.</p>
      )}

      {!loadingBusinesses && !businessError && businesses.length > 0 && (
        <div className="space-y-5">
          {/* Business selector */}
          <div className="bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-lg shadow-blue-950/5 p-5">
            <label className="block text-sm font-medium text-slate-700 mb-2">Business</label>
            <select
              value={selectedBusinessId}
              onChange={(e) => setSelectedBusinessId(e.target.value)}
              className="w-full border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
            >
              {businesses.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.businessName}
                </option>
              ))}
            </select>
          </div>

          {/* Action feedback */}
          {actionResult && (
            <div
              className={`p-3 rounded-lg border text-sm ${
                actionResult.type === "success"
                  ? "bg-emerald-50 text-emerald-800 border-emerald-200"
                  : "bg-rose-50 text-rose-800 border-rose-200"
              }`}
            >
              {actionResult.message}
            </div>
          )}

          {/* Registrations table */}
          <div className="bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-lg shadow-blue-950/5 overflow-hidden">
            {/* Table toolbar */}
            {pendingOnly.length > 0 && (
              <div className="flex items-center justify-between px-5 py-3 border-b border-blue-100/60">
                <span className="text-sm text-slate-600">
                  {selectedIds.size > 0 ? `${selectedIds.size} selected` : `${pendingOnly.length} pending`}
                </span>
                {selectedIds.size > 0 && (
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={handleBulkApprove}
                      disabled={!!actionLoading}
                      className="px-4 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-sm"
                    >
                      {actionLoading === "bulk-approve" ? "Approving..." : `Approve ${selectedIds.size} selected`}
                    </button>
                    <button
                      type="button"
                      onClick={handleBulkReject}
                      disabled={!!actionLoading}
                      className="px-4 py-1.5 bg-rose-600 hover:bg-rose-700 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-sm"
                    >
                      {actionLoading === "bulk-reject" ? "Rejecting..." : `Reject ${selectedIds.size} selected`}
                    </button>
                  </div>
                )}
              </div>
            )}

            {loadingRegistrations && (
              <p className="text-slate-600 text-sm p-5">Loading registrations...</p>
            )}

            {!loadingRegistrations && registrationsError && (
              <p className="text-rose-700 text-sm p-5">{registrationsError}</p>
            )}

            {!loadingRegistrations && !registrationsError && registrations.length === 0 && (
              <p className="text-slate-500 text-sm p-5">No registration requests found for {selectedBusiness?.businessName}.</p>
            )}

            {!loadingRegistrations && !registrationsError && registrations.length > 0 && (
              <table className="w-full text-sm">
                <thead className="bg-blue-50/60 border-b border-blue-100/60">
                  <tr>
                    <th className="w-10 px-4 py-3 text-left">
                      <input
                        type="checkbox"
                        checked={allSelected}
                        onChange={toggleSelectAll}
                        className="rounded border-blue-300 text-blue-600 focus:ring-blue-400"
                      />
                    </th>
                    <th className="px-4 py-3 text-left text-xs font-semibold text-slate-500 uppercase tracking-wide">Employee</th>
                    <th className="px-4 py-3 text-left text-xs font-semibold text-slate-500 uppercase tracking-wide">Submitted</th>
                    <th className="px-4 py-3 text-left text-xs font-semibold text-slate-500 uppercase tracking-wide">Status</th>
                    <th className="px-4 py-3 text-right text-xs font-semibold text-slate-500 uppercase tracking-wide">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-blue-100/40">
                  {registrations.map((reg) => {
                    const isPending = reg.status === "PENDING";
                    const isActing = actionLoading === reg.id;
                    return (
                      <tr key={reg.id} className="hover:bg-blue-50/30 transition-colors">
                        <td className="px-4 py-3">
                          <input
                            type="checkbox"
                            checked={selectedIds.has(reg.id)}
                            onChange={() => toggleSelect(reg.id)}
                            disabled={!isPending}
                            className="rounded border-blue-300 text-blue-600 focus:ring-blue-400 disabled:opacity-30"
                          />
                        </td>
                        <td className="px-4 py-3">
                          <div className="flex items-center gap-3">
                            {reg.employeeImage ? (
                              <img
                                src={reg.employeeImage}
                                alt={reg.employeeName}
                                className="w-9 h-9 rounded-full object-cover border border-blue-100 shrink-0"
                              />
                            ) : (
                              <div className="w-9 h-9 rounded-full bg-slate-100 border border-blue-100 flex items-center justify-center shrink-0">
                                <svg className="w-4 h-4 text-slate-400" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={1.5}>
                                  <path strokeLinecap="round" strokeLinejoin="round" d="M15.75 6a3.75 3.75 0 11-7.5 0 3.75 3.75 0 017.5 0zM4.5 20.25a8.25 8.25 0 0115 0" />
                                </svg>
                              </div>
                            )}
                            <span className="font-medium text-slate-800">{reg.employeeName}</span>
                          </div>
                        </td>
                        <td className="px-4 py-3 text-slate-500">
                          {reg.createdAt
                            ? new Date(reg.createdAt).toLocaleString("en-GB", {
                                day: "numeric",
                                month: "short",
                                year: "numeric",
                                hour: "2-digit",
                                minute: "2-digit",
                                hour12: false,
                                timeZone: "Europe/Bucharest",
                              })
                            : "—"}
                        </td>
                        <td className="px-4 py-3">{statusBadge(reg.status)}</td>
                        <td className="px-4 py-3">
                          {isPending && (
                            <div className="flex items-center justify-end gap-2">
                              <button
                                type="button"
                                onClick={() => handleApprove(reg.id)}
                                disabled={!!actionLoading}
                                className="px-3 py-1 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-medium rounded-md transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
                              >
                                {isActing ? "..." : "Approve"}
                              </button>
                              <button
                                type="button"
                                onClick={() => handleReject(reg.id)}
                                disabled={!!actionLoading}
                                className="px-3 py-1 bg-rose-600 hover:bg-rose-700 text-white text-xs font-medium rounded-md transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
                              >
                                {isActing ? "..." : "Reject"}
                              </button>
                            </div>
                          )}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
