import { useState } from "react";
import { useSearchParams } from "react-router-dom";
import { GoogleLogin, googleLogout } from "@react-oauth/google";
import { useAuth } from "../context/AuthContext";
import { submitEmployeeRegistration, uploadBusinessLogo } from "../api/businessApi";
import LogoUploader from "../components/LogoUploader";

export default function EmployeeLinkPage() {
  const [searchParams] = useSearchParams();
  // The link carries the token's shareable value in the "token" query param.
  const tokenValue = searchParams.get("token");

  const { user, login, logout } = useAuth();

  const [imageFile, setImageFile] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [submitted, setSubmitted] = useState(false);

  const isValidLink = !!tokenValue;

  // Clear our session and Google's cached account so the next sign-in shows the
  // account chooser, letting the employee submit from a different account.
  const handleSwitchAccount = () => {
    googleLogout();
    logout();
    setImageFile(null);
    setError("");
  };

  const handleSubmit = async () => {
    setError("");
    setLoading(true);
    try {
      // Default to the Google avatar; let the employee override with an uploaded photo.
      const employeeImage = imageFile ? await uploadBusinessLogo(imageFile) : user.picture;

      await submitEmployeeRegistration({
        tokenValue,
        employeeName: user.name,
        employeeEmail: user.email,
        employeeImage,
      });

      setSubmitted(true);
    } catch (err) {
      const status = err?.response?.status;
      if (status === 422) {
        setError("This registration link is invalid or has reached its usage limit.");
      } else if (status === 409) {
        // The backend distinguishes duplicate request, already-employee, and owner-cannot-enroll;
        // show its specific message and fall back to a generic one.
        setError(
          err?.response?.data?.message ||
            "You have already submitted a registration request for this business."
        );
      } else if (status === 404) {
        setError("This registration link was not found. Please ask your manager for a new link.");
      } else {
        setError("Something went wrong. Please try again.");
      }
    } finally {
      setLoading(false);
    }
  };

  if (!isValidLink) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[radial-gradient(circle_at_top_left,_#f4f8ff_0%,_#e8efff_42%,_#dce7fb_100%)] px-4">
        <div className="max-w-md w-full bg-white/80 backdrop-blur border border-rose-200 rounded-2xl shadow-lg p-8 text-center">
          <p className="text-rose-700 font-semibold text-lg mb-2">Invalid Link</p>
          <p className="text-slate-600 text-sm">
            This registration link is missing required information. Please ask your manager for a valid link.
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
          <p className="text-slate-900 font-bold text-xl mb-2">Registration Submitted</p>
          <p className="text-slate-600 text-sm">
            Your registration is pending approval from the business owner. You will be notified once your request has been reviewed.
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
          <p className="text-slate-500 text-sm mt-1">Employee Registration</p>
        </div>

        <div className="bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-lg shadow-blue-950/5 p-6">
          {error && (
            <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm">
              {error}
            </div>
          )}

          {!user ? (
            <>
              <h2 className="text-lg font-bold text-slate-900 mb-1">Sign in to continue</h2>
              <p className="text-sm text-slate-500 mb-6">
                Sign in with your Google account to send a registration request. Your name and email are
                taken from your account. Your manager will review and approve it before you gain access.
              </p>
              <div className="flex justify-center">
                <GoogleLogin
                  onSuccess={login}
                  onError={() => setError("Google sign-in failed. Please try again.")}
                />
              </div>
            </>
          ) : (
            <>
              <h2 className="text-lg font-bold text-slate-900 mb-1">Confirm your registration</h2>
              <p className="text-sm text-slate-500 mb-6">
                Review your details and send the request. Your manager will review and approve it before
                you gain access.
              </p>

              <div className="space-y-5">
                <div className="flex items-center gap-3">
                  <img
                    src={user.picture}
                    alt={user.name}
                    className="w-12 h-12 rounded-full object-cover border border-blue-100 shrink-0"
                  />
                  <div className="min-w-0">
                    <p className="font-medium text-slate-800 truncate">{user.name}</p>
                    <p className="text-sm text-slate-500 truncate">{user.email}</p>
                  </div>
                </div>

                <div>
                  <label className="block text-sm font-medium text-slate-700 mb-2">
                    Use a different photo <span className="text-slate-400 font-normal">(optional)</span>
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
                  {loading ? "Submitting..." : "Request to join"}
                </button>

                <button
                  type="button"
                  onClick={handleSwitchAccount}
                  disabled={loading}
                  className="w-full text-center text-sm text-slate-500 hover:text-slate-800 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  Not you? Switch account
                </button>
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
