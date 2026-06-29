import { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";
import { getMyProfile, updateMyProfile, uploadMyAvatar, deleteMyAvatar } from "../api/businessApi";
import Avatar from "../components/Avatar";
import PhoneVerificationModal from "../components/PhoneVerificationModal";

/**
 * The signed-in user's account page (any role): change/remove the profile photo, edit first/last
 * name and a personal description, and change the phone number (which runs the existing SMS
 * verification). The role is shown read-only. Opened by clicking the account avatar in any nav.
 */
export default function AccountDetailsPage() {
  const navigate = useNavigate();
  const { token, refreshAccount } = useAuth();
  const { t } = useLanguage();

  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);

  const [firstName, setFirstName] = useState("");
  const [lastName, setLastName] = useState("");
  const [description, setDescription] = useState("");

  const [saving, setSaving] = useState(false);
  const [saveMsg, setSaveMsg] = useState(""); // "" | "saved" | "error"
  const [avatarBusy, setAvatarBusy] = useState(false);
  const [avatarError, setAvatarError] = useState(false);
  const [showPhoneModal, setShowPhoneModal] = useState(false);
  const fileRef = useRef(null);

  useEffect(() => {
    if (!token) navigate("/");
  }, [token, navigate]);

  const applyProfile = (p) => {
    setProfile(p);
    setFirstName(p.firstName || "");
    setLastName(p.lastName || "");
    setDescription(p.description || "");
  };

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(false);
    getMyProfile()
      .then((p) => { if (!cancelled) applyProfile(p); })
      .catch(() => { if (!cancelled) setError(true); })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, []);

  const handleAvatarPick = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = ""; // let the user re-pick the same file later
    if (!file) return;
    setAvatarBusy(true);
    setAvatarError(false);
    try {
      applyProfile(await uploadMyAvatar(file));
      refreshAccount();
    } catch {
      setAvatarError(true);
    } finally {
      setAvatarBusy(false);
    }
  };

  const handleAvatarRemove = async () => {
    setAvatarBusy(true);
    setAvatarError(false);
    try {
      applyProfile(await deleteMyAvatar());
      refreshAccount();
    } catch {
      setAvatarError(true);
    } finally {
      setAvatarBusy(false);
    }
  };

  const handleSave = async () => {
    setSaving(true);
    setSaveMsg("");
    try {
      await updateMyProfile({
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        description: description.trim(),
      });
      refreshAccount(); // keep the nav name/avatar in sync
      navigate(-1); // saved → return to the page that opened the account view
    } catch {
      setSaveMsg("error");
      setSaving(false);
    }
  };

  const handlePhoneVerified = async () => {
    setShowPhoneModal(false);
    try { applyProfile(await getMyProfile()); } catch { /* keep current */ }
    refreshAccount();
  };

  const canSave = !saving && firstName.trim() && lastName.trim();

  if (!token) return null;

  return (
    <div className="min-h-screen bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] text-slate-800">
      <div className="max-w-xl mx-auto px-4 py-8">
        <button type="button" onClick={() => navigate(-1)} className="text-sm text-slate-500 hover:text-slate-800 mb-4">
          ← {t("common.back")}
        </button>

        <div className="bg-white/90 backdrop-blur border border-blue-200/60 rounded-2xl shadow-lg shadow-blue-950/5 overflow-hidden">
          <div className="px-6 py-4 border-b border-slate-100">
            <h1 className="text-xl font-bold text-slate-900">{t("account.title")}</h1>
          </div>

          {loading && <p className="text-slate-600 p-6">{t("common.loading")}</p>}
          {!loading && error && (
            <div className="m-6 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">{t("account.loadError")}</div>
          )}

          {!loading && !error && profile && (
            <div className="p-6 space-y-5">
              {/* Avatar */}
              <div className="flex flex-col items-center">
                <div className="relative">
                  <Avatar
                    imageUrl={profile.imageUrl}
                    firstName={firstName}
                    lastName={lastName}
                    className="w-24 h-24 rounded-full text-2xl border border-slate-200"
                  />
                  <button
                    type="button"
                    onClick={() => fileRef.current?.click()}
                    disabled={avatarBusy}
                    aria-label={t("account.changePhoto")}
                    className="absolute bottom-0 right-0 w-8 h-8 rounded-full bg-blue-600 hover:bg-blue-700 text-white flex items-center justify-center shadow-md disabled:opacity-50 cursor-pointer"
                  >
                    <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M16.862 4.487l1.687-1.688a1.875 1.875 0 112.652 2.652L10.582 16.07a4.5 4.5 0 01-1.897 1.13L6 18l.8-2.685a4.5 4.5 0 011.13-1.897l8.932-8.931z" />
                    </svg>
                  </button>
                  <input ref={fileRef} type="file" accept="image/*" className="hidden" onChange={handleAvatarPick} />
                </div>
                {profile.imageUrl && (
                  <button type="button" onClick={handleAvatarRemove} disabled={avatarBusy} className="mt-2 text-xs text-rose-600 hover:text-rose-700 disabled:opacity-50 cursor-pointer">
                    {t("account.removePhoto")}
                  </button>
                )}
                <p className="text-xs text-slate-500 mt-2 text-center max-w-xs">{t("account.avatarHint")}</p>
                {avatarBusy && <p className="text-xs text-slate-400 mt-1">{t("account.uploading")}</p>}
                {avatarError && <p className="text-xs text-rose-600 mt-1">{t("account.avatarError")}</p>}
              </div>

              {/* First name */}
              <div>
                <label className="block text-sm font-semibold text-slate-800 mb-1">{t("account.firstName")}</label>
                <input
                  value={firstName}
                  onChange={(e) => setFirstName(e.target.value)}
                  maxLength={100}
                  className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
                />
              </div>

              {/* Last name */}
              <div>
                <label className="block text-sm font-semibold text-slate-800 mb-1">{t("account.lastName")}</label>
                <input
                  value={lastName}
                  onChange={(e) => setLastName(e.target.value)}
                  maxLength={100}
                  className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
                />
              </div>

              {/* Phone */}
              <div>
                <label className="block text-sm font-semibold text-slate-800 mb-1">{t("account.phone")}</label>
                <div className="flex items-center justify-between gap-3">
                  <span className="text-sm text-slate-700">
                    {profile.phoneNumber || <span className="text-slate-400">{t("account.noPhone")}</span>}
                    {profile.phoneNumber && (
                      <span className={`ml-2 text-xs px-2 py-0.5 rounded-full border ${profile.phoneVerified ? "bg-emerald-50 text-emerald-700 border-emerald-200" : "bg-amber-50 text-amber-700 border-amber-200"}`}>
                        {profile.phoneVerified ? t("account.phoneVerified") : t("account.phoneUnverified")}
                      </span>
                    )}
                  </span>
                  <button type="button" onClick={() => setShowPhoneModal(true)} className="shrink-0 text-sm font-medium text-blue-600 hover:text-blue-700 cursor-pointer">
                    {profile.phoneNumber ? t("account.changePhone") : t("account.addPhone")}
                  </button>
                </div>
              </div>

              {/* Role (read-only) */}
              <div>
                <label className="block text-sm font-semibold text-slate-800 mb-1">{t("account.role")}</label>
                <span className="inline-block px-2.5 py-0.5 rounded-full text-xs font-semibold bg-blue-50 text-blue-700 border border-blue-100">
                  {t(`role.${profile.role.toLowerCase()}`)}
                </span>
              </div>

              {/* Description */}
              <div>
                <label className="block text-sm font-semibold text-slate-800 mb-1">{t("account.description")}</label>
                <textarea
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  rows={3}
                  maxLength={512}
                  placeholder={t("account.descriptionPlaceholder")}
                  className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
                />
              </div>

              {saveMsg === "error" && <p className="text-sm text-rose-600">{t("account.saveError")}</p>}

              <button
                type="button"
                onClick={handleSave}
                disabled={!canSave}
                className="w-full py-2.5 px-4 bg-blue-600 hover:bg-blue-700 text-white font-semibold rounded-full transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
              >
                {saving ? t("account.saving") : t("account.save")}
              </button>
            </div>
          )}
        </div>
      </div>

      {showPhoneModal && profile && (
        <PhoneVerificationModal accountId={profile.id} onVerified={handlePhoneVerified} onClose={() => setShowPhoneModal(false)} />
      )}
    </div>
  );
}
