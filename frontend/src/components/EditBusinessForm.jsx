import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { updateBusiness, uploadBusinessLogo } from "../api/businessApi";
import { useLanguage } from "../context/LanguageContext";
import { categoryName } from "../utils/format";
import LogoUploader from "./LogoUploader";

const BUSINESS_CATEGORIES = [
  "MEDICAL", "BEAUTY", "CONSULTING", "FITNESS", "LEGAL",
  "EDUCATION", "FINANCE", "REAL_ESTATE", "RESTAURANT", "RETAIL",
  "TECHNOLOGY", "OTHER",
];

const CURRENCIES = ["USD", "EUR", "GBP", "RON", "CAD", "AUD", "CHF", "JPY"];

const PHONE_REGEX = /^\+?[0-9\s\-().]{7,30}$/;

export default function EditBusinessForm({ business, onSuccess }) {
  const { t } = useLanguage();
  const [form, setForm] = useState({});
  const [errors, setErrors] = useState({});
  const [serverErrors, setServerErrors] = useState([]);
  const [successMessage, setSuccessMessage] = useState("");
  const [loading, setLoading] = useState(false);
  const [logoFile, setLogoFile] = useState(null);
  const [logoUploaderKey, setLogoUploaderKey] = useState(0);
  const navigate = useNavigate();

  useEffect(() => {
    if (business) {
      setLogoFile(null);
      setLogoUploaderKey((prev) => prev + 1);
      setForm({
        businessName: business.businessName || "",
        legalName: business.legalName || "",
        businessCategory: business.businessCategory || "",
        websiteUrl: business.websiteUrl || "",
        primaryEmail: business.primaryEmail || "",
        primaryPhoneNumber: business.primaryPhoneNumber || "",
        streetName: business.physicalAddress?.streetName || "",
        streetNumber: business.physicalAddress?.streetNumber?.toString() || "",
        city: business.physicalAddress?.city || "",
        zipCode: business.physicalAddress?.zipCode || "",
        country: business.physicalAddress?.country || "",
        taxVatId: business.taxVatId || "",
        currency: business.currency || "",
      });
      setErrors({});
      setServerErrors([]);
      setSuccessMessage("");
    }
  }, [business]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
    setErrors((prev) => ({ ...prev, [name]: "" }));
  };

  const validate = () => {
    const errs = {};
    if (!form.businessName?.trim()) errs.businessName = t("bizForm.required");
    else if (form.businessName.length > 150) errs.businessName = t("bizForm.max150");

    if (form.legalName?.length > 150) errs.legalName = t("bizForm.max150");
    if (!form.businessCategory) errs.businessCategory = t("bizForm.required");
    if (form.websiteUrl?.length > 512) errs.websiteUrl = t("bizForm.max512");

    if (!form.primaryEmail?.trim()) errs.primaryEmail = t("bizForm.required");
    else if (form.primaryEmail.length > 254) errs.primaryEmail = t("bizForm.max254");
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.primaryEmail)) errs.primaryEmail = t("bizForm.invalidEmail");

    if (!form.primaryPhoneNumber?.trim()) errs.primaryPhoneNumber = t("bizForm.required");
    else if (!PHONE_REGEX.test(form.primaryPhoneNumber)) errs.primaryPhoneNumber = t("bizForm.invalidPhone");

    if (!form.streetName?.trim()) errs.streetName = t("bizForm.required");
    if (!form.streetNumber) errs.streetNumber = t("bizForm.required");
    else if (Number(form.streetNumber) < 1 || Number(form.streetNumber) > 500) errs.streetNumber = t("bizForm.streetNumberRange");

    if (!form.city?.trim()) errs.city = t("bizForm.required");
    if (!form.zipCode?.trim()) errs.zipCode = t("bizForm.required");
    if (!form.country?.trim()) errs.country = t("bizForm.required");
    if (form.taxVatId?.length > 50) errs.taxVatId = t("bizForm.max50");
    if (!form.currency) errs.currency = t("bizForm.required");

    return errs;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setServerErrors([]);
    setSuccessMessage("");

    const errs = validate();
    if (Object.keys(errs).length > 0) {
      setErrors(errs);
      return;
    }

    const payload = {
      businessName: form.businessName,
      businessCategory: form.businessCategory,
      primaryEmail: form.primaryEmail,
      primaryPhoneNumber: form.primaryPhoneNumber,
      physicalAddress: {
        streetName: form.streetName,
        streetNumber: Number(form.streetNumber),
        city: form.city,
        zipCode: form.zipCode,
        country: form.country,
      },
      currency: form.currency,
    };
    if (form.legalName.trim()) payload.legalName = form.legalName;
    if (form.websiteUrl.trim()) payload.websiteUrl = form.websiteUrl;
    if (form.taxVatId.trim()) payload.taxVatId = form.taxVatId;

    setLoading(true);
    try {
      if (logoFile) {
        const uploadedLogoUrl = await uploadBusinessLogo(logoFile);
        payload.businessLogo = uploadedLogoUrl;
      } else if (business.businessLogo) {
        payload.businessLogo = business.businessLogo;
      }

      const updated = await updateBusiness(business.id, payload);
      const successText = t("editBiz.success");
      setSuccessMessage(successText);
      onSuccess(updated);
      navigate("/menu?view=list", {
        replace: true,
        state: { flashMessage: successText },
      });
    } catch (err) {
      const status = err.response?.status;
      const data = err.response?.data;
      if (status === 400 && data?.validationErrors) {
        setServerErrors(data.validationErrors);
      } else if (status === 403) {
        setServerErrors([t("editBiz.forbidden")]);
      } else if (status === 409) {
        setServerErrors([data?.message || t("editBiz.conflict")]);
      } else {
        setServerErrors([t("editBiz.unexpectedError")]);
      }
    } finally {
      setLoading(false);
    }
  };

  const inputClass = (field) =>
    `w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400 ${errors[field] ? "border-red-400" : "border-gray-300"}`;

  if (!business) return null;

  return (
    <div className="max-w-2xl mx-auto">
      <div className="mb-6 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
        <h2 className="text-2xl font-bold text-slate-900">{t("editBiz.title")}</h2>
        <p className="text-sm text-slate-600 mt-1">{t("editBiz.subtitle")}</p>
      </div>

      {successMessage && (
        <div className="mb-4 p-3 bg-emerald-50 text-emerald-800 border border-emerald-200 rounded-lg text-sm shadow-sm">{successMessage}</div>
      )}
      {serverErrors.length > 0 && (
        <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">
          <ul className="list-disc list-inside">
            {serverErrors.map((err, i) => <li key={i}>{err}</li>)}
          </ul>
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-6 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-6">
        <fieldset className="space-y-4">
          <legend className="text-lg font-semibold text-slate-800">{t("bizForm.identityLegend")}</legend>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.businessName")} *</label>
            <input type="text" name="businessName" value={form.businessName || ""} onChange={handleChange} className={`${inputClass("businessName")} bg-white`} />
            {errors.businessName && <p className="text-red-500 text-xs mt-1">{errors.businessName}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.legalName")}</label>
            <input type="text" name="legalName" value={form.legalName || ""} onChange={handleChange} className={`${inputClass("legalName")} bg-white`} />
            {errors.legalName && <p className="text-red-500 text-xs mt-1">{errors.legalName}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.businessCategory")} *</label>
            <select name="businessCategory" value={form.businessCategory || ""} onChange={handleChange} className={`${inputClass("businessCategory")} bg-white`}>
              <option value="">{t("bizForm.selectCategory")}</option>
              {BUSINESS_CATEGORIES.map((cat) => <option key={cat} value={cat}>{categoryName(cat, t)}</option>)}
            </select>
            {errors.businessCategory && <p className="text-red-500 text-xs mt-1">{errors.businessCategory}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.businessLogo")}</label>
            <LogoUploader
              key={logoUploaderKey}
              currentLogoUrl={business.businessLogo || null}
              showUploadButton={false}
              onFileSelected={(file) => setLogoFile(file)}
              onUploadError={(msg) => setServerErrors((prev) => [...prev, msg])}
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.websiteUrl")}</label>
            <input type="text" name="websiteUrl" value={form.websiteUrl || ""} onChange={handleChange} className={`${inputClass("websiteUrl")} bg-white`} />
            {errors.websiteUrl && <p className="text-red-500 text-xs mt-1">{errors.websiteUrl}</p>}
          </div>
        </fieldset>

        <fieldset className="space-y-4">
          <legend className="text-lg font-semibold text-slate-800">{t("bizForm.contactLegend")}</legend>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.primaryEmail")} *</label>
            <input type="email" name="primaryEmail" value={form.primaryEmail || ""} onChange={handleChange} className={`${inputClass("primaryEmail")} bg-white`} />
            {errors.primaryEmail && <p className="text-red-500 text-xs mt-1">{errors.primaryEmail}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.primaryPhoneNumber")} *</label>
            <input type="tel" name="primaryPhoneNumber" value={form.primaryPhoneNumber || ""} onChange={handleChange} className={`${inputClass("primaryPhoneNumber")} bg-white`} />
            {errors.primaryPhoneNumber && <p className="text-red-500 text-xs mt-1">{errors.primaryPhoneNumber}</p>}
          </div>
        </fieldset>

        <fieldset className="space-y-4">
          <legend className="text-lg font-semibold text-slate-800">{t("bizForm.addressLegend")}</legend>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.streetName")} *</label>
              <input type="text" name="streetName" value={form.streetName || ""} onChange={handleChange} className={`${inputClass("streetName")} bg-white`} />
              {errors.streetName && <p className="text-red-500 text-xs mt-1">{errors.streetName}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.streetNumber")} *</label>
              <input type="number" name="streetNumber" value={form.streetNumber || ""} onChange={handleChange} className={`${inputClass("streetNumber")} bg-white`} min="1" max="500" />
              {errors.streetNumber && <p className="text-red-500 text-xs mt-1">{errors.streetNumber}</p>}
            </div>
          </div>
          <div className="grid grid-cols-3 gap-4">
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.city")} *</label>
              <input type="text" name="city" value={form.city || ""} onChange={handleChange} className={`${inputClass("city")} bg-white`} />
              {errors.city && <p className="text-red-500 text-xs mt-1">{errors.city}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.zipCode")} *</label>
              <input type="text" name="zipCode" value={form.zipCode || ""} onChange={handleChange} className={`${inputClass("zipCode")} bg-white`} />
              {errors.zipCode && <p className="text-red-500 text-xs mt-1">{errors.zipCode}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.country")} *</label>
              <input type="text" name="country" value={form.country || ""} onChange={handleChange} className={`${inputClass("country")} bg-white`} />
              {errors.country && <p className="text-red-500 text-xs mt-1">{errors.country}</p>}
            </div>
          </div>
        </fieldset>

        <fieldset className="space-y-4">
          <legend className="text-lg font-semibold text-slate-800">{t("bizForm.financialLegend")}</legend>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.taxVatId")}</label>
            <input type="text" name="taxVatId" value={form.taxVatId || ""} onChange={handleChange} className={`${inputClass("taxVatId")} bg-white`} />
            {errors.taxVatId && <p className="text-red-500 text-xs mt-1">{errors.taxVatId}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.currency")} *</label>
            <select name="currency" value={form.currency || ""} onChange={handleChange} className={`${inputClass("currency")} bg-white`}>
              <option value="">{t("bizForm.selectCurrency")}</option>
              {CURRENCIES.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
            {errors.currency && <p className="text-red-500 text-xs mt-1">{errors.currency}</p>}
          </div>
        </fieldset>

        <button
          type="submit"
          disabled={loading}
          className="w-full py-2 px-4 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-lg shadow-slate-900/10"
        >
          {loading ? t("editBiz.updating") : t("editBiz.submit")}
        </button>
      </form>
    </div>
  );
}
