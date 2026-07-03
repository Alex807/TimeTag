import axios from "axios";

// No default Content-Type: Axios sets application/json for object bodies and the correct
// multipart/form-data boundary for FormData uploads automatically.
const api = axios.create({
  baseURL: "/api/v1",
});

// Attach the Google ID token (saved at login) as a Bearer token on every request. The backend
// verifies it and derives the caller's identity from it — emails are no longer sent by the client.
api.interceptors.request.use((config) => {
  // A request can carry its own token (e.g. an employee submitting a registration) via `withToken`;
  // those opt out of the stored owner token so they never hijack the owner's session.
  if (config._skipAuthHandling) return config;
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
    // A one-off `withToken` request must not clear the owner's stored session on its own 401.
    if (
      error.response?.status === 401 &&
      localStorage.getItem("google_token") &&
      !error.config?._skipAuthHandling
    ) {
      localStorage.removeItem("google_token");
      window.location.reload();
    }
    return Promise.reject(error);
  }
);

// Per-request config that authenticates with a SPECIFIC Google ID token instead of the stored owner
// one — used by the employee self-registration flow so the owner's session is never touched. The
// `_skipAuthHandling` flag tells both interceptors to leave the global token alone for this request.
const withToken = (token) =>
  token ? { headers: { Authorization: `Bearer ${token}` }, _skipAuthHandling: true } : undefined;

export async function uploadBusinessLogo(file, authToken) {
  const formData = new FormData();
  formData.append("file", file);
  // Go through the shared instance so the Bearer token is attached; Axios sets the multipart
  // Content-Type (with boundary) itself because no default is forced. `authToken` (optional)
  // authenticates as a specific user (employee registration) rather than the stored owner token.
  const response = await api.post("/upload/logo", formData, withToken(authToken));
  return response.data.url;
}

// Uploads up to 10 gallery photos in a single multipart request (each appended under the same "files"
// field, read as List<MultipartFile> on the backend) and returns their Cloudinary CDN URLs in order.
// Those URLs go into the business payload's `galleryImages`.
export async function uploadBusinessGallery(files, authToken) {
  const formData = new FormData();
  files.forEach((file) => formData.append("files", file));
  const response = await api.post("/upload/gallery", formData, withToken(authToken));
  return response.data.urls;
}

export const registerBusiness = async (data) => {
  const response = await api.post("/business", data);
  return response.data;
};

// --- Account / role (called right after Google login) ---

export const resolveAccount = async (firstName, lastName, picture) => {
  // Identity (email) comes from the verified Google token, not the body; firstName/lastName/picture are
  // just display seeds the backend applies on first login only.
  const response = await api.post("/accounts/resolve", { firstName, lastName, picture });
  // { id, email, role, phoneVerified, phoneRequired, firstName, lastName, imageUrl }
  return response.data;
};

// --- Account profile (the signed-in user's own account; identity from the token) ---

export const getMyProfile = async () => {
  const response = await api.get("/accounts/me");
  return response.data; // { id, email, role, firstName, lastName, imageUrl, description, phoneNumber, phoneVerified }
};

export const updateMyProfile = async ({ firstName, lastName, description }) => {
  const response = await api.patch("/accounts/me", { firstName, lastName, description });
  return response.data;
};

export const uploadMyAvatar = async (file) => {
  const formData = new FormData();
  formData.append("file", file);
  const response = await api.post("/accounts/me/avatar", formData);
  return response.data;
};

export const deleteMyAvatar = async () => {
  const response = await api.delete("/accounts/me/avatar");
  return response.data;
};

// --- Phone verification ---

export const requestPhoneCode = async (phoneNumber) => {
  // Operates on the caller's own account; the backend derives identity from the verified token.
  const response = await api.post("/accounts/me/phone/verification", { phoneNumber });
  // { status, maskedPhoneNumber, expiresAt }
  return response.data;
};

