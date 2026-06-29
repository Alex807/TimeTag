import { useState, useEffect, useRef } from "react";
import { uploadBusinessLogo } from "../api/businessApi";
import { useLanguage } from "../context/LanguageContext";

const ACCEPTED_TYPES = ["image/jpeg", "image/png", "image/webp", "image/gif"];
const MAX_SIZE = 15 * 1024 * 1024; // 15 MB

export default function LogoUploader({
  currentLogoUrl,
  onUploadSuccess,
  onUploadError,
  onFileSelected,
  showUploadButton = true,
}) {
  const { t } = useLanguage();
  const [file, setFile] = useState(null);
  const [previewUrl, setPreviewUrl] = useState(null);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState("");
  const [successMsg, setSuccessMsg] = useState("");
  const objectUrlRef = useRef(null);

  // Revoke blob URL on unmount to avoid memory leaks
  useEffect(() => {
    return () => {
      if (objectUrlRef.current) {
        URL.revokeObjectURL(objectUrlRef.current);
      }
    };
  }, []);

  const handleFileChange = (e) => {
    const selected = e.target.files[0];
    setError("");
    setSuccessMsg("");

    if (!selected) return;

    if (selected.size > MAX_SIZE) {
      setError(t("logo.errTooLarge"));
      setFile(null);
      return;
    }

    if (!ACCEPTED_TYPES.includes(selected.type)) {
      setError(t("logo.errBadType"));
      setFile(null);
      return;
    }

    // Revoke previous blob URL before creating a new one
    if (objectUrlRef.current) {
      URL.revokeObjectURL(objectUrlRef.current);
    }

    const objectUrl = URL.createObjectURL(selected);
    objectUrlRef.current = objectUrl;
    setPreviewUrl(objectUrl);
    setFile(selected);
    if (onFileSelected) onFileSelected(selected);
  };

  const handleUpload = async () => {
    if (!file) return;

    setUploading(true);
    setError("");
    setSuccessMsg("");

    try {
      const url = await uploadBusinessLogo(file);
      setSuccessMsg(t("logo.uploaded"));
      onUploadSuccess(url);
    } catch (err) {
      const msg = err.response?.data?.message || t("logo.uploadFailed");
      setError(msg);
      onUploadError(msg);
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="space-y-3 rounded-xl border border-blue-100 bg-white/70 p-4 shadow-sm">
      {/* Current logo thumbnail shown only in edit mode when no new file is selected */}
      {currentLogoUrl && !previewUrl && (
        <div>
          <p className="text-xs text-slate-500 mb-1">{t("logo.current")}</p>
          <img
            src={currentLogoUrl}
            alt={t("logo.current")}
            className="h-16 w-16 object-contain border border-blue-100 rounded-lg bg-white"
          />
        </div>
      )}

      {/* Preview of the newly selected file */}
      {previewUrl && (
        <div>
          <p className="text-xs text-slate-500 mb-1">{t("logo.preview")}</p>
          <img
            src={previewUrl}
            alt={t("logo.previewAlt")}
            className="h-16 w-16 object-contain border border-blue-100 rounded-lg bg-white"
          />
        </div>
      )}

      <input
        type="file"
        accept="image/jpeg,image/png,image/webp,image/gif"
        onChange={handleFileChange}
        className="block w-full text-sm text-slate-600
          file:mr-3 file:py-1.5 file:px-3
          file:rounded-lg file:border-0
          file:text-sm file:font-medium
          file:bg-blue-50 file:text-blue-800
          hover:file:bg-blue-100 cursor-pointer"
      />

      {error && <p className="text-rose-500 text-xs">{error}</p>}

      {showUploadButton && file && (
        <button
          type="button"
          onClick={handleUpload}
          disabled={uploading}
          className="px-4 py-1.5 bg-slate-900 hover:bg-slate-700 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-sm"
        >
          {uploading ? t("logo.uploading") : t("logo.uploadLogo")}
        </button>
      )}

      {successMsg && (
        <p className="text-emerald-600 text-xs font-medium">{successMsg}</p>
      )}
    </div>
  );
}
