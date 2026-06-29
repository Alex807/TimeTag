import { useEffect, useMemo, useState, useCallback } from "react";
import {
  getPendingRegistrations,
  approveRegistration,
  rejectRegistration,
  bulkApproveRegistrations,
  bulkRejectRegistrations,
} from "../api/businessApi";
import { useLanguage } from "../context/LanguageContext";
import { localeFor } from "../utils/format";

const STATUS_FILTERS = ["ALL", "PENDING", "APPROVED", "REJECTED"];

/**
 * Employee join-requests table, embedded in the Manage Employees center. Lists registration requests
 * for a business (filterable by status) and lets the owner approve/reject them individually or in
 * bulk. The parent owns the business selection and passes `businessId`; `onApproved` lets it refresh
 * the staff list when a request becomes an employee.
 */
export default function PendingEmployeeApprovals({ businessId, onApproved }) {
  const { t, language } = useLanguage();

  const [registrations, setRegistrations] = useState([]);
  const [loadingRegistrations, setLoadingRegistrations] = useState(false);
  const [registrationsError, setRegistrationsError] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");

  const [selectedIds, setSelectedIds] = useState(new Set());
  const [actionLoading, setActionLoading] = useState(null); // registrationId or "bulk-approve"/"bulk-reject"
  const [actionResult, setActionResult] = useState(null); // { type: "success"|"error", message }

  const loadRegistrations = useCallback(async () => {
    if (!businessId) {
      setRegistrations([]);
      return;
    }
    setLoadingRegistrations(true);
    setRegistrationsError("");
    setSelectedIds(new Set());
    setActionResult(null);
    try {
      const data = await getPendingRegistrations(businessId);
      setRegistrations(data);
    } catch {
      setRegistrationsError("approvals.loadRegistrationsFailed");
    } finally {
      setLoadingRegistrations(false);
    }
  }, [businessId]);

  useEffect(() => {
    loadRegistrations();
  }, [loadRegistrations]);

  const visible = useMemo(
    () => (statusFilter === "ALL" ? registrations : registrations.filter((r) => r.status === statusFilter)),
    [registrations, statusFilter]
  );
  const visiblePending = visible.filter((r) => r.status === "PENDING");
  const allSelected = visiblePending.length > 0 && visiblePending.every((r) => selectedIds.has(r.id));

  const toggleSelectAll = () => {
    if (allSelected) setSelectedIds(new Set());
    else setSelectedIds(new Set(visiblePending.map((r) => r.id)));
  };
  const toggleSelect = (id) => {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const handleApprove = async (id) => {
    setActionLoading(id);
    setActionResult(null);
    try {
      await approveRegistration(id);
      setRegistrations((prev) => prev.map((r) => (r.id === id ? { ...r, status: "APPROVED" } : r)));
      setSelectedIds((prev) => {
        const next = new Set(prev);
        next.delete(id);
        return next;
      });
      setActionResult({ type: "success", message: t("approvals.approved") });
      onApproved?.();
    } catch {
      setActionResult({ type: "error", message: t("approvals.approveFailed") });
    } finally {
      setActionLoading(null);
    }
  };

  const handleReject = async (id) => {
    setActionLoading(id);
    setActionResult(null);
    try {
      await rejectRegistration(id);
      setRegistrations((prev) => prev.map((r) => (r.id === id ? { ...r, status: "REJECTED" } : r)));
      setSelectedIds((prev) => {
        const next = new Set(prev);
        next.delete(id);
        return next;
      });
      setActionResult({ type: "success", message: t("approvals.rejected") });
    } catch {
      setActionResult({ type: "error", message: t("approvals.rejectFailed") });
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
      const result = await bulkApproveRegistrations(businessId, ids);
      const approvedIds = new Set((result.results ?? []).filter((item) => item.success).map((item) => item.id));
      setRegistrations((prev) => prev.map((r) => (approvedIds.has(r.id) ? { ...r, status: "APPROVED" } : r)));
      setSelectedIds(new Set());
      const approvedCount = result.approved ?? approvedIds.size;
      const failedCount = (result.results ?? []).filter((item) => !item.success).length;
      setActionResult(
        failedCount > 0
          ? { type: "error", message: t("approvals.bulkApprovePartial", { approved: approvedCount, failed: failedCount }) }
          : { type: "success", message: t("approvals.bulkApproveSuccess", { count: approvedCount }) }
      );
      onApproved?.();
    } catch {
      setActionResult({ type: "error", message: t("approvals.bulkApproveFailed") });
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
      const result = await bulkRejectRegistrations(businessId, ids);
      const rejectedIds = new Set((result.results ?? []).filter((item) => item.success).map((item) => item.id));
      setRegistrations((prev) => prev.map((r) => (rejectedIds.has(r.id) ? { ...r, status: "REJECTED" } : r)));
      setSelectedIds(new Set());
      const rejectedCount = result.rejected ?? rejectedIds.size;
      const failedCount = (result.results ?? []).filter((item) => !item.success).length;
      setActionResult(
        failedCount > 0
          ? { type: "error", message: t("approvals.bulkRejectPartial", { rejected: rejectedCount, failed: failedCount }) }
          : { type: "success", message: t("approvals.bulkRejectSuccess", { count: rejectedCount }) }
      );
    } catch {
      setActionResult({ type: "error", message: t("approvals.bulkRejectFailed") });
    } finally {
      setActionLoading(null);
    }
  };

  const statusBadge = (status) => {
    const map = {
      PENDING: "bg-amber-100 text-amber-800 border-amber-200",
      APPROVED: "bg-emerald-100 text-emerald-800 border-emerald-200",
      REJECTED: "bg-rose-100 text-rose-800 border-rose-200",
    };
    return (
      <span className={`text-xs font-medium px-2 py-0.5 rounded-full border ${map[status] ?? "bg-slate-100 text-slate-600 border-slate-200"}`}>
        {t(`approvals.status${status}`)}
      </span>
    );
  };

  const filterChip = (active) =>
    `px-3 py-1 rounded-full text-xs border transition-colors ${
      active ? "bg-slate-900 text-white border-slate-900" : "bg-white text-slate-600 border-slate-200 hover:border-slate-300"
    }`;

  return (
    <div className="space-y-3">
      {/* Status filter */}
      <div className="flex items-center gap-2 flex-wrap">
        {STATUS_FILTERS.map((s) => (
          <button key={s} type="button" onClick={() => setStatusFilter(s)} className={filterChip(statusFilter === s)}>
            {s === "ALL" ? t("biz.all") : t(`approvals.status${s}`)}
          </button>
        ))}
      </div>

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

      <div className="border border-blue-200/60 rounded-xl overflow-hidden bg-white">
        {visiblePending.length > 0 && (
          <div className="flex items-center justify-between px-5 py-3 border-b border-blue-100/60">
            <span className="text-sm text-slate-600">
              {selectedIds.size > 0
                ? t("approvals.selectedCount", { count: selectedIds.size })
                : t("approvals.pendingCount", { count: visiblePending.length })}
            </span>
            {selectedIds.size > 0 && (
              <div className="flex items-center gap-2">
                <button type="button" onClick={handleBulkApprove} disabled={!!actionLoading} className="px-4 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-sm">
                  {actionLoading === "bulk-approve" ? t("approvals.approving") : t("approvals.approveSelected", { count: selectedIds.size })}
                </button>
                <button type="button" onClick={handleBulkReject} disabled={!!actionLoading} className="px-4 py-1.5 bg-rose-600 hover:bg-rose-700 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-sm">
                  {actionLoading === "bulk-reject" ? t("approvals.rejecting") : t("approvals.rejectSelected", { count: selectedIds.size })}
                </button>
              </div>
            )}
          </div>
        )}

        {loadingRegistrations && <p className="text-slate-600 text-sm p-5">{t("approvals.loadingRegistrations")}</p>}
        {!loadingRegistrations && registrationsError && <p className="text-rose-700 text-sm p-5">{t(registrationsError)}</p>}
        {!loadingRegistrations && !registrationsError && registrations.length === 0 && (
          <p className="text-slate-500 text-sm p-5">{t("emp.noRequests")}</p>
        )}
        {!loadingRegistrations && !registrationsError && registrations.length > 0 && visible.length === 0 && (
          <p className="text-slate-500 text-sm p-5">{t("emp.noRequestsFiltered")}</p>
        )}

        {!loadingRegistrations && !registrationsError && visible.length > 0 && (
          <table className="w-full text-sm">
            <thead className="bg-blue-50/60 border-b border-blue-100/60">
              <tr>
                <th className="w-10 px-4 py-3 text-left">
                  <input type="checkbox" checked={allSelected} onChange={toggleSelectAll} className="rounded border-blue-300 text-blue-600 focus:ring-blue-400" />
                </th>
                <th className="px-4 py-3 text-left text-xs font-semibold text-slate-500 uppercase tracking-wide">{t("approvals.colEmployee")}</th>
                <th className="px-4 py-3 text-left text-xs font-semibold text-slate-500 uppercase tracking-wide">{t("approvals.colSubmitted")}</th>
                <th className="px-4 py-3 text-left text-xs font-semibold text-slate-500 uppercase tracking-wide">{t("approvals.colStatus")}</th>
                <th className="px-4 py-3 text-right text-xs font-semibold text-slate-500 uppercase tracking-wide">{t("approvals.colActions")}</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-blue-100/40">
              {visible.map((reg) => {
                const isPending = reg.status === "PENDING";
                const isActing = actionLoading === reg.id;
                return (
                  <tr key={reg.id} className="hover:bg-blue-50/30 transition-colors">
                    <td className="px-4 py-3">
                      <input type="checkbox" checked={selectedIds.has(reg.id)} onChange={() => toggleSelect(reg.id)} disabled={!isPending} className="rounded border-blue-300 text-blue-600 focus:ring-blue-400 disabled:opacity-30" />
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex items-center gap-3">
                        {reg.employeeImage ? (
                          <img src={reg.employeeImage} alt={reg.employeeName} className="w-9 h-9 rounded-full object-cover border border-blue-100 shrink-0" />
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
                        ? new Date(reg.createdAt).toLocaleString(localeFor(language), {
                            day: "numeric", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit", hour12: false, timeZone: "Europe/Bucharest",
                          })
                        : "—"}
                    </td>
                    <td className="px-4 py-3">{statusBadge(reg.status)}</td>
                    <td className="px-4 py-3">
                      {isPending && (
                        <div className="flex items-center justify-end gap-2">
                          <button type="button" onClick={() => handleApprove(reg.id)} disabled={!!actionLoading} className="px-3 py-1 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-medium rounded-md transition-colors disabled:opacity-50 disabled:cursor-not-allowed">
                            {isActing ? "..." : t("approvals.approve")}
                          </button>
                          <button type="button" onClick={() => handleReject(reg.id)} disabled={!!actionLoading} className="px-3 py-1 bg-rose-600 hover:bg-rose-700 text-white text-xs font-medium rounded-md transition-colors disabled:opacity-50 disabled:cursor-not-allowed">
                            {isActing ? "..." : t("approvals.reject")}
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
  );
}
