import { useEffect, useState } from "react";
import { getMyBusinesses, deleteBusiness } from "../api/businessApi";

export default function BusinessList({ ownerEmail, onSelectBusiness, onDeleteSuccess }) {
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
    return <p className="text-gray-500">Loading businesses...</p>;
  }

  return (
    <div className="max-w-3xl mx-auto">
      <h2 className="text-2xl font-bold text-gray-800 mb-6">My Businesses</h2>

      {error && (
        <div className="mb-4 p-3 bg-red-100 text-red-800 rounded-lg text-sm">{error}</div>
      )}
      {successMsg && (
        <div className="mb-4 p-3 bg-green-100 text-green-800 rounded-lg text-sm">{successMsg}</div>
      )}

      {businesses.length === 0 ? (
        <p className="text-gray-500">You have no businesses registered yet.</p>
      ) : (
        <div className="space-y-4">
          {businesses.map((biz) => (
            <div
              key={biz.id}
              className="flex items-center justify-between p-4 bg-white border border-gray-200 rounded-lg"
            >
              <div>
                <p className="font-bold text-gray-800">{biz.businessName}</p>
                <p className="text-sm text-gray-600">
                  {biz.businessCategory} · {biz.primaryEmail} · {biz.currency}
                </p>
                <p className="text-xs text-gray-400">
                  Created: {new Date(biz.createdAt).toLocaleDateString("en-US", { year: "numeric", month: "long", day: "numeric" })}
                </p>
              </div>
              <div className="flex gap-2">
                <button
                  onClick={() => onSelectBusiness(biz)}
                  className="px-3 py-1 text-sm bg-blue-100 text-blue-700 hover:bg-blue-200 rounded transition-colors"
                >
                  Edit
                </button>
                <button
                  onClick={() => handleDelete(biz)}
                  disabled={deletingId === biz.id}
                  className="px-3 py-1 text-sm bg-red-100 text-red-700 hover:bg-red-200 rounded transition-colors disabled:opacity-50"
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
