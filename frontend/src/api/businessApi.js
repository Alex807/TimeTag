import axios from "axios";

// No default Content-Type: Axios sets application/json for object bodies and the correct
// multipart/form-data boundary for FormData uploads automatically.
const api = axios.create({
  baseURL: "/api/v1",
});

// Attach the Google ID token (saved at login) as a Bearer token on every request. The backend
// verifies it and derives the caller's identity from it — emails are no longer sent by the client.
api.interceptors.request.use((config) => {
  const token = localStorage.getItem("google_token");
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Google ID tokens expire (~1h). A 401 means the token is missing/expired/invalid: drop it and
// reload so the app falls back to the login screen. Guarded on a token having been present to
// avoid reload loops on genuinely anonymous calls.
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && localStorage.getItem("google_token")) {
      localStorage.removeItem("google_token");
      window.location.reload();
    }
    return Promise.reject(error);
  }
);

export async function uploadBusinessLogo(file) {
  const formData = new FormData();
  formData.append("file", file);
  // Go through the shared instance so the Bearer token is attached; Axios sets the multipart
  // Content-Type (with boundary) itself because no default is forced.
  const response = await api.post("/upload/logo", formData);
  return response.data.url;
}

export const registerBusiness = async (data) => {
  const response = await api.post("/business", data);
  return response.data;
};

// --- Account / role (called right after Google login) ---

export const resolveAccount = async (email) => {
  const response = await api.post("/accounts/resolve", { email });
  // { id, email, role, phoneVerified, phoneRequired }
  return response.data;
};

// --- Phone verification ---

export const requestPhoneCode = async (accountId, phoneNumber) => {
  const response = await api.post(`/accounts/${accountId}/phone/verification`, { phoneNumber });
  // { status, maskedPhoneNumber, expiresAt }
  return response.data;
};

export const confirmPhoneCode = async (accountId, code) => {
  const response = await api.post(`/accounts/${accountId}/phone/verification/confirm`, { code });
  // { status, maskedPhoneNumber, expiresAt }
  return response.data;
};

export const getMyBusinesses = async (ownerEmail) => {
  const response = await api.get("/business");
  return response.data;
};

export const updateBusiness = async (id, data) => {
  const response = await api.put(`/business/${id}`, data);
  return response.data;
};

export const deleteBusiness = async (id) => {
  await api.delete(`/business/${id}`);
};

// --- Services (offerings a business provides) ---

export const createService = async (data) => {
  // data: { businessId, name, description, price, durationMinutes, category }
  const response = await api.post("/services", data);
  return response.data;
};

export const getServices = async (businessId) => {
  const response = await api.get("/services", { params: { businessId } });
  return response.data;
};

export const updateService = async (id, data) => {
  const response = await api.put(`/services/${id}`, data);
  return response.data;
};

export const deleteService = async (id) => {
  await api.delete(`/services/${id}`);
};

// --- Staff assigned to a service ---

export const getServiceEmployees = async (serviceId) => {
  const response = await api.get(`/services/${serviceId}/employees`);
  return response.data; // [{ employeeId, name, imageUrl }]
};

export const assignEmployeeToService = async (serviceId, employeeId) => {
  const response = await api.post(`/services/${serviceId}/employees`, { employeeId });
  return response.data;
};

export const unassignEmployeeFromService = async (serviceId, employeeId) => {
  await api.delete(`/services/${serviceId}/employees/${employeeId}`);
};

// --- Employees of a business (owner-only listing) ---

export const getEmployeesForBusiness = async (businessId) => {
  const response = await api.get(`/businesses/${businessId}/employees`);
  return response.data; // [{ id, businessId, name, imageUrl, email, createdAt }]
};

// --- Employee Registration Token ---

export const generateRegistrationToken = async (businessId, maxUses) => {
  const response = await api.post("/registration-tokens", { businessId, maxUses });
  return response.data; // { id, businessId, tokenValue, maxUses, usedCount, active, createdAt }
};

// --- Employee Registration (authenticated; identity comes from the verified token) ---

export const submitEmployeeRegistration = async ({ tokenValue, employeeImage }) => {
  const response = await api.post("/employee-registrations", { tokenValue, employeeImage });
  return response.data;
};

// --- Pending Approvals (owner-only) ---

export const getPendingRegistrations = async (businessId) => {
  const response = await api.get(`/businesses/${businessId}/pending-employee-registrations`);
  return response.data;
};

export const approveRegistration = async (registrationId) => {
  const response = await api.patch(`/employee-registrations/${registrationId}/approve`);
  return response.data;
};

export const rejectRegistration = async (registrationId) => {
  const response = await api.patch(`/employee-registrations/${registrationId}/reject`);
  return response.data;
};

export const bulkApproveRegistrations = async (businessId, registrationIds) => {
  const response = await api.patch("/employee-registrations/bulk-approve", {
    businessId,
    registrationIds,
  });
  // { totalRequested, approved, skipped, results: [{ id, success, message }] }
  return response.data;
};

export const bulkRejectRegistrations = async (businessId, registrationIds) => {
  const response = await api.patch("/employee-registrations/bulk-reject", {
    businessId,
    registrationIds,
  });
  // { totalRequested, rejected, skipped, results: [{ id, success, message }] }
  return response.data;
};
