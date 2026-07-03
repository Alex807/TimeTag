import { useState } from "react";
import { registerBusiness, uploadBusinessLogo, uploadBusinessGallery, getLocationNames } from "../api/businessApi";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";
import { categoryName } from "../utils/format";
import { ROMANIAN_COUNTIES, filterCounties } from "../utils/counties";
import Autocomplete from "./Autocomplete";
import LogoUploader from "./LogoUploader";
import GalleryUploader from "./GalleryUploader";

const BUSINESS_CATEGORIES = [
  "MEDICAL", "BEAUTY", "CONSULTING", "FITNESS", "LEGAL",
  "EDUCATION", "FINANCE", "REAL_ESTATE", "RESTAURANT", "RETAIL",
  "TECHNOLOGY", "OTHER",
];

const PHONE_REGEX = /^\+?[0-9\s\-().]{7,30}$/;

const initialForm = {
  businessName: "",
  legalName: "",
  businessCategory: "",
  websiteUrl: "",
  primaryEmail: "",
  primaryPhoneNumber: "",
  streetName: "",
  streetNumber: "",
  city: "",
  zipCode: "",
  district: "",
};

export default function RegisterBusinessForm() {
  const { user, refreshAccount } = useAuth();
  const { t } = useLanguage();
  const [form, setForm] = useState(initialForm);
  const [errors, setErrors] = useState({});
  const [serverErrors, setServerErrors] = useState([]);
  const [successMessage, setSuccessMessage] = useState("");
  const [loading, setLoading] = useState(false);
  const [logoFile, setLogoFile] = useState(null);
  const [logoUploaderKey, setLogoUploaderKey] = useState(0);
  // Gallery: existing URLs kept (always empty on registration) + new files uploaded on submit.
  const [galleryKept, setGalleryKept] = useState([]);
  const [galleryFiles, setGalleryFiles] = useState([]);
  const [galleryUploaderKey, setGalleryUploaderKey] = useState(0);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
    setErrors((prev) => ({ ...prev, [name]: "" }));
  };

  const validate = () => {
    const errs = {};

    if (!form.businessName.trim()) errs.businessName = t("bizForm.required");
    else if (form.businessName.length > 150) errs.businessName = t("bizForm.max150");

    if (form.legalName.length > 150) errs.legalName = t("bizForm.max150");

    if (!form.businessCategory) errs.businessCategory = t("bizForm.required");

    if (form.websiteUrl.length > 512) errs.websiteUrl = t("bizForm.max512");

    if (!form.primaryEmail.trim()) errs.primaryEmail = t("bizForm.required");
    else if (form.primaryEmail.length > 254) errs.primaryEmail = t("bizForm.max254");
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.primaryEmail)) errs.primaryEmail = t("bizForm.invalidEmail");

    if (!form.primaryPhoneNumber.trim()) errs.primaryPhoneNumber = t("bizForm.required");
    else if (!PHONE_REGEX.test(form.primaryPhoneNumber)) errs.primaryPhoneNumber = t("bizForm.invalidPhone");

    if (!form.streetName.trim()) errs.streetName = t("bizForm.required");
    if (!form.streetNumber) errs.streetNumber = t("bizForm.required");
    else if (Number(form.streetNumber) < 1 || Number(form.streetNumber) > 500) errs.streetNumber = t("bizForm.streetNumberRange");

    if (!form.city.trim()) errs.city = t("bizForm.required");
    if (!form.zipCode.trim()) errs.zipCode = t("bizForm.required");
    if (!form.district.trim()) errs.district = t("bizForm.required");
    else if (!ROMANIAN_COUNTIES.includes(form.district)) errs.district = t("bizForm.selectValidDistrict");

    return errs;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setServerErrors([]);
    setSuccessMessage("");

    if (!user?.email) {
      setServerErrors([t("regBiz.sessionLoading")]);
      return;
    }

    const errs = validate();
    if (Object.keys(errs).length > 0) {
      setErrors(errs);
      return;
    }

    // Build payload, omitting optional empty fields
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
        district: form.district,
      },
    };
    if (form.legalName.trim()) payload.legalName = form.legalName;
    if (form.websiteUrl.trim()) payload.websiteUrl = form.websiteUrl;

    setLoading(true);
    try {
      if (logoFile) {
        const uploadedLogoUrl = await uploadBusinessLogo(logoFile);
        payload.businessLogo = uploadedLogoUrl;
      }

      if (galleryFiles.length > 0) {
        const uploadedGallery = await uploadBusinessGallery(galleryFiles);
        payload.galleryImages = [...galleryKept, ...uploadedGallery];
      } else if (galleryKept.length > 0) {
        payload.galleryImages = galleryKept;
      }

      const res = await registerBusiness(payload);
      // Registering your first business promotes CLIENT -> OWNER; refresh the role so the UI updates.
      refreshAccount();
      setSuccessMessage(t("regBiz.success", { name: res.businessName }));
      setForm(initialForm);
      setLogoFile(null);
      setLogoUploaderKey((prev) => prev + 1);
      setGalleryKept([]);
      setGalleryFiles([]);
      setGalleryUploaderKey((prev) => prev + 1);
    } catch (err) {
      if (err.response) {
        const data = err.response.data;
        if (err.response.status === 400 && data.validationErrors) {
          setServerErrors(data.validationErrors);
        } else if (err.response.status === 409) {
          setServerErrors([data.message]);
        } else if (typeof data === "string" && data.includes("ECONNREFUSED")) {
          setServerErrors([t("regBiz.apiUnreachable")]);
        } else {
          setServerErrors([data.message || t("bizForm.genericError")]);
        }
      } else {
        setServerErrors([t("bizForm.networkError")]);
      }
    } finally {
      setLoading(false);
    }
  };

  const inputClass = (field) =>
    `w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400 ${errors[field] ? "border-red-400" : "border-gray-300"}`;

  return (
    <div className="max-w-2xl mx-auto">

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
        {/* Business Identity */}
        <fieldset className="space-y-4">
          <legend className="text-lg font-semibold text-slate-800">{t("bizForm.identityLegend")}</legend>

          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.businessName")} *</label>
            <input type="text" name="businessName" value={form.businessName} onChange={handleChange} className={`${inputClass("businessName")} bg-white`} />
            {errors.businessName && <p className="text-red-500 text-xs mt-1">{errors.businessName}</p>}
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.legalName")}</label>
            <input type="text" name="legalName" value={form.legalName} onChange={handleChange} className={`${inputClass("legalName")} bg-white`} />
            {errors.legalName && <p className="text-red-500 text-xs mt-1">{errors.legalName}</p>}
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.businessCategory")} *</label>
            <select name="businessCategory" value={form.businessCategory} onChange={handleChange} className={`${inputClass("businessCategory")} bg-white`}>
              <option value="">{t("bizForm.selectCategory")}</option>
              {BUSINESS_CATEGORIES.map((cat) => <option key={cat} value={cat}>{categoryName(cat, t)}</option>)}
            </select>
            {errors.businessCategory && <p className="text-red-500 text-xs mt-1">{errors.businessCategory}</p>}
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.businessLogo")}</label>
            <LogoUploader
              key={logoUploaderKey}
              currentLogoUrl={null}
              showUploadButton={false}
              onFileSelected={(file) => setLogoFile(file)}
              onUploadError={(msg) => setServerErrors((prev) => [...prev, msg])}
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.gallery")}</label>
            <GalleryUploader
              key={galleryUploaderKey}
              initialUrls={[]}
              onChange={({ keptUrls, newFiles }) => {
                setGalleryKept(keptUrls);
                setGalleryFiles(newFiles);
              }}
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.websiteUrl")}</label>
            <input type="text" name="websiteUrl" value={form.websiteUrl} onChange={handleChange} className={`${inputClass("websiteUrl")} bg-white`} />
            {errors.websiteUrl && <p className="text-red-500 text-xs mt-1">{errors.websiteUrl}</p>}
          </div>
        </fieldset>

        {/* Contact Information */}
        <fieldset className="space-y-4">
          <legend className="text-lg font-semibold text-slate-800">{t("bizForm.contactLegend")}</legend>

          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.primaryEmail")} *</label>
            <input type="email" name="primaryEmail" value={form.primaryEmail} onChange={handleChange} className={`${inputClass("primaryEmail")} bg-white`} />
            {errors.primaryEmail && <p className="text-red-500 text-xs mt-1">{errors.primaryEmail}</p>}
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.primaryPhoneNumber")} *</label>
            <input type="tel" name="primaryPhoneNumber" value={form.primaryPhoneNumber} onChange={handleChange} className={`${inputClass("primaryPhoneNumber")} bg-white`} />
            {errors.primaryPhoneNumber && <p className="text-red-500 text-xs mt-1">{errors.primaryPhoneNumber}</p>}
          </div>
        </fieldset>

        {/* Physical Address */}
        <fieldset className="space-y-4">
          <legend className="text-lg font-semibold text-slate-800">{t("bizForm.addressLegend")}</legend>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.streetName")} *</label>
              <input type="text" name="streetName" value={form.streetName} onChange={handleChange} className={`${inputClass("streetName")} bg-white`} />
              {errors.streetName && <p className="text-red-500 text-xs mt-1">{errors.streetName}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.streetNumber")} *</label>
              <input type="number" name="streetNumber" value={form.streetNumber} onChange={handleChange} className={`${inputClass("streetNumber")} bg-white`} min="1" max="500" />
              {errors.streetNumber && <p className="text-red-500 text-xs mt-1">{errors.streetNumber}</p>}
            </div>
          </div>

          <div className="grid grid-cols-3 gap-4">
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.city")} *</label>
              <Autocomplete
                name="city"
                value={form.city}
                onChange={(v) => {
                  setForm((prev) => ({ ...prev, city: v }));
                  setErrors((prev) => ({ ...prev, city: "" }));
                }}
                onSelect={(v) => {
                  setForm((prev) => ({ ...prev, city: v }));
                  setErrors((prev) => ({ ...prev, city: "" }));
                }}
                getSuggestions={getLocationNames}
                minChars={2}
                placeholder={t("bizForm.cityPlaceholder")}
                className={`${inputClass("city")} bg-white`}
              />
              {errors.city && <p className="text-red-500 text-xs mt-1">{errors.city}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.zipCode")} *</label>
              <input type="text" name="zipCode" value={form.zipCode} onChange={handleChange} className={`${inputClass("zipCode")} bg-white`} />
              {errors.zipCode && <p className="text-red-500 text-xs mt-1">{errors.zipCode}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.district")} *</label>
              <Autocomplete
                name="district"
                value={form.district}
                onChange={(v) => {
                  setForm((prev) => ({ ...prev, district: v }));
                  setErrors((prev) => ({ ...prev, district: "" }));
                }}
                onSelect={(v) => {
                  setForm((prev) => ({ ...prev, district: v }));
                  setErrors((prev) => ({ ...prev, district: "" }));
                }}
                getSuggestions={filterCounties}
                minChars={1}
                placeholder={t("bizForm.districtPlaceholder")}
                className={`${inputClass("district")} bg-white`}
              />
              {errors.district && <p className="text-red-500 text-xs mt-1">{errors.district}</p>}
            </div>
          </div>
        </fieldset>

        <button
          type="submit"
          disabled={loading}
          className="w-full py-2 px-4 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-lg shadow-slate-900/10"
        >
          {loading ? t("regBiz.submitting") : t("regBiz.submit")}
        </button>
      </form>
    </div>
  );
}