export const confirmPhoneCode = async (code) => {
  const response = await api.post("/accounts/me/phone/verification/confirm", { code });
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
  return response.data; // [{ id, businessId, name, imageUrl, email, description, createdAt }]
};

export const updateEmployeeDescription = async (employeeId, description) => {
  const response = await api.patch(`/employees/${employeeId}`, { description });
  return response.data; // EmployeeResponse
};

// --- Employee working hours (weekly schedule) ---

export const getEmployeeSchedule = async (employeeId) => {
  const response = await api.get(`/employees/${employeeId}/working-hours`);
  return response.data; // [{ id, employeeId, dayOfWeek, startTime, endTime }]
};

export const setEmployeeSchedule = async (employeeId, days) => {
  // days: [{ dayOfWeek, startTime, endTime }] — replaces the whole week
  const response = await api.put(`/employees/${employeeId}/working-hours`, { days });
  return response.data;
};

// --- Available booking slots ---

export const getAvailableSlots = async (serviceId, date, employeeId, granularity, excludeAppointmentId) => {
  // date: "YYYY-MM-DD"; employeeId optional (omit for "any qualified employee").
  // granularity: 15 | 30 | 60 minutes between offered start times (defaults to 15 server-side).
  // excludeAppointmentId (optional): ignore this appointment when computing availability — used by the
  // reschedule picker so the booking being moved doesn't hide its own current/nearby slots.
  const params = { date };
  if (employeeId) params.employeeId = employeeId;
  if (granularity) params.granularity = granularity;
  if (excludeAppointmentId) params.excludeAppointmentId = excludeAppointmentId;
  const response = await api.get(`/services/${serviceId}/available-slots`, { params });
  // { date, durationMinutes, employees: [{ employeeId, employeeName, slots: [ISO instants] }] }
  return response.data;
};

// --- Appointments (client booking) ---

export const createAppointment = async (data) => {
  // data: { serviceId, employeeId, startTime (ISO instant), notes? }
  const response = await api.post("/appointments", data);
  return response.data; // AppointmentResponse
};

export const getMyAppointments = async () => {
  const response = await api.get("/appointments/me");
  return response.data; // [AppointmentResponse] newest first
};

export const getAppointmentById = async (appointmentId) => {
  // One of the caller's own appointments (for the detail page); 403/404 otherwise.
  const response = await api.get(`/appointments/${appointmentId}`);
  return response.data; // AppointmentResponse
};

export const cancelAppointment = async (appointmentId) => {
  await api.patch(`/appointments/${appointmentId}/cancel`);
};

export const rescheduleAppointment = async (appointmentId, newStartTime) => {
  // newStartTime: ISO instant string. The client moves their own confirmed appointment (same
  // service + employee) to a new time. Returns the updated AppointmentResponse.
  const response = await api.patch(`/appointments/${appointmentId}/reschedule`, { newStartTime });
  return response.data;
};

// --- Owner calendar ---

export const getEmployeeCalendar = async (employeeId, weekStart) => {
  // weekStart: "YYYY-MM-DD" (a Monday)
  const response = await api.get(`/employees/${employeeId}/appointments`, { params: { weekStart } });
  return response.data; // [OwnerAppointmentResponse]
};

// Owner read-only view of an employee's breaks for the week (overlaid on the owner calendar).
export const getEmployeeCalendarBreaks = async (employeeId, weekStart) => {
  const response = await api.get(`/employees/${employeeId}/breaks`, { params: { weekStart } });
  return response.data; // [{ id, employeeId, startTime, endTime, reason }]
};

// Owner moves a confirmed appointment in a business they own to a new time (ownership checked server-side).
export const rescheduleAppointmentAsOwner = async (appointmentId, newStartTime) => {
  const response = await api.patch(`/owner/appointments/${appointmentId}/reschedule`, { newStartTime });
  return response.data; // AppointmentResponse
};

