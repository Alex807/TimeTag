import axios from "axios";

const api = axios.create({
  baseURL: "/api/v1",
  headers: { "Content-Type": "application/json" },
}); 

export async function uploadBusinessLogo(file) {
  const formData = new FormData();
  formData.append("file", file);
  // Do NOT set Content-Type manually — Axios auto-sets multipart/form-data with boundary
  const response = await axios.post("/api/v1/upload/logo", formData);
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
  const response = await api.get("/business", { params: { ownerEmail } });
  return response.data;
};

export const updateBusiness = async (id, requesterEmail, data) => {
  const response = await api.put(`/business/${id}`, data, {
    params: { requesterEmail },
  });
  return response.data;
};

export const deleteBusiness = async (id, requesterEmail) => {
  await api.delete(`/business/${id}`, { params: { requesterEmail } });
};

// --- Employee Registration Token ---

export const generateRegistrationToken = async (businessId, ownerEmail, maxUses) => {
  const response = await api.post("/registration-tokens", { businessId, ownerEmail, maxUses });
  return response.data; // { id, businessId, tokenValue, maxUses, usedCount, active, createdAt }
};

// --- Employee Registration (public, no auth) ---

export const submitEmployeeRegistration = async ({ tokenValue, employeeName, employeeImage, employeeEmail }) => {
  const response = await api.post("/employee-registrations", {
    tokenValue,
    employeeName,
    employeeImage,
    employeeEmail,
  });
  return response.data;
};

// --- Pending Approvals (owner-only) ---

export const getPendingRegistrations = async (businessId, ownerEmail) => {
  const response = await api.get(`/businesses/${businessId}/pending-employee-registrations`, {
    params: { ownerEmail },
  });
  return response.data;
};

export const approveRegistration = async (registrationId, ownerEmail) => {
  // ownerEmail is a @RequestParam on the backend, so it must go in the query string, not the body.
  const response = await api.patch(`/employee-registrations/${registrationId}/approve`, null, {
    params: { ownerEmail },
  });
  return response.data;
};

export const rejectRegistration = async (registrationId, ownerEmail) => {
  const response = await api.patch(`/employee-registrations/${registrationId}/reject`, null, {
    params: { ownerEmail },
  });
  return response.data;
};

export const bulkApproveRegistrations = async (businessId, registrationIds, ownerEmail) => {
  const response = await api.patch("/employee-registrations/bulk-approve", {
    businessId,
    registrationIds,
    ownerEmail,
  });
  // { totalRequested, approved, skipped, results: [{ id, success, message }] }
  return response.data;
};

export const bulkRejectRegistrations = async (businessId, registrationIds, ownerEmail) => {
  const response = await api.patch("/employee-registrations/bulk-reject", {
    businessId,
    registrationIds,
    ownerEmail,
  });
  // { totalRequested, rejected, skipped, results: [{ id, success, message }] }
  return response.data;
};
