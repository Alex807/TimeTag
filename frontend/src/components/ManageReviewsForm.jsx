import { useCallback, useEffect, useState } from "react";
import {
  getMyBusinesses,
  getBusinessReviews,
  replyToReview,
  deleteReviewReply,
} from "../api/businessApi";
import { formatDateLong } from "../utils/format";
import { useLanguage } from "../context/LanguageContext";
import StarRating from "./StarRating";
import Avatar from "./Avatar";

/**
 * Owner workspace view: read the reviews left for one of the owner's businesses and publicly reply to
 * each (add / edit / remove). Follows the same shape as the other owner forms — a business selector
 * on top, then the list. The reply endpoints are owner-gated server-side.
 */
export default function ManageReviewsForm({ ownerEmail }) {
  const { t, language } = useLanguage();

  const [businesses, setBusinesses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [selectedBusinessId, setSelectedBusinessId] = useState("");

  const [reviews, setReviews] = useState([]);
  const [loadingReviews, setLoadingReviews] = useState(false);
  const [reviewsError, setReviewsError] = useState("");

  // Per-review reply UI state.
  const [editingId, setEditingId] = useState(null); // review id whose reply box is open
  const [draft, setDraft] = useState(""); // text in the open reply box
  const [savingId, setSavingId] = useState(null);

  // Load the owner's businesses once.
  useEffect(() => {
    const fetchBusinesses = async () => {
      setLoading(true);
      setError("");
      try {
        const data = await getMyBusinesses();
        setBusinesses(data);
        if (data.length > 0) setSelectedBusinessId((current) => current || String(data[0].id));
      } catch {
        setError("svc.loadBusinessesFailed");
      } finally {
        setLoading(false);
      }
    };
    if (ownerEmail) fetchBusinesses();
  }, [ownerEmail]);

  // Load the selected business's reviews.
  const loadReviews = useCallback(async () => {
    if (!selectedBusinessId) {
      setReviews([]);
      return;
    }
    setLoadingReviews(true);
    setReviewsError("");
    try {
      setReviews(await getBusinessReviews(selectedBusinessId));
    } catch {
      setReviewsError("ownerReviews.loadFailed");
    } finally {
      setLoadingReviews(false);
    }
  }, [selectedBusinessId]);

  useEffect(() => {
    loadReviews();
  }, [loadReviews]);

  const handleSelectBusiness = (e) => {
    setSelectedBusinessId(e.target.value);
    setEditingId(null);
    setReviewsError("");
  };

  const startReply = (review) => {
    setEditingId(review.id);
    setDraft(review.ownerReply || "");
    setReviewsError("");
  };

  const saveReply = async (review) => {
    const text = draft.trim();
    if (!text) return;
    setSavingId(review.id);
    setReviewsError("");
    try {
      const updated = await replyToReview(review.id, text);
      setReviews((list) => list.map((r) => (r.id === review.id ? updated : r)));
      setEditingId(null);
    } catch {
      setReviewsError("ownerReviews.saveFailed");
    } finally {
      setSavingId(null);
    }
  };

  const removeReply = async (review) => {
    if (!window.confirm(t("ownerReviews.deleteReplyConfirm"))) return;
    setSavingId(review.id);
    setReviewsError("");
    try {
      await deleteReviewReply(review.id);
      setReviews((list) =>
        list.map((r) => (r.id === review.id ? { ...r, ownerReply: null, ownerReplyAt: null } : r))
      );
      if (editingId === review.id) setEditingId(null);
    } catch {
      setReviewsError("ownerReviews.saveFailed");
    } finally {
      setSavingId(null);
    }
  };

  const selectedBusiness = businesses.find((b) => String(b.id) === String(selectedBusinessId));

  return (
    <div className="max-w-3xl mx-auto">

      {loading && <p className="text-slate-600">{t("svc.loadingBusinesses")}</p>}

      {!loading && error && (
        <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">{t(error)}</div>
      )}

      {!loading && !error && businesses.length === 0 && (
        <p className="text-slate-600">{t("svc.needBusiness")}</p>
      )}

      {!loading && !error && businesses.length > 0 && (
        <>
          {/* Business selector */}
          <div className="mb-4 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
            <label className="block text-sm font-medium text-slate-700 mb-2">{t("svc.business")}</label>
            <select
              value={selectedBusinessId}
              onChange={handleSelectBusiness}
              className="w-full border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
            >
              {businesses.map((business) => (
                <option key={business.id} value={business.id}>
                  {business.businessName}
                </option>
              ))}
            </select>
          </div>

          {reviewsError && (
            <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">{t(reviewsError)}</div>
          )}

          {loadingReviews && <p className="text-slate-600">{t("common.loading")}</p>}

          {!loadingReviews && reviews.length === 0 && (
            <p className="text-slate-600">{t("biz.noReviews")}</p>
          )}

          {!loadingReviews && reviews.length > 0 && (
            <div className="space-y-4">
              {reviews.map((review) => {
                const editing = editingId === review.id;
                const busy = savingId === review.id;
                return (
                  <div
                    key={review.id}
                    className="p-4 bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5"
                  >
                    <div className="flex items-center justify-between gap-3">
                      <div className="flex items-center gap-2 min-w-0">
                        <Avatar
                          imageUrl={review.clientImageUrl}
                          firstName={review.clientName}
                          alt={review.clientName}
                          className="h-9 w-9 rounded-full shrink-0 text-xs"
                        />
                        <p className="font-semibold text-slate-900 truncate">{review.clientName || t("reviews.anonymous")}</p>
                      </div>
                      <StarRating value={review.rating} size="text-sm" />
                    </div>
                    <p className="text-xs text-slate-400 mt-0.5">
                      {t("reviews.forProfessional", { name: review.employeeName })} · {review.serviceName} ·{" "}
                      {formatDateLong(new Date(review.createdAt), language)}
                    </p>
                    {review.comment && <p className="text-sm text-slate-600 mt-2">{review.comment}</p>}

                    {/* Owner reply area */}
                    <div className="mt-3 border-t border-blue-100 pt-3">
                      {review.ownerReply && !editing ? (
                        <div className="rounded-xl bg-blue-50/60 border border-blue-100 p-3">
                          <div className="flex items-start gap-2">
                            <Avatar
                              imageUrl={selectedBusiness?.businessLogo}
                              firstName={selectedBusiness?.businessName}
                              alt={selectedBusiness?.businessName}
                              className="h-8 w-8 rounded-full shrink-0 text-xs ring-1 ring-blue-200"
                            />
                            <p className="text-sm text-slate-700">{review.ownerReply}</p>
                          </div>
                          <div className="flex gap-2 mt-2">
                            <button
                              type="button"
                              onClick={() => startReply(review)}
                              className="px-3 py-1 text-sm bg-blue-50 text-blue-800 hover:bg-blue-100 rounded-md transition-colors"
                            >
                              {t("reviews.edit")}
                            </button>
                            <button
                              type="button"
                              onClick={() => removeReply(review)}
                              disabled={busy}
                              className="px-3 py-1 text-sm bg-rose-50 text-rose-700 hover:bg-rose-100 rounded-md transition-colors disabled:opacity-50"
                            >
                              {t("reviews.delete")}
                            </button>
                          </div>
                        </div>
                      ) : editing ? (
                        <div className="space-y-2">
                          <textarea
                            value={draft}
                            onChange={(e) => setDraft(e.target.value)}
                            maxLength={1000}
                            rows={2}
                            placeholder={t("ownerReviews.replyPlaceholder")}
                            className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-800 focus:border-blue-400 focus:outline-none focus:ring-1 focus:ring-blue-400"
                          />
                          <div className="flex gap-2">
                            <button
                              type="button"
                              onClick={() => saveReply(review)}
                              disabled={busy || !draft.trim()}
                              className="py-1.5 px-4 bg-slate-900 hover:bg-slate-700 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-50"
                            >
                              {busy ? t("reviews.saving") : t("ownerReviews.saveReply")}
                            </button>
                            <button
                              type="button"
                              onClick={() => setEditingId(null)}
                              disabled={busy}
                              className="py-1.5 px-4 border border-slate-300 text-slate-700 hover:bg-slate-100 text-sm rounded-lg transition-colors disabled:opacity-50"
                            >
                              {t("common.cancel")}
                            </button>
                          </div>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => startReply(review)}
                          className="text-sm font-medium text-blue-700 hover:text-blue-900 transition-colors"
                        >
                          {t("ownerReviews.reply")}
                        </button>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </>
      )}
    </div>
  );
}
