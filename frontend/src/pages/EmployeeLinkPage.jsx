import { useState } from "react";
import { useSearchParams } from "react-router-dom";
import { GoogleLogin, googleLogout } from "@react-oauth/google";
import { jwtDecode } from "jwt-decode";
import { useLanguage } from "../context/LanguageContext";
import { submitEmployeeRegistration, uploadBusinessLogo } from "../api/businessApi";
import LogoUploader from "../components/LogoUploader";

export default function EmployeeLinkPage() {
  const [searchParams] = useSearchParams();
  // The link carries the token's shareable value in the "token" query param.
  const tokenValue = searchParams.get("token");

  const { t } = useLanguage();

  // The employee's Google sign-in is kept LOCAL to this page — it is never written to the global
  // auth context / localStorage. That way, registering from another account in the same browser does
  // not replace the owner's session: when they go back to the workspace they're still logged in.
  const [credential, setCredential] = useState(null); // raw Google ID token (JWT)
  const [localUser, setLocalUser] = useState(null); // { name, email, picture } decoded from it
  const [imageFile, setImageFile] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [submitted, setSubmitted] = useState(false);

  const isValidLink = !!tokenValue;

  const handleSignIn = (credentialResponse) => {
    try {
      const cred = credentialResponse.credential;
      const decoded = jwtDecode(cred);
      setCredential(cred);
      setLocalUser({ name: decoded.name, email: decoded.email, picture: decoded.picture });
      setError("");
    } catch {
      setError(t("empLink.googleSignInFailed"));
    }
  };

  // Clear the local sign-in and Google's cached account so the next sign-in shows the account
  // chooser, letting the employee submit from a different account. The owner's session is untouched.
  const handleSwitchAccount = () => {
    googleLogout();
    setCredential(null);
    setLocalUser(null);
    setImageFile(null);
    setError("");
  };

  const handleSubmit = async () => {
    setError("");
    setLoading(true);
    try {
      // Default to the Google avatar; let the employee override with an uploaded photo. Both calls
      // authenticate with the local `credential`, so the backend records THIS employee (not the owner).
      const employeeImage = imageFile ? await uploadBusinessLogo(imageFile, credential) : localUser.picture;

      await submitEmployeeRegistration(
        {
          tokenValue,
          employeeImage,
        },
        credential
      );

      setSubmitted(true);
    } catch (err) {
      const status = err?.response?.status;
      if (status === 422) {
        setError(t("empLink.err422"));
      } else if (status === 409) {
        // The backend distinguishes duplicate request, already-employee, and owner-cannot-enroll;
        // show its specific message and fall back to a generic one.
        setError(err?.response?.data?.message || t("empLink.err409"));
      } else if (status === 404) {
        setError(t("empLink.err404"));
      } else {
        setError(t("empLink.errGeneric"));
      }
    } finally {
      setLoading(false);
    }
  };

  if (!isValidLink) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] px-4">
        <div className="max-w-md w-full bg-white/80 backdrop-blur border border-rose-200 rounded-2xl shadow-lg p-8 text-center">
          <p className="text-rose-700 font-semibold text-lg mb-2">{t("empLink.invalidTitle")}</p>
          <p className="text-slate-600 text-sm">
            {t("empLink.invalidBody")}
          </p>
        </div>
      </div>
    );
  }

  if (submitted) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] px-4">
        <div className="max-w-md w-full bg-white/80 backdrop-blur border border-emerald-200 rounded-2xl shadow-lg p-8 text-center">
          <div className="w-14 h-14 bg-emerald-100 rounded-full flex items-center justify-center mx-auto mb-4">
            <svg className="w-7 h-7 text-emerald-600" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
              <path strokeLinecap="round" strokeLinejoin="round" d="M5 13l4 4L19 7" />
            </svg>
          </div>
          <p className="text-slate-900 font-bold text-xl mb-2">{t("empLink.submittedTitle")}</p>
          <p className="text-slate-600 text-sm">
            {t("empLink.submittedBody")}
          </p>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] px-4">
      <div className="max-w-md w-full">
        <div className="text-center mb-6">
          <h1 className="text-3xl font-bold text-slate-900 tracking-tight">
            Time<span className="text-blue-500">Tag</span>
          </h1>
          <p className="text-slate-500 text-sm mt-1">{t("empLink.subtitle")}</p>
        </div>

        <div className="bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-lg shadow-blue-950/5 p-6">
          {error && (
            <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">
              {error}
            </div>
          )}

          {!localUser ? (
            <>
              <h2 className="text-lg font-bold text-slate-900 mb-1">{t("common.signInToContinue")}</h2>
              <p className="text-sm text-slate-500 mb-6">
                {t("empLink.signInBody")}
              </p>
              <div className="flex justify-center">
                <GoogleLogin
                  onSuccess={handleSignIn}
                  onError={() => setError(t("empLink.googleSignInFailed"))}
                />
              </div>
            </>
          ) : (
            <>
              <h2 className="text-lg font-bold text-slate-900 mb-1">{t("empLink.confirmTitle")}</h2>
              <p className="text-sm text-slate-500 mb-6">
                {t("empLink.confirmBody")}
              </p>

              <div className="space-y-5">
                <div className="flex items-center gap-3">
                  <img
                    src={localUser.picture}
                    alt={localUser.name}
                    className="w-12 h-12 rounded-full object-cover border border-blue-100 shrink-0"
                  />
                  <div className="min-w-0">
                    <p className="font-medium text-slate-800 truncate">{localUser.name}</p>
                    <p className="text-sm text-slate-500 truncate">{localUser.email}</p>
                  </div>
                </div>

                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-2">
                    {t("empLink.useDifferentPhoto")} <span className="text-slate-400 font-normal">{t("empLink.optional")}</span>
                  </label>
                  <LogoUploader
                    showUploadButton={false}
                    onFileSelected={(file) => setImageFile(file)}
                  />
                </div>

                <button
                  type="button"
                  onClick={handleSubmit}
                  disabled={loading}
                  className="w-full py-2 px-4 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-lg shadow-slate-900/10"
                >
                  {loading ? t("empLink.submitting") : t("empLink.requestToJoin")}
                </button>

                <button
                  type="button"
                  onClick={handleSwitchAccount}
                  disabled={loading}
                  className="w-full text-center text-sm text-slate-500 hover:text-slate-800 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  {t("empLink.switchAccount")}
                </button>
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
