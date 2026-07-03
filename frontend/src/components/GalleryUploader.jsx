import { useEffect, useRef, useState } from "react";
import Cropper from "react-easy-crop";
import { useLanguage } from "../context/LanguageContext";
import { cropToFile } from "../utils/cropImage";

const ACCEPTED_TYPES = ["image/jpeg", "image/png", "image/webp", "image/gif"];
const MAX_SIZE = 15 * 1024 * 1024; // 15 MB per image (matches the logo limit / backend multipart cap)
const MAX_IMAGES = 10; // keep in sync with the backend @Size cap and upload endpoint guard
const ASPECT = 16 / 9; // every gallery photo is standardized to a 16:9 frame at upload (Fresha-style)

/**
 * Multi-image picker for a business gallery. Selected photos go through a 16:9 crop step (react-easy-crop)
 * so every saved image shares one shape — the display then uses a plain object-cover frame with no visible
 * crop and no letterbox bars. Shows already-saved images (edit mode) plus freshly cropped ones as a
 * thumbnail grid, with remove + click-to-expand. It never uploads by itself: the parent form uploads the
 * cropped files on submit. State is reported up via onChange({ keptUrls, newFiles }).
 */
export default function GalleryUploader({ initialUrls = [], onChange }) {
  const { t } = useLanguage();
  const [keptUrls, setKeptUrls] = useState(initialUrls);
  const [newItems, setNewItems] = useState([]); // { id, file (cropped), previewUrl }
  const [error, setError] = useState("");
  const [lightboxUrl, setLightboxUrl] = useState(null);

  // Photos waiting to be cropped, one shown in the modal at a time: { id, src (object URL), name }.
  const [cropQueue, setCropQueue] = useState([]);
  const [crop, setCrop] = useState({ x: 0, y: 0 });
  const [zoom, setZoom] = useState(1);
  const [croppedAreaPixels, setCroppedAreaPixels] = useState(null);
  const [saving, setSaving] = useState(false);

  const idRef = useRef(0);
  const newItemsRef = useRef(newItems);
  const cropQueueRef = useRef(cropQueue);
  useEffect(() => { newItemsRef.current = newItems; }, [newItems]);
  useEffect(() => { cropQueueRef.current = cropQueue; }, [cropQueue]);

  // Revoke every outstanding blob URL on unmount (cropped previews + any still-queued originals).
  useEffect(() => {
    return () => {
      newItemsRef.current.forEach((item) => URL.revokeObjectURL(item.previewUrl));
      cropQueueRef.current.forEach((item) => URL.revokeObjectURL(item.src));
    };
  }, []);

  // Close the lightbox with Escape (not active while the crop modal is open, so it can't skip a crop).
  useEffect(() => {
    if (!lightboxUrl) return;
    const onKey = (e) => { if (e.key === "Escape") setLightboxUrl(null); };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [lightboxUrl]);

  const total = keptUrls.length + newItems.length;

  const emitChange = (nextKept, nextNew) => {
    if (onChange) onChange({ keptUrls: nextKept, newFiles: nextNew.map((i) => i.file) });
  };

  const handleFileChange = (e) => {
    const picked = Array.from(e.target.files || []);
    e.target.value = ""; // allow re-picking the same file after a removal
    if (picked.length === 0) return;
    setError("");

    const remaining = MAX_IMAGES - total - cropQueue.length;
    if (remaining <= 0) {
      setError(t("gallery.errTooMany", { max: MAX_IMAGES }));
      return;
    }

    const accepted = [];
    let localError = "";
    for (const file of picked) {
      if (file.size > MAX_SIZE) { localError = t("gallery.errTooLarge"); continue; }
      if (!ACCEPTED_TYPES.includes(file.type)) { localError = t("gallery.errBadType"); continue; }
      accepted.push(file);
    }

    let toQueue = accepted;
    if (accepted.length > remaining) {
      toQueue = accepted.slice(0, remaining);
      localError = t("gallery.errTooMany", { max: MAX_IMAGES });
    }

    if (toQueue.length > 0) {
      const queued = toQueue.map((file) => ({
        id: (idRef.current += 1),
        src: URL.createObjectURL(file),
        name: file.name,
      }));
      setCropQueue((q) => [...q, ...queued]);
    }
    if (localError) setError(localError);
  };

  const resetCropState = () => {
    setCrop({ x: 0, y: 0 });
    setZoom(1);
    setCroppedAreaPixels(null);
  };

  const handleCropSave = async () => {
    const current = cropQueue[0];
    if (!current || !croppedAreaPixels) return;
    setSaving(true);
    try {
      const file = await cropToFile(current.src, croppedAreaPixels, current.name || "gallery.jpg");
      const nextNew = [...newItems, { id: current.id, file, previewUrl: URL.createObjectURL(file) }];
      setNewItems(nextNew);
      emitChange(keptUrls, nextNew);
      URL.revokeObjectURL(current.src);
      setCropQueue((q) => q.slice(1));
      resetCropState();
    } catch {
      setError(t("gallery.cropFailed"));
    } finally {
      setSaving(false);
    }
  };

  const handleCropSkip = () => {
    const current = cropQueue[0];
    if (current) URL.revokeObjectURL(current.src);
    setCropQueue((q) => q.slice(1));
    resetCropState();
  };

  const removeKept = (url) => {
    const nextKept = keptUrls.filter((u) => u !== url);
    setKeptUrls(nextKept);
    setError("");
    emitChange(nextKept, newItems);
  };

  const removeNew = (id) => {
    const item = newItems.find((i) => i.id === id);
    if (item) URL.revokeObjectURL(item.previewUrl);
    const nextNew = newItems.filter((i) => i.id !== id);
    setNewItems(nextNew);
    setError("");
    emitChange(keptUrls, nextNew);
  };

  // Existing URLs first, then new cropped previews (this is the final gallery order).
  const thumbs = [
    ...keptUrls.map((url) => ({ key: `kept:${url}`, url, onRemove: () => removeKept(url) })),
    ...newItems.map((item) => ({ key: `new:${item.id}`, url: item.previewUrl, onRemove: () => removeNew(item.id) })),
  ];

  const current = cropQueue[0];

  return (
    <div className="space-y-3 rounded-xl border border-blue-100 bg-white/70 p-4 shadow-sm">
      <div className="flex items-center justify-between">
        <p className="text-xs text-slate-500">{t("gallery.hint")}</p>
        <span className="text-xs font-medium text-slate-500">
          {t("gallery.count", { count: total, max: MAX_IMAGES })}
        </span>
      </div>

      {thumbs.length > 0 && (
        <div className="grid grid-cols-3 gap-2 sm:grid-cols-4">
          {thumbs.map((thumb, index) => (
            <div key={thumb.key} className="group relative aspect-video">
              <button
                type="button"
                onClick={() => setLightboxUrl(thumb.url)}
                title={t("gallery.expand")}
                className="block h-full w-full overflow-hidden rounded-lg border border-blue-100 bg-white"
              >
                <img
                  src={thumb.url}
                  alt={t("gallery.photoAlt", { n: index + 1 })}
                  className="h-full w-full object-cover transition-transform group-hover:scale-105"
                />
              </button>
              <button
                type="button"
                onClick={() => thumb.onRemove()}
                aria-label={t("gallery.remove")}
                className="absolute right-1 top-1 flex h-6 w-6 items-center justify-center rounded-full bg-slate-900/70 text-white text-sm leading-none hover:bg-rose-600"
              >
                ×
              </button>
            </div>
          ))}
        </div>
      )}

      <input
        type="file"
        multiple
        accept="image/jpeg,image/png,image/webp,image/gif"
        onChange={handleFileChange}
        disabled={total + cropQueue.length >= MAX_IMAGES}
        className="block w-full text-sm text-slate-600
          file:mr-3 file:py-1.5 file:px-3
          file:rounded-lg file:border-0
          file:text-sm file:font-medium
          file:bg-blue-50 file:text-blue-800
          hover:file:bg-blue-100 cursor-pointer
          disabled:opacity-50 disabled:cursor-not-allowed"
      />

      {error && <p className="text-rose-500 text-xs">{error}</p>}

      {/* Crop modal — shown while there are photos queued to crop, one at a time */}
      {current && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4">
          <div className="w-full max-w-2xl rounded-2xl bg-white p-4 shadow-2xl">
            <div className="mb-3">
              <h3 className="text-base font-semibold text-slate-900">{t("gallery.cropTitle")}</h3>
              {cropQueue.length > 1 && (
                <p className="text-xs text-slate-500">{t("gallery.cropRemaining", { count: cropQueue.length })}</p>
              )}
            </div>

            <div className="relative h-[55vh] w-full overflow-hidden rounded-lg bg-slate-900">
              <Cropper
                image={current.src}
                crop={crop}
                zoom={zoom}
                aspect={ASPECT}
                onCropChange={setCrop}
                onZoomChange={setZoom}
                onCropComplete={(_, areaPixels) => setCroppedAreaPixels(areaPixels)}
              />
            </div>

            <div className="mt-3 flex items-center gap-3">
              <span className="text-xs text-slate-500">{t("gallery.zoom")}</span>
              <input
                type="range"
                min={1}
                max={3}
                step={0.1}
                value={zoom}
                onChange={(e) => setZoom(Number(e.target.value))}
                aria-label={t("gallery.zoom")}
                className="flex-1 accent-slate-900"
              />
            </div>
            <p className="mt-2 text-xs text-slate-400">{t("gallery.cropHint")}</p>

            <div className="mt-4 flex justify-end gap-2">
              <button
                type="button"
                onClick={handleCropSkip}
                disabled={saving}
                className="px-4 py-2 rounded-lg text-sm font-medium text-slate-600 hover:bg-slate-100 disabled:opacity-50"
              >
                {t("gallery.cropSkip")}
              </button>
              <button
                type="button"
                onClick={handleCropSave}
                disabled={saving || !croppedAreaPixels}
                className="px-4 py-2 rounded-lg text-sm font-medium bg-slate-900 text-white hover:bg-slate-700 disabled:opacity-50 disabled:cursor-not-allowed"
              >
                {saving ? t("gallery.processing") : t("gallery.cropSave")}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Expanded (lightbox) view of a clicked thumbnail */}
      {lightboxUrl && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-6"
          onClick={() => setLightboxUrl(null)}
        >
          <img
            src={lightboxUrl}
            alt={t("gallery.expand")}
            className="max-h-[85vh] max-w-[90vw] rounded-lg object-contain shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          />
          <button
            type="button"
            onClick={() => setLightboxUrl(null)}
            aria-label={t("gallery.close")}
            className="absolute right-5 top-5 flex h-10 w-10 items-center justify-center rounded-full bg-white/90 text-slate-900 text-xl hover:bg-white"
          >
            ×
          </button>
        </div>
      )}
    </div>
  );
}
