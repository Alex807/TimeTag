import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate, useParams, useSearchParams } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";
import {
  createAppointment,
  getBusinessProfile,
  getBusinessServices,
  getServiceProfessionals,
} from "../api/businessApi";
import { formatDateLong, formatTimeRange } from "../utils/format";
import BookingBreadcrumb from "../components/BookingBreadcrumb";
import BookingSummaryCard from "../components/BookingSummaryCard";
import BookingServicesStep from "../components/BookingServicesStep";
import BookingProfessionalStep from "../components/BookingProfessionalStep";
import BookingTimeStep from "../components/BookingTimeStep";
import BookingConfirmStep from "../components/BookingConfirmStep";
import PhoneVerificationModal from "../components/PhoneVerificationModal";
import LoginModal from "../components/LoginModal";

const startOfToday = () => {
  const d = new Date();
  d.setHours(0, 0, 0, 0);
  return d;
};

export default function BookingPage() {
  const { businessId } = useParams();
  const [searchParams] = useSearchParams();
  const preselectServiceId = searchParams.get("serviceId");
  const navigate = useNavigate();
  const { token, account, markPhoneVerified } = useAuth();
  const { t, language } = useLanguage();

  const [step, setStep] = useState("services");
  const [business, setBusiness] = useState(null);
  const [services, setServices] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");

  const [selectedService, setSelectedService] = useState(null);
  const [professionals, setProfessionals] = useState([]);
  const [selectedProfessionalId, setSelectedProfessionalId] = useState("any");
  const [selectedDate, setSelectedDate] = useState(startOfToday);
  const [selectedTime, setSelectedTime] = useState(null);
  const [resolvedEmployeeId, setResolvedEmployeeId] = useState(null);
  const [notes, setNotes] = useState("");

  const [confirming, setConfirming] = useState(false);
  const [confirmError, setConfirmError] = useState("");
  const [booked, setBooked] = useState(null);
  const [showPhoneModal, setShowPhoneModal] = useState(false);

  // Load the business profile + its services.
  useEffect(() => {
    let cancelled = false;
    const load = async () => {
      setLoading(true);
      setLoadError("");
      try {
        const [biz, svcs] = await Promise.all([
          getBusinessProfile(businessId),
          getBusinessServices(businessId),
        ]);
        if (cancelled) return;
        setBusiness(biz);
        setServices(svcs);
        if (preselectServiceId) {
          const found = svcs.find((s) => s.id === preselectServiceId);
          if (found) {
            setSelectedService(found);
            setStep("professional");
          }
        }
      } catch {
        if (!cancelled) setLoadError("biz.couldNotLoad");
      } finally {
        if (!cancelled) setLoading(false);
      }
    };
    load();
    return () => {
      cancelled = true;
    };
  }, [businessId, preselectServiceId]);

  // Load the qualified professionals whenever the chosen service changes.
  const loadProfessionals = useCallback(async () => {
    if (!selectedService) return;
    try {
      setProfessionals(await getServiceProfessionals(selectedService.id));
    } catch {
      setProfessionals([]);
    }
  }, [selectedService]);

  useEffect(() => {
    loadProfessionals();
  }, [loadProfessionals]);

  const completed = useMemo(() => {
    const done = [];
    if (selectedService) done.push("services");
    if (step === "time" || step === "confirm") done.push("professional");
    if (step === "confirm") done.push("time");
    return done;
  }, [selectedService, step]);

  const professionalLabel =
    selectedProfessionalId === "any"
      ? t("booking.anyProfessional")
      : professionals.find((p) => p.employeeId === selectedProfessionalId)?.name || t("booking.professionalLower");

  const phoneRequired = Boolean(account?.phoneRequired && !account.phoneVerified);

  const resetDownstreamOfService = () => {
    setSelectedProfessionalId("any");
    setSelectedTime(null);
    setResolvedEmployeeId(null);
  };

  const handleSelectService = (svc) => {
    setSelectedService(svc);
    resetDownstreamOfService();
  };
  const handleSelectProfessional = (id) => {
    setSelectedProfessionalId(id);
    setSelectedTime(null);
    setResolvedEmployeeId(null);
  };
  const handleProfessionalChangeOnTime = (id) => handleSelectProfessional(id);
  const handleDateChange = (d) => {
    setSelectedDate(d);
    setSelectedTime(null);
    setResolvedEmployeeId(null);
  };
  const handleTimeSelect = (timeIso, employeeId) => {
    setSelectedTime(timeIso);
    setResolvedEmployeeId(employeeId);
  };

  const doBook = async () => {
    setConfirming(true);
    setConfirmError("");
    try {
      const res = await createAppointment({
        serviceId: selectedService.id,
        employeeId: resolvedEmployeeId,
        startTime: selectedTime,
        notes: notes.trim() || null,
      });
      setBooked(res);
    } catch (err) {
      const status = err.response?.status;
      const message = err.response?.data?.message;
      if (status === 409) setConfirmError(message || t("booking.err409"));
      else if (status === 422) setConfirmError(message || t("booking.err422"));
      else setConfirmError(t("booking.errGeneric"));
    } finally {
      setConfirming(false);
    }
  };

  const handleConfirm = async () => {
    setConfirmError("");
    if (!selectedService || !selectedTime || !resolvedEmployeeId) {
      setConfirmError(t("booking.errNoTime"));
      return;
    }
    if (phoneRequired) {
      setShowPhoneModal(true);
      return;
    }
    await doBook();
  };

  const continueConfig = () => {
    if (step === "services") {
      return { label: t("booking.continue"), disabled: !selectedService, onClick: () => setStep("professional") };
    }
    if (step === "professional") {
      return { label: t("booking.continue"), disabled: false, onClick: () => setStep("time") };
    }
    if (step === "time") {
      return { label: t("booking.continue"), disabled: !selectedTime, onClick: () => setStep("confirm") };
    }
    return { label: t("booking.confirmBooking"), disabled: !selectedTime, loading: confirming, onClick: handleConfirm };
  };

  // Booking needs sign-in. Rather than bouncing home, show the sign-in modal right here — the public
  // business/service data has already loaded, so signing in drops the visitor straight into the wizard
  // at the right step. Cancelling returns to the business page.
  if (!token) {
    return (
      <div className="min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)]">
        <LoginModal onClose={() => navigate(`/businesses/${businessId}`)} onSuccess={() => {}} />
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      <div className="max-w-5xl mx-auto px-6 py-8">
        <button
          type="button"
          onClick={() => navigate(-1)}
          className="text-sm text-slate-500 hover:text-slate-800 mb-4"
        >
          ← {t("common.back")}
        </button>

        {loading && <p className="text-slate-600">{t("common.loading")}</p>}
        {!loading && loadError && (
          <div className="p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t(loadError)}</div>
        )}

        {!loading && !loadError && booked && (
          <div className="max-w-lg mx-auto rounded-2xl bg-white/90 backdrop-blur border border-emerald-200 shadow-lg p-8 text-center">
            <div className="text-4xl mb-3" aria-hidden>✅</div>
            <h1 className="text-2xl font-bold text-slate-900">{t("booking.confirmed")}</h1>
            <p className="text-slate-600 mt-2">
              {t("booking.serviceWith", { service: booked.serviceName, professional: booked.employeeName })}
            </p>
            <p className="text-slate-600">
              {formatDateLong(new Date(booked.startTime), language)}, {formatTimeRange(booked.startTime, selectedService.durationMinutes, language)}
            </p>
            <p className="text-slate-500 text-sm mt-1">{t("booking.atBusiness", { business: booked.businessName })}</p>
            <button
              type="button"
              onClick={() => navigate("/")}
              className="mt-6 py-2 px-6 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-full transition-colors"
            >
              {t("datetime.done")}
            </button>
          </div>
        )}

        {!loading && !loadError && !booked && business && (
          <>
            <BookingBreadcrumb current={step} completed={completed} onNavigate={setStep} />

            <div className="grid grid-cols-1 lg:grid-cols-[1fr_22rem] gap-8 items-start">
              <div>
                {step === "services" && (
                  <BookingServicesStep
                    services={services}
                    selectedServiceId={selectedService?.id}
                    onSelect={handleSelectService}
                  />
                )}
                {step === "professional" && (
                  <BookingProfessionalStep
                    professionals={professionals}
                    selectedProfessionalId={selectedProfessionalId}
                    onSelect={handleSelectProfessional}
                    businessId={businessId}
                  />
                )}
                {step === "time" && selectedService && (
                  <BookingTimeStep
                    serviceId={selectedService.id}
                    professionals={professionals}
                    selectedProfessionalId={selectedProfessionalId}
                    onProfessionalChange={handleProfessionalChangeOnTime}
                    selectedDate={selectedDate}
                    onDateChange={handleDateChange}
                    selectedTime={selectedTime}
                    onTimeSelect={handleTimeSelect}
                  />
                )}
                {step === "confirm" && selectedService && selectedTime && (
                  <BookingConfirmStep
                    service={selectedService}
                    professionalLabel={professionalLabel}
                    date={selectedDate}
                    time={selectedTime}
                    notes={notes}
                    onNotesChange={setNotes}
                    error={confirmError}
                    phoneRequired={phoneRequired}
                  />
                )}
              </div>

              <div className="lg:sticky lg:top-6">
                <BookingSummaryCard
                  business={business}
                  service={selectedService}
                  professionalLabel={selectedService ? professionalLabel : null}
                  date={selectedTime ? selectedDate : null}
                  time={selectedTime}
                  {...(() => {
                    const c = continueConfig();
                    return {
                      continueLabel: c.label,
                      onContinue: c.onClick,
                      continueDisabled: c.disabled,
                      continueLoading: c.loading,
                    };
                  })()}
                />
              </div>
            </div>
          </>
        )}
      </div>

      {showPhoneModal && account && (
        <PhoneVerificationModal
          onVerified={() => {
            markPhoneVerified();
            setShowPhoneModal(false);
            doBook();
          }}
        />
      )}
    </div>
  );
}
