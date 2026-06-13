import { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { GoogleLogin } from "@react-oauth/google";
import { useAuth } from "../context/AuthContext";

export default function HomePage() {
  const { token, login } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    if (token) {
      navigate("/menu");
    }
  }, [token, navigate]);

  const handleSuccess = (credentialResponse) => {
    login(credentialResponse);
    navigate("/menu");
  };

  const handleError = () => {
    alert("Login failed. Please try again.");
  };

  return (
    <div className="flex flex-col items-center justify-center min-h-screen bg-gray-50">
      <h1 className="text-4xl font-bold text-gray-900 mb-2">TimeTag</h1>
      <p className="text-lg text-gray-600 mb-8">
        Manage your business appointments effortlessly
      </p>
      <GoogleLogin onSuccess={handleSuccess} onError={handleError} />
    </div>
  );
}
