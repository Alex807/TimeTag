import { useEffect, useState } from "react";
import { getMyBusinesses, deleteBusiness } from "../api/businessApi";

export default function BusinessList({ 
    ownerEmail, onSelectBusiness, onDeleteSuccess 
  }) {
  const [businesses, setBusinesses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [deletingId, setDeletingId] = useState(null);
  const [successMsg, setSuccessMsg] = useState("");

  const fetchBusinesses = async () => {
    setLoading(true);
    setError("");
    try {
      const data = await getMyBusinesses(ownerEmail);
      setBusinesses(data);
    } catch {
      setError("Failed to load businesses.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchBusinesses();
  }, [ownerEmail]);



  const handleDelete = async (business) => {
    const confirmed = window.confirm(
      `Are you sure you want to delete ${business.businessName}? This action cannot be undone.`
    );
    if (!confirmed) return;

    setDeletingId(business.id);
    setSuccessMsg("");  
    try {
      await deleteBusiness(business.id, ownerEmail);
      setSuccessMsg(`"${business.businessName}" deleted successfully.`);
      onDeleteSuccess();
      fetchBusinesses();
    } catch (err) {
      const status = err.response?.status;
      if (status === 403) setError("You do not have permission to delete this business.");
      else if (status === 404) setError("Business not found.");
      else setError("An unexpected error occurred.");
    } finally {
      setDeletingId(null);
    }
  };

  if (loading) {
    return <p className="text-slate-600">Loading businesses...</p>;
  }

  return (
    <div className="max-w-3xl mx-auto">
      <div className="mb-6 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
        <h2 className="text-2xl font-bold text-slate-900">My Businesses</h2>
        <p className="text-sm text-slate-600 mt-1">Manage each business from a polished office-style panel.</p>
      </div>

      {error && (
        <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">{error}</div>
      )}
      {successMsg && (
        <div className="mb-4 p-3 bg-emerald-50 text-emerald-800 border border-emerald-200 rounded-lg text-sm shadow-sm">{successMsg}</div>
      )}

      {businesses.length === 0 ? (
        <p className="text-slate-600">You have no businesses registered yet.</p>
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
                  {biz.businessCategory} · {biz.primaryEmail} · {biz.currency}
                </p>
                <p className="text-xs text-slate-500">
                  Created: {new Date(biz.createdAt).toLocaleDateString("en-US", { year: "numeric", month: "long", day: "numeric" })}
                </p>
              </div>
              <div className="flex gap-2">
                <button
                  onClick={() => onSelectBusiness(biz)}
                  className="px-3 py-1 text-sm bg-blue-50 text-blue-800 hover:bg-blue-100 rounded-md transition-colors"
                >
                  Edit
                </button>
                <button
                  onClick={() => handleDelete(biz)}
                  disabled={deletingId === biz.id}
                  className="px-3 py-1 text-sm bg-rose-50 text-rose-700 hover:bg-rose-100 rounded-md transition-colors disabled:opacity-50"
                >
                  {deletingId === biz.id ? "Deleting..." : "Delete"}
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