// --- Client discovery (landing search + booking flow reads) ---

export const searchServices = async ({ q, category, location, date, from, to } = {}) => {
  const params = {};
  if (q) params.q = q;
  if (category) params.category = category;
  if (location) params.location = location;
  if (date) params.date = date; // "YYYY-MM-DD"
  if (from) params.from = from; // "HH:mm"
  if (to) params.to = to; // "HH:mm"
  const response = await api.get("/search/services", { params });
  // { results: [{ business: {...}, matchingServices: [...] }], widenedCounty: "Timiș" | null }
  return response.data;
};

// Selectable service categories for the search bar / owner forms: [{ value, label }]. Public.
export const getCategories = async () => {
  const response = await api.get("/categories");
  return response.data;
};

// Live service-name suggestions: ["Men's haircut", ...]. Optionally narrowed by category. Public.
export const getServiceSuggestions = async (q, category) => {
  const params = {};
  if (q) params.q = q;
  if (category) params.category = category;
  const response = await api.get("/services/suggestions", { params });
  return response.data;
};

// Romanian locality autocomplete: [{ name }], most populous first. Public.
export const getLocations = async (q) => {
  const response = await api.get("/locations", { params: { q } });
  return response.data;
};

// Same as getLocations but flattened to just the locality names — for the typeahead inputs.
export const getLocationNames = async (q) => {
  const list = await getLocations(q);
  return list.map((loc) => loc.name);
};

export const getBusinessProfile = async (businessId) => {
  const response = await api.get(`/business/${businessId}`);
  return response.data; // { id, businessName, businessLogo, galleryImages, category, address, latitude, longitude }
};

export const getBusinessServices = async (businessId) => {
  const response = await api.get(`/businesses/${businessId}/services`);
  return response.data; // active services for the business
};

export const getServiceProfessionals = async (serviceId) => {
  const response = await api.get(`/services/${serviceId}/professionals`);
  return response.data; // [{ employeeId, name, imageUrl, description }]
};

// --- Employee Registration Token ---

export const generateRegistrationToken = async (businessId, maxUses) => {
  const response = await api.post("/registration-tokens", { businessId, maxUses });
  return response.data; // { id, businessId, tokenValue, maxUses, usedCount, active, createdAt }
};

// --- Employee Registration (authenticated; identity comes from the verified token) ---

export const submitEmployeeRegistration = async ({ tokenValue, employeeImage }, authToken) => {
  // `authToken` is the registering employee's Google ID token: the backend derives the employee's
  // identity from it, and `withToken` scopes it to this request so the owner stays logged in.
  const response = await api.post("/employee-registrations", { tokenValue, employeeImage }, withToken(authToken));
  return response.data;
};

// --- Admin (admin-only) ---

// Wipes ALL application data (DB rows + Cloudinary uploads) so the app can run from scratch. Identity
// comes from the Bearer token; the backend authorizes against the admin email allowlist (403 if not).
export const deleteSystemData = async () => {
  await api.delete("/admin/system-data");
};

