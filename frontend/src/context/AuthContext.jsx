import { createContext, useContext, useState, useEffect } from "react";
import { GoogleOAuthProvider } from "@react-oauth/google";
import { jwtDecode } from "jwt-decode";
import { resolveAccount } from "../api/businessApi";

const AuthContext = createContext(null);

export function useAuth() {
  return useContext(AuthContext);
}

function AuthProviderInner({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem("google_token"));
  const [user, setUser] = useState(null);
  // The backend account: { id, email, role, phoneVerified, phoneRequired, firstName, lastName, imageUrl }.
  const [account, setAccount] = useState(null);

  useEffect(() => {
    if (token) {
      try {
        const decoded = jwtDecode(token);
        setUser({
          name: decoded.name,
          email: decoded.email,
          picture: decoded.picture,
          firstName: decoded.given_name,
          lastName: decoded.family_name,
        });
      } catch {
        setToken(null);
        localStorage.removeItem("google_token");
      }
    } else {
      setUser(null);
    }
  }, [token]);

  // Resolve the role + phone-verification state whenever the logged-in email
  // changes. Owners come back with phoneRequired=false, so no prompt for them.
  // Clearing on logout is handled in logout(); here we only fetch when present.
  useEffect(() => {
    const email = user?.email;
    if (!email) return;
    let cancelled = false;
    resolveAccount(email, user.firstName, user.lastName, user.picture)
      .then((data) => { if (!cancelled) setAccount(data); })
      .catch(() => { if (!cancelled) setAccount(null); });
    return () => { cancelled = true; };
  }, [user?.email, user?.firstName, user?.lastName, user?.picture]);

  // Re-fetch the account's display fields (e.g. after the user edits their profile) so the nav updates.
  const refreshAccount = () => {
    if (!user?.email) return;
    resolveAccount(user.email, user.firstName, user.lastName, user.picture)
      .then(setAccount)
      .catch(() => {});
  };

  // Called after a successful verification so the prompt closes and won't reappear.
  const markPhoneVerified = () => {
    setAccount((prev) => (prev ? { ...prev, phoneVerified: true } : prev));
  };

  const login = (credentialResponse) => {
    const credential = credentialResponse.credential;
    localStorage.setItem("google_token", credential);
    setToken(credential);
  };

  const logout = () => {
    localStorage.removeItem("google_token");
    setToken(null);
    setUser(null);
    setAccount(null);
  };

  return (
    <AuthContext.Provider value={{ user, token, account, login, logout, markPhoneVerified, refreshAccount }}>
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
