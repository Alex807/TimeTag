import { useCallback, useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { searchServices } from "../api/businessApi";
import { categoryLabel, formatDuration, SERVICE_CATEGORIES } from "../utils/format";

/**
 * Client service search: text + category -> businesses offering matching services. Clicking a
 * result opens that business's detail/booking page.
 */
export default function SearchPage() {
  const navigate = useNavigate();
  const { token } = useAuth();
  const [searchParams] = useSearchParams();

  const [q, setQ] = useState(searchParams.get("q") || "");
  const [category, setCategory] = useState(searchParams.get("category") || "");
  const [results, setResults] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [searched, setSearched] = useState(false);

  useEffect(() => {
    if (!token) navigate("/");
  }, [token, navigate]);

  const runSearch = useCallback(async (text, cat) => {
    setLoading(true);
    setError("");
    setSearched(true);
    try {
      setResults(await searchServices(text || undefined, cat || undefined));
    } catch {
      setError("Search failed. Please try again.");
      setResults([]);
    } finally {
      setLoading(false);
    }
  }, []);

  // Run once on mount if the URL already carried a query (e.g. from the landing page).
  useEffect(() => {
    if (searchParams.get("q") || searchParams.get("category")) {
      runSearch(searchParams.get("q") || "", searchParams.get("category") || "");
    }
  }, [runSearch, searchParams]);

  const handleSubmit = (e) => {
    e.preventDefault();
    runSearch(q, category);
  };

  if (!token) return null;

  return (
    <div className="min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      <div className="max-w-3xl mx-auto px-6 py-8">
        <button type="button" onClick={() => navigate("/")} className="text-sm text-slate-500 hover:text-slate-800 mb-4">
          ← Home
        </button>
        <h1 className="text-3xl font-bold text-slate-900 mb-5">Find a service</h1>

        <form onSubmit={handleSubmit} className="flex flex-col sm:flex-row gap-2 mb-6">
          <input
            type="text"
            value={q}
            onChange={(e) => setQ(e.target.value)}
            placeholder="Search a service (e.g. haircut)"
            className="flex-1 border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
          />
          <select
            value={category}
            onChange={(e) => setCategory(e.target.value)}
            className="border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
          >
            <option value="">All categories</option>
            {SERVICE_CATEGORIES.map((c) => (
              <option key={c} value={c}>{categoryLabel(c)}</option>
            ))}
          </select>
          <button
            type="submit"
            className="py-2 px-5 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-lg transition-colors"
          >
            Search
          </button>
        </form>

        {loading && <p className="text-slate-600">Searching...</p>}
        {!loading && error && (
          <div className="p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{error}</div>
        )}
        {!loading && !error && searched && results.length === 0 && (
          <p className="text-slate-600">No businesses found. Try a different search.</p>
        )}

        <div className="space-y-4">
          {results.map((result) => (
            <button
              key={result.business.id}
              type="button"
              onClick={() => navigate(`/businesses/${result.business.id}`)}
              className="w-full text-left flex gap-4 p-4 bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5 hover:border-blue-300 transition-colors"
            >
              {result.business.businessLogo ? (
                <img
                  src={result.business.businessLogo}
                  alt={result.business.businessName}
                  className="w-16 h-16 rounded-xl object-cover border border-blue-100"
                  referrerPolicy="no-referrer"
                />
              ) : (
                <div className="w-16 h-16 rounded-xl bg-blue-50 border border-blue-100" />
              )}
              <div className="min-w-0">
                <p className="font-bold text-slate-900">{result.business.businessName}</p>
                {result.business.address && (
                  <p className="text-xs text-slate-500">
                    {result.business.address.city}, {result.business.address.country}
                  </p>
                )}
                <div className="mt-2 space-y-0.5">
                  {result.matchingServices.slice(0, 3).map((s) => (
                    <p key={s.id} className="text-sm text-slate-600">
                      {s.name} · {formatDuration(s.durationMinutes)} · {Number(s.price).toFixed(2)} {result.business.currency}
                    </p>
                  ))}
                  {result.matchingServices.length > 3 && (
                    <p className="text-xs text-slate-400">+{result.matchingServices.length - 3} more</p>
                  )}
                </div>
              </div>
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}
