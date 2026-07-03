import { BrowserRouter, Routes, Route } from "react-router-dom";
import { AuthProvider } from "./context/AuthContext";
import ClientPage from "./pages/ClientPage";
import BusinessPage from "./pages/BusinessPage";
import OwnerPage from "./pages/OwnerPage";
import EmployeeLinkPage from "./pages/EmployeeLinkPage";
import SearchPage from "./pages/SearchPage";
import BusinessDetailPage from "./pages/BusinessDetailPage";
import BookingPage from "./pages/BookingPage";
import MyAppointmentsPage from "./pages/MyAppointmentsPage";
import AppointmentDetailPage from "./pages/AppointmentDetailPage";
import AccountDetailsPage from "./pages/AccountDetailsPage";
import EmployeeDashboardPage from "./pages/EmployeeDashboardPage";
import AdminPage from "./pages/AdminPage";

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<ClientPage />} />
          <Route path="/business" element={<BusinessPage />} />
          <Route path="/owner" element={<OwnerPage />} />
          <Route path="/owner/:section" element={<OwnerPage />} />
          <Route path="/employee-link" element={<EmployeeLinkPage />} />
          <Route path="/search" element={<SearchPage />} />
          <Route path="/businesses/:businessId" element={<BusinessDetailPage />} />
          <Route path="/book/:businessId" element={<BookingPage />} />
          <Route path="/appointments" element={<MyAppointmentsPage />} />
          <Route path="/appointments/:id" element={<AppointmentDetailPage />} />
          <Route path="/account" element={<AccountDetailsPage />} />
          <Route path="/employee" element={<EmployeeDashboardPage />} />
          <Route path="/admin" element={<AdminPage />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
