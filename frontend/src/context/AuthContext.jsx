import { createContext, useContext, useState, useEffect } from "react";
import { GoogleOAuthProvider } from "@react-oauth/google";
import { jwtDecode } from "jwt-decode";

const AuthContext = createContext(null);

export function useAuth() {
  return useContext(AuthContext);
}

function AuthProviderInner({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem("google_token"));
  const [user, setUser] = useState(null);

  useEffect(() => {
    if (token) {
      try {
        const decoded = jwtDecode(token);
        setUser({ name: decoded.name, email: decoded.email, picture: decoded.picture });
      } catch {
        setToken(null);
        localStorage.removeItem("google_token");
      }
    } else {
      setUser(null);
    }
  }, [token]);

  const login = (credentialResponse) => {
    const credential = credentialResponse.credential;
    localStorage.setItem("google_token", credential);
    setToken(credential);
  };

  const logout = () => {
    localStorage.removeItem("google_token");
    setToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, token, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function AuthProvider({ children }) {
  const clientId = import.meta.env.VITE_GOOGLE_CLIENT_ID;

  return (
    <GoogleOAuthProvider clientId={clientId}>
      <AuthProviderInner>{children}</AuthProviderInner>
    </GoogleOAuthProvider>
  );
}
