import { BrowserRouter, Routes, Route } from "react-router-dom";
import { AuthProvider } from "./context/AuthContext";
import ClientPage from "./pages/ClientPage";
import BusinessPage from "./pages/BusinessPage";
import MenuPage from "./pages/MenuPage";
import EmployeeLinkPage from "./pages/EmployeeLinkPage";

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<ClientPage />} />
          <Route path="/business" element={<BusinessPage />} />
          <Route path="/menu" element={<MenuPage />} />
          <Route path="/employee-link" element={<EmployeeLinkPage />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
