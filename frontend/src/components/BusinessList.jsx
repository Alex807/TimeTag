import { useEffect, useState } from "react";
import { getMyBusinesses, deleteBusiness } from "../api/businessApi";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";
import { categoryName, formatDateLong } from "../utils/format";

export default function BusinessList({
    ownerEmail, onSelectBusiness, onDeleteSuccess
  }) {
  const { refreshAccount } = useAuth();
  const { t, language } = useLanguage();
  const [businesses, setBusinesses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [deletingId, setDeletingId] = useState(null);
  const [successMsg, setSuccessMsg] = useState("");

  const fetchBusinesses = async () => {
    setLoading(true);
    setError("");
    try {
      const data = await getMyBusinesses();
      setBusinesses(data);
    } catch {
      setError("bizList.loadFailed");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchBusinesses();
  }, [ownerEmail]);



  const handleDelete = async (business) => {
    const confirmed = window.confirm(
      t("bizList.deleteConfirm", { name: business.businessName })
    );
    if (!confirmed) return;

    setDeletingId(business.id);
    setSuccessMsg("");
    try {
      await deleteBusiness(business.id);
      // Deleting your last business demotes OWNER -> CLIENT; refresh the role so the UI updates.
      refreshAccount();
      setSuccessMsg(t("bizList.deleteSuccess", { name: business.businessName }));
      onDeleteSuccess();
      fetchBusinesses();
    } catch (err) {
      const status = err.response?.status;
      if (status === 403) setError("bizList.errForbidden");
      else if (status === 404) setError("bizList.errNotFound");
      else setError("bizList.errUnexpected");
    } finally {
      setDeletingId(null);
    }
  };

  if (loading) {
    return <p className="text-slate-600">{t("bizList.loading")}</p>;
  }

  return (
    <div className="max-w-3xl mx-auto">
      <div className="mb-6 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
        <h2 className="text-2xl font-bold text-slate-900">{t("bizList.title")}</h2>
        <p className="text-sm text-slate-600 mt-1">{t("bizList.subtitle")}</p>
      </div>

      {error && (
        <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">{t(error)}</div>
      )}
      {successMsg && (
        <div className="mb-4 p-3 bg-emerald-50 text-emerald-800 border border-emerald-200 rounded-lg text-sm shadow-sm">{successMsg}</div>
      )}

      {businesses.length === 0 ? (
        <p className="text-slate-600">{t("bizList.empty")}</p>
      ) : (
        <div className="space-y-4">
          {businesses.map((biz) => (
            <div
              key={biz.id}
              className="flex items-center justify-between gap-4 p-4 bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5"
            >
              <div>
                <p className="font-bold text-slate-900">{biz.businessName}</p>
                <p className="text-sm text-slate-600">
                  {categoryName(biz.businessCategory, t)} · {biz.primaryEmail}
                </p>
                <p className="text-xs text-slate-500">
                  {t("bizList.created")} {formatDateLong(new Date(biz.createdAt), language)}
                </p>
              </div>
              <div className="flex gap-2">
                <button
                  onClick={() => onSelectBusiness(biz)}
                  className="px-3 py-1 text-sm bg-blue-50 text-blue-800 hover:bg-blue-100 rounded-md transition-colors"
                >
                  {t("bizList.edit")}
                </button>
                <button
                  onClick={() => handleDelete(biz)}
                  disabled={deletingId === biz.id}
                  className="px-3 py-1 text-sm bg-rose-50 text-rose-700 hover:bg-rose-100 rounded-md transition-colors disabled:opacity-50"
                >
                  {deletingId === biz.id ? t("bizList.deleting") : t("bizList.delete")}
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
