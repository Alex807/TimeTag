import { useState, useEffect, useRef } from "react";
import { uploadBusinessLogo } from "../api/businessApi";

const ACCEPTED_TYPES = ["image/jpeg", "image/png", "image/webp", "image/gif"];
const MAX_SIZE = 15 * 1024 * 1024; // 15 MB

export default function LogoUploader({ currentLogoUrl, onUploadSuccess, onUploadError }) {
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
      setError("Image must be under 15 MB.");
      setFile(null);
      return;
    }

    if (!ACCEPTED_TYPES.includes(selected.type)) {
      setError("Only JPG, PNG, WEBP or GIF files are accepted.");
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
  };

  const handleUpload = async () => {
    if (!file) return;

    setUploading(true);
    setError("");
    setSuccessMsg("");

    try {
      const url = await uploadBusinessLogo(file);
      setSuccessMsg("Logo uploaded!");
      onUploadSuccess(url);
    } catch (err) {
      const msg = err.response?.data?.message || "Upload failed. Please try again.";
      setError(msg);
      onUploadError(msg);
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="space-y-3">
      {/* Current logo thumbnail shown only in edit mode when no new file is selected */}
      {currentLogoUrl && !previewUrl && (
        <div>
          <p className="text-xs text-gray-500 mb-1">Current logo</p>
          <img
            src={currentLogoUrl}
            alt="Current logo"
            className="h-16 w-16 object-contain border border-gray-200 rounded-lg bg-gray-50"
          />
        </div>
      )}

      {/* Preview of the newly selected file */}
      {previewUrl && (
        <div>
          <p className="text-xs text-gray-500 mb-1">Preview</p>
          <img
            src={previewUrl}
            alt="Selected logo preview"
            className="h-16 w-16 object-contain border border-gray-200 rounded-lg bg-gray-50"
          />
        </div>
      )}

      <input
        type="file"
        accept="image/jpeg,image/png,image/webp,image/gif"
        onChange={handleFileChange}
        className="block w-full text-sm text-gray-500
          file:mr-3 file:py-1.5 file:px-3
          file:rounded-lg file:border-0
          file:text-sm file:font-medium
          file:bg-blue-50 file:text-blue-700
          hover:file:bg-blue-100 cursor-pointer"
      />

      {error && <p className="text-red-500 text-xs">{error}</p>}

      {file && (
        <button
          type="button"
          onClick={handleUpload}
          disabled={uploading}
          className="px-4 py-1.5 bg-blue-600 hover:bg-blue-700 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
        >
          {uploading ? "Uploading..." : "Upload Logo"}
        </button>
      )}

      {successMsg && (
        <p className="text-green-600 text-xs font-medium">{successMsg}</p>
      )}
    </div>
  );
}
