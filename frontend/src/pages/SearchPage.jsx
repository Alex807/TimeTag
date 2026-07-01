import { lazy, Suspense, useCallback, useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { searchServices } from "../api/businessApi";
import { recordSearch } from "../utils/searchHistory";
import { categoryName, formatDuration, formatPriceRange, PRICE_CURRENCY } from "../utils/format";
import SearchBar from "../components/SearchBar";
import LanguageSwitcher from "../components/LanguageSwitcher";
import { useLanguage } from "../context/LanguageContext";

// Lazy so Leaflet only loads on the results page, not across the rest of the app.
const BusinessMap = lazy(() => import("../components/BusinessMap"));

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
 * params; clicking a result opens that business's detail/booking page. On desktop the results are a
 * two-pane layout: the business cards scroll on the left while a map stays fixed on the right (toggleable).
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
  // Set when the searched city had no businesses and the backend widened to its county: { city, county }.
  const [countyWidened, setCountyWidened] = useState(null);
  // Whether the fixed side map is shown (desktop only). Toggled by the Hide/Show map button.
  const [showMap, setShowMap] = useState(true);

  const runSearch = useCallback(async (criteria) => {
    setLoading(true);
    setError(false);
    setSearched(true);
    setBroadened(null);
    setCountyWidened(null);
    try {
      let resp = await searchServices(criteria);
      let qBroadened = null;
      // Don't dead-end on a too-specific term: if free text matched nothing, drop just the text and
      // show everything else in the same place/time, flagged with a banner. (Time stays applied.)
      if (resp.results.length === 0 && criteria.q) {
        const widened = await searchServices({ ...criteria, q: undefined });
        if (widened.results.length > 0) {
          resp = widened;
          qBroadened = { q: criteria.q, location: criteria.location };
        }
      }
      setResults(resp.results);
      setBroadened(qBroadened);
      // The backend widens an empty city search to that city's county — flag it for a clear banner.
      setCountyWidened(resp.widenedCounty ? { city: criteria.location, county: resp.widenedCounty } : null);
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

  const mapPoints = results
    .map((r) => ({
      id: r.business.id,
      latitude: r.business.latitude,
      longitude: r.business.longitude,
      label: r.business.businessName,
    }))
    .filter((p) => p.latitude != null && p.longitude != null);
  const hasMap = mapPoints.length > 0;
  const mapVisible = showMap && hasMap;

  return (
    // Full-viewport height, no page scroll: only the left list scrolls; the map stays fixed on the right.
    <div className="flex h-screen flex-col overflow-hidden bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      {/* Top bar — stays put */}
      <div className="shrink-0 px-6 pt-5">
        <div className="mb-4 flex items-center justify-between">
          <button type="button" onClick={() => navigate("/")} className="text-sm text-slate-500 hover:text-slate-800">
            ← {t("common.home")}
          </button>
          <div className="flex items-center gap-2">
            {hasMap && (
              <button
                type="button"
                onClick={() => setShowMap((v) => !v)}
                className="hidden lg:inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white/80 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-white transition-colors"
              >
                <svg className="h-4 w-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
                  <path d="M9 3 3 6v15l6-3 6 3 6-3V3l-6 3-6-3Z" />
                  <path d="M9 3v15M15 6v15" />
                </svg>
                {showMap ? t("searchpage.hideMap") : t("searchpage.showMap")}
              </button>
            )}
            <LanguageSwitcher />
          </div>
        </div>
        <h1 className="mb-4 text-2xl font-bold text-slate-900">{t("searchpage.title")}</h1>
        <div className="mb-4 max-w-3xl">
          <SearchBar initial={criteriaFromParams(searchParams)} onSubmit={handleSubmit} />
        </div>
      </div>

      {/* Results region — fills the rest of the viewport. Only the left column scrolls. */}
      <div className="flex min-h-0 flex-1 gap-4 px-6 pb-6">
        {/* Left: scrollable business cards */}
        <div className="min-w-0 flex-1 overflow-y-auto pr-1">
          {loading && <p className="text-slate-600">{t("searchpage.searching")}</p>}
          {!loading && error && (
            <div className="p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t("searchpage.failed")}</div>
          )}
          {!loading && !error && searched && results.length === 0 && (
            <p className="text-slate-600">{t("searchpage.noResults")}</p>
          )}

          {!loading && !error && countyWidened && results.length > 0 && (
            <div className="mb-4 p-3 bg-amber-50 text-amber-800 border border-amber-200 rounded-lg text-sm">
              {t("searchpage.widenedToCounty", { city: countyWidened.city, county: countyWidened.county })}
            </div>
          )}
          {!loading && !error && broadened && results.length > 0 && (
            <div className="mb-4 p-3 bg-amber-50 text-amber-800 border border-amber-200 rounded-lg text-sm">
              {broadened.location && !countyWidened
                ? t("searchpage.broadenedIn", { q: broadened.q, city: broadened.location })
                : t("searchpage.broadened", { q: broadened.q })}
            </div>
          )}

          {!loading && !error && results.length > 0 && (
            <div className={`grid grid-cols-1 gap-4 ${mapVisible ? "sm:grid-cols-2" : "sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4"}`}>
              {results.map((result) => {
                const b = result.business;
                const priceRange = formatPriceRange(result.matchingServices.map((s) => s.price));
                return (
                  <div
                    key={b.id}
                    className="bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5 overflow-hidden hover:border-blue-300 transition-colors"
                  >
                    <button
                      type="button"
                      onClick={() => navigate(`/businesses/${b.id}`)}
                      className="block w-full"
                      aria-label={b.businessName}
                    >
                      {b.businessLogo ? (
                        <img
                          src={b.businessLogo}
                          alt={b.businessName}
                          className="w-full h-40 object-cover"
                          referrerPolicy="no-referrer"
                        />
                      ) : (
                        <div className="w-full h-40 bg-gradient-to-br from-blue-50 to-indigo-100" />
                      )}
                    </button>
                    <div className="p-4">
                      <div className="flex items-start justify-between gap-3">
                        <button
                          type="button"
                          onClick={() => navigate(`/businesses/${b.id}`)}
                          className="text-left font-bold text-slate-900 hover:text-blue-700 transition-colors"
                        >
                          {b.businessName}
                        </button>
                        {priceRange && <p className="text-sm font-semibold text-slate-700 shrink-0">{priceRange}</p>}
                      </div>
                      {b.address && (
                        <p className="text-sm text-slate-500 mt-0.5">
                          {b.address.streetName} {b.address.streetNumber}, {b.address.city}
                        </p>
                      )}
                      {b.category && (
                        <p className="text-xs text-slate-500 mt-0.5">{categoryName(b.category, t)}</p>
                      )}
                      <div className="mt-3 space-y-2">
                        {result.matchingServices.slice(0, 2).map((s) => (
                          <div
                            key={s.id}
                            className="flex items-center justify-between gap-3 rounded-xl bg-slate-50 border border-slate-100 px-3 py-2"
                          >
                            <div className="min-w-0">
                              <p className="text-sm font-medium text-slate-800 truncate">{s.name}</p>
                              <p className="text-xs text-slate-500">{formatDuration(s.durationMinutes, language)}</p>
                            </div>
                            <p className="text-sm font-semibold text-slate-700 shrink-0">
                              {Number(s.price).toFixed(2)} {PRICE_CURRENCY}
                            </p>
                          </div>
                        ))}
                      </div>
                      {result.matchingServices.length > 2 && (
                        <button
                          type="button"
                          onClick={() => navigate(`/businesses/${b.id}`)}
                          className="mt-3 text-sm font-medium text-blue-600 hover:underline"
                        >
                          {t("searchpage.viewOther", { count: result.matchingServices.length - 2 })}
                        </button>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Right: fixed, full-height map (desktop only, toggleable) */}
        {mapVisible && (
          <aside className="hidden lg:block w-[42%] shrink-0">
            <Suspense fallback={<div className="h-full w-full rounded-2xl bg-white/60 border border-blue-200/60 animate-pulse" />}>
              <BusinessMap points={mapPoints} heightClass="h-full" onSelect={(p) => navigate(`/businesses/${p.id}`)} />
            </Suspense>
          </aside>
        )}
      </div>
    </div>
  );
}
