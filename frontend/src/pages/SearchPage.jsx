import { lazy, Suspense, useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { searchServices, getBusinessReviewSummary } from "../api/businessApi";
import { recordSearch } from "../utils/searchHistory";
import { categoryName, formatDuration, formatDistance, haversineMeters, PRICE_CURRENCY } from "../utils/format";
import SearchBar from "../components/SearchBar";
import LanguageSwitcher from "../components/LanguageSwitcher";
import BusinessGalleryCarousel from "../components/BusinessGalleryCarousel";
import Avatar from "../components/Avatar";
import StarRating from "../components/StarRating";
import { useLanguage } from "../context/LanguageContext";
import { useAuth } from "../context/AuthContext";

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

// The combinable sort criteria offered in the Filters dropdown. Selected keys are applied as a layered
// (multi-key) sort in the order the user picks them — the first is primary, the rest are tie-breakers.
const SORT_OPTIONS = [
  { key: "priceLow", label: "filters.priceLow" },
  { key: "priceHigh", label: "filters.priceHigh" },
  { key: "rating", label: "filters.rating" },
  { key: "nearest", label: "filters.nearest" },
  { key: "az", label: "filters.az" },
];

/**
 * Client service search results: criteria (category + service name + location + time) -> businesses
 * offering matching services. Public — no login required. The search bar at the top edits the URL
 * params; clicking a result opens that business's detail/booking page. On desktop the results are a
 * two-pane layout: the business cards scroll on the left while a map stays fixed on the right (toggleable).
 */
export default function SearchPage() {
  const { t, language } = useLanguage();
  const { token, user, account } = useAuth();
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
  // Aggregate rating per business id ({ averageRating, reviewCount }), loaded best-effort for the cards.
  const [ratings, setRatings] = useState({});
  // Filters/sort: the dropdown open state, the active sort keys (in priority order), and the client's
  // current location — obtained on demand when "Nearest to me" is picked, then kept for the session.
  const [filtersOpen, setFiltersOpen] = useState(false);
  const [activeSorts, setActiveSorts] = useState([]);
  const [userLocation, setUserLocation] = useState(null);
  const [locating, setLocating] = useState(false);
  const [locationError, setLocationError] = useState(null);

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

  // Load the businesses' aggregate ratings in parallel (best-effort) so the cards can show stars.
  // Runs whenever the result set changes; a failed lookup just leaves that card without a rating.
  useEffect(() => {
    if (results.length === 0) {
      setRatings({});
      return;
    }
    let cancelled = false;
    Promise.all(
      results.map((r) =>
        getBusinessReviewSummary(r.business.id)
          .then((s) => [r.business.id, s])
          .catch(() => [r.business.id, null])
      )
    ).then((pairs) => {
      if (cancelled) return;
      const map = {};
      pairs.forEach(([id, s]) => {
        if (s) map[id] = s;
      });
      setRatings(map);
    });
    return () => {
      cancelled = true;
    };
  }, [results]);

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

  // Attach the client-distance to each result (when a location is known) and apply the active sort chain.
  const sortedResults = useMemo(() => {
    const withDistance = results.map((r) => {
      const b = r.business;
      const distanceMeters =
        userLocation && b.latitude != null && b.longitude != null
          ? haversineMeters(userLocation.lat, userLocation.lng, b.latitude, b.longitude)
          : null;
      return { ...r, distanceMeters };
    });
    if (activeSorts.length === 0) return withDistance;

    const minPrice = (r) => {
      const nums = r.matchingServices.map((s) => Number(s.price)).filter((n) => !Number.isNaN(n));
      return nums.length ? Math.min(...nums) : Infinity;
    };
    const ratingOf = (r) => ratings[r.business.id]?.averageRating ?? -1;
    const comparators = {
      priceLow: (a, b) => minPrice(a) - minPrice(b),
      priceHigh: (a, b) => minPrice(b) - minPrice(a),
      rating: (a, b) => ratingOf(b) - ratingOf(a),
      nearest: (a, b) => (a.distanceMeters ?? Infinity) - (b.distanceMeters ?? Infinity),
      az: (a, b) => (a.business.businessName || "").localeCompare(b.business.businessName || "", language),
    };
    const chain = activeSorts.map((k) => comparators[k]).filter(Boolean);
    return [...withDistance].sort((a, b) => {
      for (const cmp of chain) {
        const res = cmp(a, b);
        if (res !== 0) return res;
      }
      return 0;
    });
  }, [results, activeSorts, ratings, userLocation, language]);

  // Ask the browser for the client's position (only when they pick "Nearest to me"). On success we keep
  // the coords for the session and enable the nearest sort; on denial we surface a friendly message.
  const requestLocation = () => {
    if (!("geolocation" in navigator)) {
      setLocationError(t("searchpage.locationDenied"));
      return;
    }
    setLocating(true);
    setLocationError(null);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setUserLocation({ lat: pos.coords.latitude, lng: pos.coords.longitude });
        setActiveSorts((prev) => (prev.includes("nearest") ? prev : [...prev, "nearest"]));
        setLocating(false);
      },
      () => {
        setLocationError(t("searchpage.locationDenied"));
        setLocating(false);
      },
      { enableHighAccuracy: false, timeout: 10000, maximumAge: 300000 }
    );
  };

  // Toggle a sort criterion. Picking "Nearest to me" first needs a location. Price low/high are the same
  // dimension, so selecting one clears the other. Keys accumulate in tap order = priority order.
  const toggleSort = (key) => {
    setLocationError(null);
    if (key === "nearest" && !activeSorts.includes("nearest")) {
      if (userLocation) setActiveSorts((prev) => [...prev, "nearest"]);
      else requestLocation();
      return;
    }
    setActiveSorts((prev) => {
      if (prev.includes(key)) return prev.filter((k) => k !== key);
      let next = [...prev, key];
      if (key === "priceLow") next = next.filter((k) => k !== "priceHigh");
      if (key === "priceHigh") next = next.filter((k) => k !== "priceLow");
      return next;
    });
  };

  const clearSorts = () => setActiveSorts([]);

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
            <LanguageSwitcher />
            {token && (
              <button
                type="button"
                onClick={() => navigate("/account")}
                aria-label={t("account.title")}
                className="rounded-full focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-400 cursor-pointer"
              >
                <Avatar
                  imageUrl={account?.imageUrl || user?.picture}
                  firstName={account?.firstName}
                  lastName={account?.lastName}
                  alt={user?.name}
                  className="h-8 w-8 rounded-full border border-slate-300 text-xs"
                />
              </button>
            )}
          </div>
        </div>
        <h1 className="mb-4 text-2xl font-bold text-slate-900">{t("searchpage.title")}</h1>
        {/* Search bar with the Filters + map toggle right beside it. */}
        <div className="mb-4 flex flex-wrap items-center gap-3">
          <div className="min-w-0 flex-1 max-w-3xl">
            <SearchBar initial={criteriaFromParams(searchParams)} onSubmit={handleSubmit} />
          </div>
          {!loading && !error && results.length > 0 && (
            <div className="flex items-center gap-2 shrink-0">
              {/* Filters: a dropdown of combinable sort criteria (price, rating, distance, name). */}
              <div className="relative">
                <button
                  type="button"
                  onClick={() => setFiltersOpen((o) => !o)}
                  className={`inline-flex items-center gap-1.5 rounded-full border px-4 py-1.5 text-sm font-medium transition-colors ${
                    activeSorts.length > 0
                      ? "border-indigo-300 bg-indigo-50 text-indigo-700"
                      : "border-slate-300 bg-white/80 text-slate-700 hover:bg-white"
                  }`}
                >
                  <svg className="h-4 w-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                    <line x1="21" y1="4" x2="14" y2="4" />
                    <line x1="10" y1="4" x2="3" y2="4" />
                    <line x1="21" y1="12" x2="12" y2="12" />
                    <line x1="8" y1="12" x2="3" y2="12" />
                    <line x1="21" y1="20" x2="16" y2="20" />
                    <line x1="12" y1="20" x2="3" y2="20" />
                    <line x1="14" y1="2" x2="14" y2="6" />
                    <line x1="8" y1="10" x2="8" y2="14" />
                    <line x1="16" y1="18" x2="16" y2="22" />
                  </svg>
                  {t("searchpage.filters")}
                  {activeSorts.length > 0 && (
                    <span className="ml-0.5 inline-flex h-5 min-w-[1.25rem] items-center justify-center rounded-full bg-indigo-600 px-1 text-xs font-semibold text-white">
                      {activeSorts.length}
                    </span>
                  )}
                </button>
                {filtersOpen && (
                  <>
                    <div className="fixed inset-0 z-40" onClick={() => setFiltersOpen(false)} />
                    <div className="absolute right-0 z-50 mt-2 w-64 rounded-xl border border-slate-200 bg-white p-3 shadow-xl">
                      <div className="mb-2 flex items-center justify-between">
                        <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{t("filters.sortBy")}</p>
                        {activeSorts.length > 0 && (
                          <button type="button" onClick={clearSorts} className="text-xs text-slate-500 hover:text-slate-700">
                            {t("filters.clear")}
                          </button>
                        )}
                      </div>
                      <div className="space-y-1">
                        {SORT_OPTIONS.map((opt) => {
                          const order = activeSorts.indexOf(opt.key);
                          const active = order !== -1;
                          return (
                            <button
                              key={opt.key}
                              type="button"
                              onClick={() => toggleSort(opt.key)}
                              className={`flex w-full items-center justify-between rounded-lg px-3 py-2 text-sm transition-colors ${
                                active ? "bg-indigo-50 text-indigo-700" : "text-slate-700 hover:bg-slate-50"
                              }`}
                            >
                              <span>{t(opt.label)}</span>
                              {active ? (
                                <span className="inline-flex h-5 w-5 items-center justify-center rounded-full bg-indigo-600 text-xs font-semibold text-white">
                                  {order + 1}
                                </span>
                              ) : opt.key === "nearest" && locating ? (
                                <span className="text-xs text-slate-400">…</span>
                              ) : null}
                            </button>
                          );
                        })}
                      </div>
                      {locationError && <p className="mt-2 text-xs text-rose-500">{locationError}</p>}
                      <p className="mt-2 text-[11px] leading-snug text-slate-400">{t("filters.combineHint")}</p>
                    </div>
                  </>
                )}
              </div>
              {hasMap && (
                <button
                  type="button"
                  onClick={() => setShowMap((v) => !v)}
                  className="hidden lg:inline-flex items-center gap-1.5 rounded-full border border-slate-300 bg-white/80 px-4 py-1.5 text-sm font-medium text-slate-700 hover:bg-white transition-colors"
                >
                  <svg className="h-4 w-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
                    <path d="M9 3 3 6v15l6-3 6 3 6-3V3l-6 3-6-3Z" />
                    <path d="M9 3v15M15 6v15" />
                  </svg>
                  {showMap ? t("searchpage.hideMap") : t("searchpage.showMap")}
                </button>
              )}
            </div>
          )}
        </div>

        {/* Result count, under the search row. */}
        {!loading && !error && results.length > 0 && (
          <p className="mb-4 text-sm text-slate-500">{t("searchpage.results", { count: results.length })}</p>
        )}
      </div>

      {/* Results region — fills the rest of the viewport. Only the left column scrolls. */}
      <div className="flex min-h-0 flex-1 gap-4 px-6 pb-6">
        {/* Left: scrollable business cards */}
        <div className="min-w-0 flex-1 overflow-y-auto pr-1 no-scrollbar">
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
            <div className={`grid grid-cols-1 gap-4 ${mapVisible ? "sm:grid-cols-2" : "sm:grid-cols-2 lg:grid-cols-3 max-w-6xl mx-auto"}`}>
              {sortedResults.map((result) => {
                const b = result.business;
                return (
                  <div
                    key={b.id}
                    onClick={() => navigate(`/businesses/${b.id}`)}
                    className="bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5 overflow-hidden hover:border-blue-300 transition-colors cursor-pointer"
                  >
                    {/* Image area — a click bubbles to the card (which navigates); the carousel
                        arrows/dots stopPropagation so they only cycle images. */}
                    <div className="block w-full">
                      <BusinessGalleryCarousel
                        images={b.galleryImages || []}
                        logo={b.businessLogo}
                        name={b.businessName}
                        frameClass="aspect-[16/10]"
                        showLogo={false}
                      />
                    </div>
                    <div className="p-4">
                      <div className="flex items-start justify-between gap-3">
                        <button
                          type="button"
                          onClick={(e) => { e.stopPropagation(); navigate(`/businesses/${b.id}`); }}
                          className="text-left font-bold text-slate-900 hover:text-blue-700 transition-colors"
                        >
                          {b.businessName}
                        </button>
                        {/* Round business logo — moved here from the image overlay. */}
                        <div className="h-12 w-12 shrink-0 overflow-hidden rounded-full bg-white shadow-md ring-2 ring-white">
                          {b.businessLogo ? (
                            <img src={b.businessLogo} alt={b.businessName} className="h-full w-full object-cover" referrerPolicy="no-referrer" />
                          ) : (
                            <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-blue-500 to-indigo-600 text-sm font-bold text-white">
                              {b.businessName?.trim()?.charAt(0)?.toUpperCase() || "?"}
                            </div>
                          )}
                        </div>
                      </div>
                      {(result.distanceMeters != null || b.address) && (
                        <p className="text-sm text-slate-500 mt-0.5">
                          {result.distanceMeters != null && (
                            <span className="font-medium text-slate-600">{formatDistance(result.distanceMeters)}</span>
                          )}
                          {result.distanceMeters != null && b.address && " · "}
                          {b.address && `${b.address.streetName} ${b.address.streetNumber}, ${b.address.city}`}
                        </p>
                      )}
                      {b.category && (
                        <p className="text-xs text-slate-500 mt-0.5">{categoryName(b.category, t)}</p>
                      )}
                      {ratings[b.id] && ratings[b.id].reviewCount > 0 && (
                        <div className="mt-1 flex items-center gap-1.5">
                          <StarRating value={ratings[b.id].averageRating} size="text-sm" />
                          <span className="text-xs text-slate-500">
                            {ratings[b.id].averageRating.toFixed(1)} ·{" "}
                            {t(ratings[b.id].reviewCount === 1 ? "reviews.countOne" : "reviews.count", {
                              count: ratings[b.id].reviewCount,
                            })}
                          </span>
                        </div>
                      )}
                      <div className="mt-3 space-y-2">
                        {result.matchingServices.slice(0, 2).map((s) => (
                          <button
                            key={s.id}
                            type="button"
                            onClick={(e) => { e.stopPropagation(); navigate(`/book/${b.id}?serviceId=${s.id}`); }}
                            className="flex w-full items-center justify-between gap-3 rounded-xl bg-slate-50 border border-slate-100 px-3 py-2 text-left hover:bg-slate-100 hover:border-slate-200 transition-colors"
                          >
                            <span className="min-w-0">
                              <span className="block text-sm font-medium text-slate-800 truncate">{s.name}</span>
                              <span className="block text-xs text-slate-500">{formatDuration(s.durationMinutes, language)}</span>
                            </span>
                            <span className="text-sm font-semibold text-slate-700 shrink-0">
                              {Number(s.price).toFixed(2)} {PRICE_CURRENCY}
                            </span>
                          </button>
                        ))}
                      </div>
                      {result.matchingServices.length > 2 && (
                        <button
                          type="button"
                          onClick={(e) => { e.stopPropagation(); navigate(`/businesses/${b.id}`); }}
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

        {/* Right: fixed, full-height map (desktop only). Toggled from the Show/Hide map button in the
            toolbar under the search box. */}
        {mapVisible && (
          <aside className="hidden lg:block w-[50%] shrink-0">
            <Suspense fallback={<div className="h-full w-full rounded-2xl bg-white/60 border border-blue-200/60 animate-pulse" />}>
              <BusinessMap
                points={mapPoints}
                userLocation={userLocation ? { latitude: userLocation.lat, longitude: userLocation.lng, label: t("map.youAreHere") } : null}
                heightClass="h-full"
                onSelect={(p) => navigate(`/businesses/${p.id}`)}
              />
            </Suspense>
          </aside>
        )}
      </div>
    </div>
  );
}