// Aggregate platform counts for the admin dashboard. Admin-only (backend requires ROLE_ADMIN).
export const getAdminStats = async () => {
  const response = await api.get("/admin/stats");
  return response.data; // { businessesTotal, businessesActive, usersTotal, owners, employees, clients, appointments..., servicesTotal, reviewsTotal }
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

// --- Owner: remove an employee (soft delete; their appointments are kept) ---

export const removeEmployee = async (employeeId) => {
  await api.delete(`/employees/${employeeId}`);
};

// --- Employee dashboard (self-service; identity + authorization from the token) ---

// The businesses the signed-in employee works at: [{ employeeId, businessId, businessName, name, imageUrl, description }].
export const getMyEmployeeMemberships = async () => {
  const response = await api.get("/employees/me");
  return response.data;
};

export const getMyEmployeeWorkingHours = async (employeeId) => {
  const response = await api.get("/employees/me/working-hours", { params: { employeeId } });
  return response.data; // [{ id, employeeId, dayOfWeek, startTime, endTime }] — read-only
};

export const getMyEmployeeAppointments = async (employeeId, weekStart) => {
  // weekStart: "YYYY-MM-DD" (a Monday)
  const response = await api.get("/employees/me/appointments", { params: { employeeId, weekStart } });
  return response.data; // [{ id, employeeId, clientName, clientEmail, serviceName, startTime, endTime, status, notes, reminderSentAt }]
};

export const getMyEmployeeBreaks = async (employeeId, weekStart) => {
  const response = await api.get("/employees/me/breaks", { params: { employeeId, weekStart } });
  return response.data; // [{ id, employeeId, startTime, endTime, reason }]
};

export const createMyEmployeeBreak = async (employeeId, { startTime, endTime, reason }) => {
  // startTime/endTime: ISO instant strings
  const response = await api.post("/employees/me/breaks", { startTime, endTime, reason }, { params: { employeeId } });
  return response.data;
};

export const deleteMyEmployeeBreak = async (employeeId, breakId) => {
  await api.delete(`/employees/me/breaks/${breakId}`, { params: { employeeId } });
};

export const sendMyEmployeeAppointmentReminder = async (employeeId, appointmentId) => {
  // Emails the client a reminder for this appointment (the employee owns it). Returns { sentAt }.
  const response = await api.post(`/employees/me/appointments/${appointmentId}/reminder`, null, { params: { employeeId } });
  return response.data;
};

export const getReminderSettings = async () => {
  // Reminder config the dashboard mirrors (e.g. the resend cooldown). Returns { cooldownMinutes }.
  const response = await api.get("/employees/me/reminder-settings");
  return response.data;
};

// --- Reviews & ratings ---

// The caller reviews their OWN completed appointment. body: { rating (1–5), comment? }. Returns the
// created ReviewResponse.
export const submitAppointmentReview = async (appointmentId, { rating, comment }) => {
  const response = await api.post(`/appointments/${appointmentId}/review`, { rating, comment });
  return response.data;
};

// The caller's own review for an appointment; the caller uses a 404 to mean "not reviewed yet".
export const getAppointmentReview = async (appointmentId) => {
  const response = await api.get(`/appointments/${appointmentId}/review`);
  return response.data;
};

export const updateAppointmentReview = async (appointmentId, { rating, comment }) => {
  const response = await api.put(`/appointments/${appointmentId}/review`, { rating, comment });
  return response.data;
};

export const deleteAppointmentReview = async (appointmentId) => {
  await api.delete(`/appointments/${appointmentId}/review`);
};

// Public: all reviews for a business, newest first.
export const getBusinessReviews = async (businessId) => {
  const response = await api.get(`/businesses/${businessId}/reviews`);
  return response.data; // [{ id, rating, comment, clientName, employeeName, serviceName, createdAt, ... }]
};

// Public: a business's aggregate rating. Returns { averageRating, reviewCount }.
export const getBusinessReviewSummary = async (businessId) => {
  const response = await api.get(`/businesses/${businessId}/reviews/summary`);
  return response.data;
};

// Public: per-professional aggregate ratings for a business — [{ employeeId, averageRating, reviewCount }].
export const getProfessionalReviewSummaries = async (businessId) => {
  const response = await api.get(`/businesses/${businessId}/professionals/reviews/summary`);
  return response.data;
};

// Owner-only: reply to a review of a business they own (creates or updates the reply). Returns the
// updated ReviewResponse (now carrying ownerReply / ownerReplyAt).
export const replyToReview = async (reviewId, reply) => {
  const response = await api.put(`/reviews/${reviewId}/reply`, { reply });
  return response.data;
};

// Owner-only: remove their reply from a review.
export const deleteReviewReply = async (reviewId) => {
  await api.delete(`/reviews/${reviewId}/reply`);
};
