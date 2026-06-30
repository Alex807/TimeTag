import { formatDateLong, formatDuration, formatTimeRange, PRICE_CURRENCY } from "../utils/format";
import { useLanguage } from "../context/LanguageContext";

/**
 * The sticky right-hand summary card shown across the booking wizard. Content grows as the
 * client progresses: business header -> chosen service -> chosen date/time -> Total + Continue.
 */
export default function BookingSummaryCard({
  business,
  service,
  professionalLabel,
  date,
  time,
  continueLabel = "Continue",
  onContinue,
  continueDisabled = false,
  continueLoading = false,
}) {
  const { t, language } = useLanguage();
  const currency = PRICE_CURRENCY;

  return (
    <aside className="rounded-2xl bg-white/90 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-6 flex flex-col min-h-[28rem]">
      {/* Business header */}
      {business && (
        <div className="flex gap-3">
          {business.businessLogo ? (
            <img
              src={business.businessLogo}
              alt={business.businessName}
              className="w-16 h-16 rounded-xl object-cover border border-blue-100"
              referrerPolicy="no-referrer"
            />
          ) : (
            <div className="w-16 h-16 rounded-xl bg-blue-50 border border-blue-100" />
          )}
          <div className="min-w-0">
            <p className="font-bold text-slate-900 leading-tight">{business.businessName}</p>
            <p className="text-xs text-slate-400 mt-0.5">{t("biz.noReviews")}</p>
            {business.address && (
              <p className="text-xs text-slate-500 mt-0.5">
                {business.address.streetName} {business.address.streetNumber}, {business.address.city}
              </p>
            )}
          </div>
        </div>
      )}

      {/* Chosen date/time */}
      {(date || time) && (
        <div className="mt-5 space-y-1.5 text-sm text-slate-700">
          {date && (
            <p className="flex items-center gap-2">
              <span aria-hidden>📅</span>
              {formatDateLong(date, language)}
            </p>
          )}
          {time && service && (
            <p className="flex items-center gap-2">
              <span aria-hidden>🕒</span>
              {formatTimeRange(time, service.durationMinutes, language)}
            </p>
          )}
        </div>
      )}

      {/* Chosen service */}
      {service && (
        <div className="mt-5 pt-5 border-t border-blue-100">
          <div className="flex justify-between gap-3">
            <div className="min-w-0">
              <p className="font-medium text-slate-900">{service.name}</p>
              <p className="text-xs text-slate-500 mt-0.5">
                {formatDuration(service.durationMinutes, language)}
                {professionalLabel ? ` ${t("booking.withName", { name: professionalLabel })}` : ""}
              </p>
            </div>
            <p className="font-medium text-slate-900 whitespace-nowrap">
              {Number(service.price).toFixed(2)} {currency}
            </p>
          </div>

          <div className="mt-4 pt-4 border-t border-blue-100 flex justify-between">
            <p className="font-bold text-slate-900">{t("booking.total")}</p>
            <p className="font-bold text-slate-900">
              {Number(service.price).toFixed(2)} {currency}
            </p>
          </div>
        </div>
      )}

      <div className="mt-auto pt-6">
        <button
          type="button"
          onClick={onContinue}
          disabled={continueDisabled || continueLoading}
          className="w-full py-3 px-4 bg-slate-900 hover:bg-slate-700 text-white font-semibold rounded-full transition-colors disabled:opacity-40 disabled:cursor-not-allowed shadow-lg shadow-slate-900/10"
        >
          {continueLoading ? t("booking.pleaseWait") : continueLabel} {!continueLoading && <span aria-hidden>→</span>}
        </button>
      </div>
    </aside>
  );
}
