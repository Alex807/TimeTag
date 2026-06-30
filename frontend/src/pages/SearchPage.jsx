import { useCallback, useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { searchServices } from "../api/businessApi";
import { recordSearch } from "../utils/searchHistory";
import { categoryName, formatDuration, formatPriceRange, PRICE_CURRENCY } from "../utils/format";
import SearchBar from "../components/SearchBar";
import LanguageSwitcher from "../components/LanguageSwitcher";
import { useLanguage } from "../context/LanguageContext";

// The search criteria carried in the URL (so results are shareable and the back button works).
const criteriaFromParams = (sp) => ({
  q: sp.get("q") || undefined,
  category: sp.get("category") || undefined,
  location: sp.get("location") || undefined,
  date: sp.get("date") || undefined,
  from: sp.get("from") || undefined,
  to: sp.get("to") || undefined,
});

/**
 * Client service search results: criteria (category + service name + location + time) -> businesses
 * offering matching services. Public — no login required. The search bar at the top edits the URL
 * params; clicking a result opens that business's detail/booking page.
 */
export default function SearchPage() {
  const { t, language } = useLanguage();
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();

  const [results, setResults] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(false);
  const [searched, setSearched] = useState(false);
  // Set when a free-text search returned nothing and we re-ran it without the text: { q, location }.
  const [broadened, setBroadened] = useState(null);

  const runSearch = useCallback(async (criteria) => {
    setLoading(true);
    setError(false);
    setSearched(true);
    setBroadened(null);
    try {
      let data = await searchServices(criteria);
      // Don't dead-end on a too-specific term: if free text matched nothing, drop just the text and
      // show everything else in the same place/time, flagged with a banner. (Time stays applied.)
      if (data.length === 0 && criteria.q) {
        const widened = await searchServices({ ...criteria, q: undefined });
        if (widened.length > 0) {
          data = widened;
          setBroadened({ q: criteria.q, location: criteria.location });
        }
      }
      setResults(data);
    } catch {
      setError(true);
      setResults([]);
    } finally {
      setLoading(false);
    }
  }, []);

  // Run on mount and whenever the URL params change (landing hand-off + every resubmit).
  useEffect(() => {
    runSearch(criteriaFromParams(searchParams));
  }, [runSearch, searchParams]);

  // Submitting the bar writes the criteria to the URL, which re-triggers the search above.
  const handleSubmit = (criteria) => {
    recordSearch(criteria);
    const params = {};
    Object.entries(criteria).forEach(([key, value]) => {
      if (value) params[key] = value;
    });
    setSearchParams(params);
  };

  return (
    <div className="min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      <div className="max-w-4xl mx-auto px-6 py-8">
        <div className="flex items-center justify-between mb-4">
          <button type="button" onClick={() => navigate("/")} className="text-sm text-slate-500 hover:text-slate-800">
            ← {t("common.home")}
          </button>
          <LanguageSwitcher />
        </div>
        <h1 className="text-3xl font-bold text-slate-900 mb-5">{t("searchpage.title")}</h1>

        <div className="mb-8">
          <SearchBar initial={criteriaFromParams(searchParams)} onSubmit={handleSubmit} />
        </div>

        {loading && <p className="text-slate-600">{t("searchpage.searching")}</p>}
        {!loading && error && (
          <div className="p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t("searchpage.failed")}</div>
        )}
        {!loading && !error && searched && results.length === 0 && (
          <p className="text-slate-600">{t("searchpage.noResults")}</p>
        )}

        {!loading && !error && broadened && results.length > 0 && (
          <div className="mb-4 p-3 bg-amber-50 text-amber-800 border border-amber-200 rounded-lg text-sm">
            {broadened.location
              ? t("searchpage.broadenedIn", { q: broadened.q, city: broadened.location })
              : t("searchpage.broadened", { q: broadened.q })}
          </div>
        )}

        <div className="space-y-4">
          {results.map((result) => {
            const priceRange = formatPriceRange(
              result.matchingServices.map((s) => s.price)
            );
            return (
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
                <div className="min-w-0 flex-1">
                  <div className="flex items-start justify-between gap-3">
                    <p className="font-bold text-slate-900">{result.business.businessName}</p>
                    {priceRange && <p className="text-sm font-semibold text-slate-700 shrink-0">{priceRange}</p>}
                  </div>
                  <div className="flex items-center gap-2 mt-0.5">
                    {result.business.category && (
                      <span className="text-[11px] font-medium text-blue-700 bg-blue-50 border border-blue-100 rounded-full px-2 py-0.5">
                        {categoryName(result.business.category, t)}
                      </span>
                    )}
                    {result.business.address && (
                      <span className="text-xs text-slate-500">
                        {result.business.address.city}, {result.business.address.district}
                      </span>
                    )}
                  </div>
                  <div className="mt-2 space-y-0.5">
                    {result.matchingServices.slice(0, 3).map((s) => (
                      <p key={s.id} className="text-sm text-slate-600">
                        {s.name} · {formatDuration(s.durationMinutes, language)} · {Number(s.price).toFixed(2)} {PRICE_CURRENCY}
                      </p>
                    ))}
                    {result.matchingServices.length > 3 && (
                      <p className="text-xs text-slate-400">{t("searchpage.more", { count: result.matchingServices.length - 3 })}</p>
                    )}
                  </div>
                </div>
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
}
