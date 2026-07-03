import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { updateBusiness, uploadBusinessLogo, uploadBusinessGallery, getLocationNames } from "../api/businessApi";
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

export default function EditBusinessForm({ business, onSuccess }) {
  const { t } = useLanguage();
  const [form, setForm] = useState({});
  const [errors, setErrors] = useState({});
  const [serverErrors, setServerErrors] = useState([]);
  const [successMessage, setSuccessMessage] = useState("");
  const [loading, setLoading] = useState(false);
  const [logoFile, setLogoFile] = useState(null);
  const [logoUploaderKey, setLogoUploaderKey] = useState(0);
  // Gallery: existing URLs the owner keeps + new files uploaded on submit (full-replace on save).
  const [galleryKept, setGalleryKept] = useState([]);
  const [galleryFiles, setGalleryFiles] = useState([]);
  const [galleryUploaderKey, setGalleryUploaderKey] = useState(0);
  const navigate = useNavigate();

  useEffect(() => {
    if (business) {
      setLogoFile(null);
      setLogoUploaderKey((prev) => prev + 1);
      setGalleryKept(business.galleryImages || []);
      setGalleryFiles([]);
      setGalleryUploaderKey((prev) => prev + 1);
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
        district: business.physicalAddress?.district || "",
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
    if (!form.district?.trim()) errs.district = t("bizForm.required");
    else if (!ROMANIAN_COUNTIES.includes(form.district)) errs.district = t("bizForm.selectValidDistrict");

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
      } else if (business.businessLogo) {
        payload.businessLogo = business.businessLogo;
      }

      // Full replacement: kept existing URLs + any newly uploaded ones (may be empty to clear the gallery).
      const uploadedGallery = galleryFiles.length > 0 ? await uploadBusinessGallery(galleryFiles) : [];
      payload.galleryImages = [...galleryKept, ...uploadedGallery];

      const updated = await updateBusiness(business.id, payload);
      const successText = t("editBiz.success");
      setSuccessMessage(successText);
      onSuccess(updated);
      navigate("/owner/businesses", {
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
            <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.gallery")}</label>
            <GalleryUploader
              key={galleryUploaderKey}
              initialUrls={business.galleryImages || []}
              onChange={({ keptUrls, newFiles }) => {
                setGalleryKept(keptUrls);
                setGalleryFiles(newFiles);
              }}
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
              <Autocomplete
                name="city"
                value={form.city || ""}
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
              <input type="text" name="zipCode" value={form.zipCode || ""} onChange={handleChange} className={`${inputClass("zipCode")} bg-white`} />
              {errors.zipCode && <p className="text-red-500 text-xs mt-1">{errors.zipCode}</p>}
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">{t("bizForm.district")} *</label>
              <Autocomplete
                name="district"
                value={form.district || ""}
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
          {loading ? t("editBiz.updating") : t("editBiz.submit")}
        </button>
      </form>
    </div>
  );
}
