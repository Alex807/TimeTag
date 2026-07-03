import { useCallback, useEffect, useState } from "react";
import { useLanguage } from "../context/LanguageContext";
import {
  getAppointmentReview,
  submitAppointmentReview,
  updateAppointmentReview,
  deleteAppointmentReview,
} from "../api/businessApi";
import StarRating from "./StarRating";
import Avatar from "./Avatar";

/**
 * Review card for one of the client's own COMPLETED appointments. On mount it loads the caller's
 * existing review (a 404 simply means "not reviewed yet"). It then shows either a form to leave a
 * review or the saved review with edit/delete — the review is about the professional who performed
 * the service. Rendered only for completed appointments (the parent gates on status).
 */
export default function AppointmentReview({ appointment, businessLogo }) {
  const { t } = useLanguage();

  const [review, setReview] = useState(null); // the saved review, or null if none yet
  const [rating, setRating] = useState(0);
  const [comment, setComment] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [editing, setEditing] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const existing = await getAppointmentReview(appointment.id);
      setReview(existing);
      setRating(existing.rating);
      setComment(existing.comment || "");
    } catch (err) {
      // 404 = the client simply hasn't reviewed this appointment yet; anything else is a real error.
      if (err.response?.status === 404) {
        setReview(null);
      } else {
        setError("reviews.errorLoad");
      }
    } finally {
      setLoading(false);
    }
  }, [appointment.id]);

  useEffect(() => {
    load();
  }, [load]);

  const handleSubmit = async () => {
    if (rating < 1) {
      setError("reviews.ratingRequired");
      return;
    }
    setSaving(true);
    setError("");
    try {
      const payload = { rating, comment: comment.trim() || null };
      const saved = review
        ? await updateAppointmentReview(appointment.id, payload)
        : await submitAppointmentReview(appointment.id, payload);
      setReview(saved);
      setComment(saved.comment || "");
      setEditing(false);
    } catch {
      setError("reviews.errorSave");
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!window.confirm(t("reviews.deleteConfirm"))) return;
    setSaving(true);
    setError("");
    try {
      await deleteAppointmentReview(appointment.id);
      setReview(null);
      setRating(0);
      setComment("");
      setEditing(false);
    } catch {
      setError("reviews.errorSave");
    } finally {
      setSaving(false);
    }
  };

  const showForm = !review || editing;

  return (
    <div className="rounded-2xl bg-white/85 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
      <h2 className="font-bold text-slate-900">
        {review ? t("reviews.yourReview") : t("reviews.leaveTitle")}
      </h2>
      <p className="text-xs text-slate-400 mt-0.5">
        {t("reviews.forProfessional", { name: appointment.employeeName })}
      </p>

      {loading ? (
        <p className="text-sm text-slate-500 mt-3">{t("common.loading")}</p>
      ) : showForm ? (
        <div className="mt-3 space-y-3">
          <StarRating value={rating} editable onChange={setRating} size="text-2xl" />
          <textarea
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            maxLength={1000}
            rows={3}
            placeholder={t("reviews.commentPlaceholder")}
            className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-800 focus:border-blue-400 focus:outline-none focus:ring-1 focus:ring-blue-400"
          />
          {error && <p className="text-sm text-rose-700">{t(error)}</p>}
          <div className="flex gap-2">
            <button
              type="button"
              onClick={handleSubmit}
              disabled={saving}
              className="py-2 px-4 bg-blue-600 hover:bg-blue-700 text-white text-sm font-medium rounded-xl transition-colors disabled:opacity-50"
            >
              {saving ? t("reviews.saving") : review ? t("reviews.update") : t("reviews.submit")}
            </button>
            {review && (
              <button
                type="button"
                onClick={() => {
                  setEditing(false);
                  setRating(review.rating);
                  setComment(review.comment || "");
                  setError("");
                }}
                disabled={saving}
                className="py-2 px-4 bg-slate-100 hover:bg-slate-200 text-slate-700 text-sm font-medium rounded-xl transition-colors disabled:opacity-50"
              >
                {t("common.cancel")}
              </button>
            )}
          </div>
        </div>
      ) : (
        <div className="mt-3 space-y-3">
          <div className="flex items-center gap-2">
            <Avatar
              imageUrl={review.clientImageUrl}
              firstName={review.clientName}
              alt={review.clientName}
              className="h-8 w-8 rounded-full shrink-0 text-xs"
            />
            <StarRating value={review.rating} size="text-xl" />
          </div>
          {review.comment && <p className="text-sm text-slate-600">{review.comment}</p>}
          {review.ownerReply && (
            <div className="flex items-start gap-2 rounded-xl bg-blue-50/60 border border-blue-100 p-3">
              <Avatar
                imageUrl={businessLogo}
                firstName={appointment.businessName}
                alt={appointment.businessName}
                className="h-8 w-8 rounded-full shrink-0 text-xs ring-1 ring-blue-200"
              />
              <p className="text-sm text-slate-700">{review.ownerReply}</p>
            </div>
          )}
          {error && <p className="text-sm text-rose-700">{t(error)}</p>}
          <div className="flex gap-2">
            <button
              type="button"
              onClick={() => setEditing(true)}
              className="py-2 px-4 bg-slate-100 hover:bg-slate-200 text-slate-700 text-sm font-medium rounded-xl transition-colors"
            >
              {t("reviews.edit")}
            </button>
            <button
              type="button"
              onClick={handleDelete}
              disabled={saving}
              className="py-2 px-4 bg-rose-50 text-rose-700 hover:bg-rose-100 text-sm font-medium rounded-xl transition-colors disabled:opacity-50"
            >
              {t("reviews.delete")}
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
