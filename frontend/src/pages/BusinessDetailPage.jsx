import { lazy, Suspense, useEffect, useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import {
  getBusinessProfile,
  getBusinessServices,
  getBusinessReviews,
  getBusinessReviewSummary,
} from "../api/businessApi";
import { categoryName, formatDateLong, formatDuration, PRICE_CURRENCY } from "../utils/format";
import BusinessGalleryCarousel from "../components/BusinessGalleryCarousel";
import StarRating from "../components/StarRating";
import Avatar from "../components/Avatar";
import LoginModal from "../components/LoginModal";
import { useLanguage } from "../context/LanguageContext";
import { useAuth } from "../context/AuthContext";

// Lazy so the ~160 kB Leaflet map only loads when a client actually opens a business page.
const BusinessMap = lazy(() => import("../components/BusinessMap"));

/**
 * A business's public page (browsable without login). Two columns: on the left the gallery sits above
 * the service list (filterable by category, each with a "Book" button); on the right a sticky sidebar
 * holds the business card ("Book now" + address) with the location map tucked underneath it. Booking
 * routes lead into the wizard, which still requires sign-in.
 */
export default function BusinessDetailPage() {
  const { businessId } = useParams();
  const navigate = useNavigate();
  const { t, language } = useLanguage();
  const { token } = useAuth();

  const [business, setBusiness] = useState(null);
  const [services, setServices] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [activeCategory, setActiveCategory] = useState("ALL");
  const [summary, setSummary] = useState(null);
  const [reviews, setReviews] = useState([]);
  // When a signed-out visitor taps "Book", hold the intended booking URL and open the sign-in modal on
  // this page; after login we continue straight to that URL (the booking wizard's next step).
  const [pendingBookingUrl, setPendingBookingUrl] = useState(null);

  useEffect(() => {
    let cancelled = false;
    const load = async () => {
      setLoading(true);
      setError(false);
      try {
        const [biz, svcs] = await Promise.all([
          getBusinessProfile(businessId),
          getBusinessServices(businessId),
        ]);
        if (cancelled) return;
        setBusiness(biz);
        setServices(svcs);
        // Ratings are best-effort: a failure here must not break the business page.
        getBusinessReviewSummary(businessId).then((s) => { if (!cancelled) setSummary(s); }).catch(() => {});
        getBusinessReviews(businessId).then((r) => { if (!cancelled) setReviews(r); }).catch(() => {});
      } catch {
        if (!cancelled) setError(true);
      } finally {
        if (!cancelled) setLoading(false);
      }
    };
    load();
    return () => {
      cancelled = true;
    };
  }, [businessId]);

  const categories = useMemo(() => {
    const seen = [];
    services.forEach((s) => {
      if (!seen.includes(s.category)) seen.push(s.category);
    });
    return seen;
  }, [services]);

  const visible = activeCategory === "ALL" ? services : services.filter((s) => s.category === activeCategory);

  const mapsUrl = business?.address
    ? `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(
        `${business.address.streetName} ${business.address.streetNumber}, ${business.address.city}, ${business.address.district}`
      )}`
    : null;

  // Booking requires sign-in. If already logged in, go straight to the wizard; otherwise pop the
  // sign-in modal on this page and continue to the same URL once the visitor is in.
  const goToBooking = (serviceId) => {
    const url = serviceId ? `/book/${business.id}?serviceId=${serviceId}` : `/book/${business.id}`;
    if (token) navigate(url);
    else setPendingBookingUrl(url);
  };

  return (
    <div className="min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      <div className="max-w-5xl mx-auto px-6 py-8">
        <button type="button" onClick={() => navigate(-1)} className="text-sm text-slate-500 hover:text-slate-800 mb-4">
          ← {t("common.back")}
        </button>

        {loading && <p className="text-slate-600">{t("common.loading")}</p>}
        {!loading && error && (
          <div className="p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t("biz.couldNotLoad")}</div>
        )}

        {!loading && !error && business && (
          <div className="grid grid-cols-1 lg:grid-cols-[1fr_22rem] gap-8 items-start">
            {/* Left column: gallery on top, then the service list */}
            <div>
              {business.galleryImages?.length > 0 && (
                <div className="mb-6 overflow-hidden rounded-2xl border border-blue-200/60 shadow-lg shadow-blue-950/5">
                  <BusinessGalleryCarousel
                    images={business.galleryImages}
                    logo={business.businessLogo}
                    name={business.businessName}
                    frameClass="aspect-[16/9]"
                  />
                </div>
              )}

              <h2 className="text-xl font-bold text-slate-900 mb-4">{t("biz.services")}</h2>

              <div className="flex flex-wrap gap-2 mb-5">
                <Chip active={activeCategory === "ALL"} onClick={() => setActiveCategory("ALL")}>{t("biz.all")}</Chip>
                {categories.map((c) => (
                  <Chip key={c} active={activeCategory === c} onClick={() => setActiveCategory(c)}>
                    {categoryName(c, t)}
                  </Chip>
                ))}
              </div>

              {visible.length === 0 ? (
                <p className="text-slate-600">{t("biz.noServices")}</p>
              ) : (
                <div className="space-y-3">
                  {visible.map((service) => (
                    <div
                      key={service.id}
                      className="flex items-center justify-between gap-4 p-4 bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5"
                    >
                      <div className="min-w-0">
                        <p className="font-semibold text-slate-900">{service.name}</p>
                        <p className="text-sm text-slate-500 mt-0.5">{formatDuration(service.durationMinutes, language)}</p>
                        {service.description && (
                          <p className="text-sm text-slate-500 mt-2 line-clamp-2">{service.description}</p>
                        )}
                        <p className="font-semibold text-slate-900 mt-2">
                          {Number(service.price).toFixed(2)} {PRICE_CURRENCY}
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() => goToBooking(service.id)}
                        className="shrink-0 px-5 py-2 rounded-full border border-slate-300 text-sm font-medium text-slate-800 hover:bg-slate-50 transition-colors"
                      >
                        {t("biz.book")}
                      </button>
                    </div>
                  ))}
                </div>
              )}

              <div className="mt-8">
                <h2 className="text-xl font-bold text-slate-900 mb-4">{t("reviews.title")}</h2>
                {reviews.length === 0 ? (
                  <p className="text-slate-500 text-sm">{t("biz.noReviews")}</p>
                ) : (
                  <div className="space-y-3">
                    {reviews.map((r) => (
                      <div
                        key={r.id}
                        className="p-4 bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5"
                      >
                        <div className="flex items-center justify-between gap-3">
                          <div className="flex items-center gap-2 min-w-0">
                            <Avatar
                              imageUrl={r.clientImageUrl}
                              firstName={r.clientName}
                              alt={r.clientName}
                              className="h-9 w-9 rounded-full shrink-0 text-xs"
                            />
                            <p className="font-semibold text-slate-900 truncate">{r.clientName || t("reviews.anonymous")}</p>
                          </div>
                          <StarRating value={r.rating} size="text-sm" />
                        </div>
                        <p className="text-xs text-slate-400 mt-0.5">
                          {t("reviews.forProfessional", { name: r.employeeName })} · {r.serviceName} ·{" "}
                          {formatDateLong(new Date(r.createdAt), language)}
                        </p>
                        {r.comment && <p className="text-sm text-slate-600 mt-2">{r.comment}</p>}
                        {r.ownerReply && (
                          <div className="mt-3 flex items-start gap-2 rounded-xl bg-blue-50/60 border border-blue-100 p-3">
                            <Avatar
                              imageUrl={business.businessLogo}
                              firstName={business.businessName}
                              alt={business.businessName}
                              className="h-8 w-8 rounded-full shrink-0 text-xs ring-1 ring-blue-200"
                            />
                            <p className="text-sm text-slate-700">{r.ownerReply}</p>
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>

            {/* Right column (sticky): business card on top, location map underneath it */}
            <aside className="lg:sticky lg:top-6 space-y-6">
              <div className="rounded-2xl bg-white/90 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-6">
                <h1 className="text-2xl font-bold text-slate-900">{business.businessName}</h1>
                {summary && summary.reviewCount > 0 ? (
                  <div className="mt-1 flex items-center gap-1.5">
                    <StarRating value={summary.averageRating} size="text-sm" />
                    <span className="text-sm font-medium text-slate-700">{summary.averageRating.toFixed(1)}</span>
                    <span className="text-sm text-slate-400">
                      {t(summary.reviewCount === 1 ? "reviews.countOne" : "reviews.count", { count: summary.reviewCount })}
                    </span>
                  </div>
                ) : (
                  <p className="text-sm text-slate-400 mt-1">{t("biz.noReviews")}</p>
                )}

                <button
                  type="button"
                  onClick={() => goToBooking()}
                  className="mt-4 w-full py-3 px-4 bg-slate-900 hover:bg-slate-700 text-white font-semibold rounded-full transition-colors shadow-lg shadow-slate-900/10"
                >
                  {t("biz.bookNow")}
                </button>

                {(business.primaryPhoneNumber || business.address) && (
                  <div className="mt-5 pt-5 border-t border-blue-100 text-sm text-slate-600 space-y-1">
                    {business.primaryPhoneNumber && (
                      <a
                        href={`tel:${business.primaryPhoneNumber}`}
                        className="flex items-center gap-2 text-blue-600 hover:text-blue-800"
                      >
                        <span aria-hidden>📞</span>
                        {business.primaryPhoneNumber}
                      </a>
                    )}
                    {business.address && (
                      <>
                        <p className="flex items-start gap-2">
                          <span aria-hidden>📍</span>
                          {business.address.streetName} {business.address.streetNumber}, {business.address.city}, {business.address.district}
                        </p>
                        {mapsUrl && (
                          <a
                            href={mapsUrl}
                            target="_blank"
                            rel="noreferrer"
                            className="inline-block ml-6 text-blue-600 hover:text-blue-800"
                          >
                            {t("biz.getDirections")}
                          </a>
                        )}
                      </>
                    )}
                  </div>
                )}
              </div>

              {business.latitude != null && business.longitude != null && (
                <div className="overflow-hidden rounded-2xl border border-blue-200/60 shadow-lg shadow-blue-950/5">
                  <Suspense fallback={<div className="h-72 w-full bg-white/60 animate-pulse" />}>
                    <BusinessMap
                      points={[{ latitude: business.latitude, longitude: business.longitude, label: business.businessName }]}
                      heightClass="h-72"
                    />
                  </Suspense>
                </div>
              )}
            </aside>
          </div>
        )}
      </div>

      {pendingBookingUrl && (
        <LoginModal
          onClose={() => setPendingBookingUrl(null)}
          onSuccess={() => navigate(pendingBookingUrl)}
        />
      )}
    </div>
  );
}

function Chip({ active, onClick, children }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`px-4 py-1.5 rounded-full text-sm border transition-colors ${
        active
          ? "bg-slate-900 text-white border-slate-900"
          : "bg-white text-slate-700 border-slate-200 hover:border-slate-300"
      }`}
    >
      {children}
    </button>
  );
}
