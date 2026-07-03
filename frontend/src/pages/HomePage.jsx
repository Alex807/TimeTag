import { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { GoogleLogin } from "@react-oauth/google";
import { useAuth } from "../context/AuthContext";
import { useLanguage } from "../context/LanguageContext";

export default function HomePage() {
  const { token, login } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();

  useEffect(() => {
    if (token) {
      navigate("/owner");
    }
  }, [token, navigate]);

  const handleSuccess = (credentialResponse) => {
    login(credentialResponse);
    navigate("/owner");
  };

  const handleError = () => {
    alert(t("common.loginFailed"));
  };

  return (
    <div className="flex flex-col items-center justify-center min-h-screen bg-gray-50">
      <h1 className="text-4xl font-bold text-gray-900 mb-2">TimeTag</h1>
      <p className="text-lg text-gray-600 mb-8">
        {t("home.subtitle")}
      </p>
      <GoogleLogin onSuccess={handleSuccess} onError={handleError} />
    </div>
  );
}
