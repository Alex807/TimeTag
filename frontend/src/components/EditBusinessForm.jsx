import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { updateBusiness, uploadBusinessLogo } from "../api/businessApi";
import LogoUploader from "./LogoUploader";

const BUSINESS_CATEGORIES = [
  "MEDICAL", "BEAUTY", "CONSULTING", "FITNESS", "LEGAL",
  "EDUCATION", "FINANCE", "REAL_ESTATE", "RESTAURANT", "RETAIL",
  "TECHNOLOGY", "OTHER",
];

const CURRENCIES = ["USD", "EUR", "GBP", "RON", "CAD", "AUD", "CHF", "JPY"];

const PHONE_REGEX = /^\+?[0-9\s\-().]{7,30}$/;

export default function EditBusinessForm({ business, ownerEmail, onSuccess }) {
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
    if (!form.businessName?.trim()) errs.businessName = "Required";
    else if (form.businessName.length > 150) errs.businessName = "Max 150 characters";

    if (form.legalName?.length > 150) errs.legalName = "Max 150 characters";
    if (!form.businessCategory) errs.businessCategory = "Required";
    if (form.websiteUrl?.length > 512) errs.websiteUrl = "Max 512 characters";

    if (!form.primaryEmail?.trim()) errs.primaryEmail = "Required";
    else if (form.primaryEmail.length > 254) errs.primaryEmail = "Max 254 characters";
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.primaryEmail)) errs.primaryEmail = "Invalid email";

    if (!form.primaryPhoneNumber?.trim()) errs.primaryPhoneNumber = "Required";
    else if (!PHONE_REGEX.test(form.primaryPhoneNumber)) errs.primaryPhoneNumber = "Invalid phone number";

    if (!form.streetName?.trim()) errs.streetName = "Required";
    if (!form.streetNumber) errs.streetNumber = "Required";
    else if (Number(form.streetNumber) < 1 || Number(form.streetNumber) > 500) errs.streetNumber = "Must be 1-500";

    if (!form.city?.trim()) errs.city = "Required";
    if (!form.zipCode?.trim()) errs.zipCode = "Required";
    if (!form.country?.trim()) errs.country = "Required";
    if (form.taxVatId?.length > 50) errs.taxVatId = "Max 50 characters";
    if (!form.currency) errs.currency = "Required";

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

      const updated = await updateBusiness(business.id, ownerEmail, payload);
      setSuccessMessage("Business updated successfully!");
      onSuccess(updated);
      navigate("/menu?view=list", {
        replace: true,
        state: { flashMessage: "Business updated successfully!" },
      });
    } catch (err) {
      const status = err.response?.status;
      const data = err.response?.data;
      if (status === 400 && data?.validationErrors) {
        setServerErrors(data.validationErrors);
      } else if (status === 403) {
        setServerErrors(["You do not have permission to edit this business."]);
      } else if (status === 409) {
        setServerErrors([data?.message || "Conflict error."]);
      } else {
        setServerErrors(["An unexpected error occurred. Please try again."]);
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
        <h2 className="text-2xl font-bold text-slate-900">Edit Business</h2>
        <p className="text-sm text-slate-600 mt-1">Update your office profile and keep the branding polished.</p>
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
          <legend className="text-lg font-semibold text-slate-800">Business Identity</legend>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Business Name *</label>
            <input type="text" name="businessName" value={form.businessName || ""} onChange={handleChange} className={`${inputClass("businessName")} bg-white`} />
            {errors.businessName && <p className="text-red-500 text-xs mt-1">{errors.businessName}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Legal Name</label>
            <input type="text" name="legalName" value={form.legalName || ""} onChange={handleChange} className={`${inputClass("legalName")} bg-white`} />
            {errors.legalName && <p className="text-red-500 text-xs mt-1">{errors.legalName}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Business Category *</label>
            <select name="businessCategory" value={form.businessCategory || ""} onChange={handleChange} className={`${inputClass("businessCategory")} bg-white`}>
              <option value="">Select category</option>
              {BUSINESS_CATEGORIES.map((cat) => <option key={cat} value={cat}>{cat.replace("_", " ")}</option>)}
            </select>
            {errors.businessCategory && <p className="text-red-500 text-xs mt-1">{errors.businessCategory}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Business Logo</label>
            <LogoUploader
              key={logoUploaderKey}
              currentLogoUrl={business.businessLogo || null}
              showUploadButton={false}
              onFileSelected={(file) => setLogoFile(file)}
              onUploadError={(msg) => setServerErrors((prev) => [...prev, msg])}
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Website URL</label>
            <input type="text" name="websiteUrl" value={form.websiteUrl || ""} onChange={handleChange} className={`${inputClass("websiteUrl")} bg-white`} />
            {errors.websiteUrl && <p className="text-red-500 text-xs mt-1">{errors.websiteUrl}</p>}
          </div>
        </fieldset>

        <fieldset className="space-y-4">
          <legend className="text-lg font-semibold text-slate-800">Contact Information</legend>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Primary Email *</label>
            <input type="email" name="primaryEmail" value={form.primaryEmail || ""} onChange={handleChange} className={`${inputClass("primaryEmail")} bg-white`} />
            {errors.primaryEmail && <p className="text-red-500 text-xs mt-1">{errors.primaryEmail}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Primary Phone Number *</label>
            <input type="tel" name="primaryPhoneNumber" value={form.primaryPhoneNumber || ""} onChange={handleChange} className={`${inputClass("primaryPhoneNumber")} bg-white`} />
            {errors.primaryPhoneNumber && <p className="text-red-500 text-xs mt-1">{errors.primaryPhoneNumber}</p>}
          </div>
        </fieldset>

        <fieldset className="space-y-4">
          <legend className="text-lg font-semibold text-slate-800">Physical Address</legend>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">Street Name *</label>
              <input type="text" name="streetName" value={form.streetName || ""} onChange={handleChange} className={`${inputClass("streetName")} bg-white`} />
              {errors.streetName && <p className="text-red-500 text-xs mt-1">{errors.streetName}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">Street Number *</label>
              <input type="number" name="streetNumber" value={form.streetNumber || ""} onChange={handleChange} className={`${inputClass("streetNumber")} bg-white`} min="1" max="500" />
              {errors.streetNumber && <p className="text-red-500 text-xs mt-1">{errors.streetNumber}</p>}
            </div>
          </div>
          <div className="grid grid-cols-3 gap-4">
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">City *</label>
              <input type="text" name="city" value={form.city || ""} onChange={handleChange} className={`${inputClass("city")} bg-white`} />
              {errors.city && <p className="text-red-500 text-xs mt-1">{errors.city}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">Zip Code *</label>
              <input type="text" name="zipCode" value={form.zipCode || ""} onChange={handleChange} className={`${inputClass("zipCode")} bg-white`} />
              {errors.zipCode && <p className="text-red-500 text-xs mt-1">{errors.zipCode}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">Country *</label>
              <input type="text" name="country" value={form.country || ""} onChange={handleChange} className={`${inputClass("country")} bg-white`} />
              {errors.country && <p className="text-red-500 text-xs mt-1">{errors.country}</p>}
            </div>
          </div>
        </fieldset>

        <fieldset className="space-y-4">
          <legend className="text-lg font-semibold text-slate-800">Financial</legend>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Tax/VAT ID</label>
            <input type="text" name="taxVatId" value={form.taxVatId || ""} onChange={handleChange} className={`${inputClass("taxVatId")} bg-white`} />
            {errors.taxVatId && <p className="text-red-500 text-xs mt-1">{errors.taxVatId}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">Currency *</label>
            <select name="currency" value={form.currency || ""} onChange={handleChange} className={`${inputClass("currency")} bg-white`}>
              <option value="">Select currency</option>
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
          {loading ? "Updating..." : "Update Business"}
        </button>
      </form>
    </div>
  );
}
