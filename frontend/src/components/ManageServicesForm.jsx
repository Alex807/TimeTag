import { useCallback, useEffect, useMemo, useState } from "react";
import {
  getMyBusinesses,
  getServices,
  createService,
  updateService,
  deleteService,
  getServiceEmployees,
  assignEmployeeToService,
  unassignEmployeeFromService,
  getEmployeesForBusiness,
  getCategories,
} from "../api/businessApi";

// "HOME_SERVICES" -> "Home services". The selectable categories themselves come from
// GET /categories (the backend enum is the single source of truth); this just formats a raw value.
const categoryLabel = (category) =>
  category ? category.charAt(0) + category.slice(1).toLowerCase().replace(/_/g, " ") : "";

// A soft colored pill per category (falls back to a neutral pill for any uncolored value).
const CATEGORY_BADGE = {
  BEAUTY: "bg-fuchsia-50 text-fuchsia-700 border-fuchsia-200",
  HAIR: "bg-amber-50 text-amber-700 border-amber-200",
  BARBER: "bg-orange-50 text-orange-700 border-orange-200",
  NAILS: "bg-pink-50 text-pink-700 border-pink-200",
  SKINCARE: "bg-rose-50 text-rose-700 border-rose-200",
  MASSAGE: "bg-teal-50 text-teal-700 border-teal-200",
  WELLNESS: "bg-emerald-50 text-emerald-700 border-emerald-200",
  FITNESS: "bg-lime-50 text-lime-700 border-lime-200",
  MEDICAL: "bg-red-50 text-red-700 border-red-200",
  DENTAL: "bg-cyan-50 text-cyan-700 border-cyan-200",
  PET: "bg-yellow-50 text-yellow-700 border-yellow-200",
  HOME_SERVICES: "bg-sky-50 text-sky-700 border-sky-200",
  AUTO: "bg-zinc-50 text-zinc-700 border-zinc-200",
  EDUCATION: "bg-indigo-50 text-indigo-700 border-indigo-200",
  LEGAL: "bg-violet-50 text-violet-700 border-violet-200",
  OTHER: "bg-slate-50 text-slate-700 border-slate-200",
};
const badgeClass = (category) => CATEGORY_BADGE[category] || CATEGORY_BADGE.OTHER;

// Up to two initials for the avatar fallback.
const initials = (name) =>
  (name || "")
    .split(" ")
    .filter(Boolean)
    .map((part) => part[0])
    .slice(0, 2)
    .join("")
    .toUpperCase();

const initialForm = {
  name: "",
  description: "",
  price: "",
  durationMinutes: "",
  category: "",
};

export default function ManageServicesForm({ ownerEmail }) {
  // Businesses (to pick which one we are managing services for)
  const [businesses, setBusinesses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [selectedBusinessId, setSelectedBusinessId] = useState("");

  // Service categories for the create/edit dropdown (from the backend enum). [{ value, label }]
  const [categories, setCategories] = useState([]);

  // Services of the selected business
  const [services, setServices] = useState([]);
  const [loadingServices, setLoadingServices] = useState(false);
  const [servicesError, setServicesError] = useState("");

  // Staff: all employees of the business, plus per-service assignments
  // (assignments: { [serviceId]: [{ employeeId, name, imageUrl }] }).
  const [employees, setEmployees] = useState([]);
  const [assignments, setAssignments] = useState({});
  const [expandedId, setExpandedId] = useState(null);
  const [assignBusy, setAssignBusy] = useState(null); // `${serviceId}:${employeeId}` in flight
  const [assignError, setAssignError] = useState("");

  // Create / edit form
  const [form, setForm] = useState(initialForm);
  const [errors, setErrors] = useState({});
  const [serverErrors, setServerErrors] = useState([]);
  const [successMessage, setSuccessMessage] = useState("");
  const [saving, setSaving] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [deletingId, setDeletingId] = useState(null);

  // Load the owner's businesses once.
  useEffect(() => {
    const fetchBusinesses = async () => {
      setLoading(true);
      setError("");
      try {
        const data = await getMyBusinesses();
        setBusinesses(data);
        if (data.length > 0) {
          setSelectedBusinessId((current) => current || String(data[0].id));
        }
      } catch {
        setError("Failed to load businesses.");
      } finally {
        setLoading(false);
      }
    };

    if (ownerEmail) {
      fetchBusinesses();
    }
  }, [ownerEmail]);

  // Load the category options once (shared with the client search bar).
  useEffect(() => {
    let ignore = false;
    getCategories()
      .then((data) => {
        if (!ignore) setCategories(data);
      })
      .catch(() => {});
    return () => {
      ignore = true;
    };
  }, []);

  const selectedBusiness = useMemo(
    () => businesses.find((business) => String(business.id) === String(selectedBusinessId)),
    [businesses, selectedBusinessId]
  );
  const currency = selectedBusiness?.currency || "";

  // Load the selected business's services and their staff assignments.
  const loadServices = useCallback(async () => {
    if (!selectedBusinessId) {
      setServices([]);
      setAssignments({});
      return;
    }
    setLoadingServices(true);
    setServicesError("");
    try {
      const data = await getServices(selectedBusinessId);
      setServices(data);
      // Fetch assigned staff for each service in parallel (small dataset).
      const entries = await Promise.all(
        data.map(async (svc) => {
          try {
            const staff = await getServiceEmployees(svc.id);
            return [svc.id, staff];
          } catch {
            return [svc.id, []];
          }
        })
      );
      setAssignments(Object.fromEntries(entries));
    } catch {
      setServicesError("Failed to load services.");
    } finally {
      setLoadingServices(false);
    }
  }, [selectedBusinessId]);

  useEffect(() => {
    loadServices();
  }, [loadServices]);

  // Load the business's employees (the candidates for assignment).
  const loadEmployees = useCallback(async () => {
    if (!selectedBusinessId) {
      setEmployees([]);
      return;
    }
    try {
      const data = await getEmployeesForBusiness(selectedBusinessId);
      setEmployees(data);
    } catch {
      setEmployees([]);
    }
  }, [selectedBusinessId]);

  useEffect(() => {
    loadEmployees();
  }, [loadEmployees]);

  const resetForm = () => {
    setForm(initialForm);
    setEditingId(null);
    setErrors({});
  };

  const handleSelectBusiness = (e) => {
    setSelectedBusinessId(e.target.value);
    resetForm();
    setServerErrors([]);
    setSuccessMessage("");
    setExpandedId(null);
    setAssignError("");
  };

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
    setErrors((prev) => ({ ...prev, [name]: "" }));
  };

  const validate = () => {
    const errs = {};

    if (!form.name.trim()) errs.name = "Required";
    else if (form.name.length > 150) errs.name = "Max 150 characters";

    if (form.description.length > 1000) errs.description = "Max 1000 characters";

    const price = String(form.price).trim();
    if (!price) errs.price = "Required";
    else if (!/^\d+(\.\d{1,2})?$/.test(price)) errs.price = "Enter a valid price (max 2 decimals)";

    const duration = String(form.durationMinutes).trim();
    if (!duration) errs.durationMinutes = "Required";
    else if (!/^\d+$/.test(duration)) errs.durationMinutes = "Whole minutes only";
    else if (Number(duration) < 5 || Number(duration) > 480) errs.durationMinutes = "Must be 5–480 minutes";

    if (!form.category) errs.category = "Required";

    return errs;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setServerErrors([]);
    setSuccessMessage("");

    if (!selectedBusinessId) {
      setServerErrors(["Select a business first."]);
      return;
    }

    const errs = validate();
    if (Object.keys(errs).length > 0) {
      setErrors(errs);
      return;
    }

    const fields = {
      name: form.name.trim(),
      description: form.description.trim() || null,
      price: Number(form.price),
      durationMinutes: Number(form.durationMinutes),
      category: form.category,
    };

    setSaving(true);
    try {
      if (editingId) {
        await updateService(editingId, fields);
        setSuccessMessage(`Service "${fields.name}" updated.`);
      } else {
        await createService({ businessId: selectedBusinessId, ...fields });
        setSuccessMessage(`Service "${fields.name}" created.`);
      }
      resetForm();
      loadServices();
    } catch (err) {
      if (err.response) {
        const data = err.response.data;
        if (err.response.status === 400 && data.validationErrors) {
          setServerErrors(data.validationErrors);
        } else if (err.response.status === 403) {
          setServerErrors(["You do not have permission to manage this service."]);
        } else if (err.response.status === 404) {
          setServerErrors(["The service or business was not found."]);
        } else {
          setServerErrors([data.message || "An error occurred."]);
        }
      } else {
        setServerErrors(["Network error. Please try again."]);
      }
    } finally {
      setSaving(false);
    }
  };

  const handleEdit = (service) => {
    setEditingId(service.id);
    setForm({
      name: service.name,
      description: service.description || "",
      price: String(service.price),
      durationMinutes: String(service.durationMinutes),
      category: service.category,
    });
    setErrors({});
    setServerErrors([]);
    setSuccessMessage("");
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const handleDelete = async (service) => {
    const confirmed = window.confirm(
      `Delete "${service.name}"? It will no longer be bookable.`
    );
    if (!confirmed) return;

    setDeletingId(service.id);
    setServerErrors([]);
    setSuccessMessage("");
    try {
      await deleteService(service.id);
      setSuccessMessage(`"${service.name}" deleted.`);
      if (editingId === service.id) resetForm();
      loadServices();
    } catch (err) {
      const status = err.response?.status;
      if (status === 403) setServicesError("You do not have permission to delete this service.");
      else if (status === 404) setServicesError("Service not found.");
      else setServicesError("An unexpected error occurred.");
    } finally {
      setDeletingId(null);
    }
  };

  const toggleExpand = (serviceId) =>
    setExpandedId((current) => (current === serviceId ? null : serviceId));

  const isAssigned = (serviceId, employeeId) =>
    (assignments[serviceId] || []).some((a) => a.employeeId === employeeId);

  const toggleAssignment = async (service, employee) => {
    const key = `${service.id}:${employee.id}`;
    const assigned = isAssigned(service.id, employee.id);
    setAssignBusy(key);
    setAssignError("");
    try {
      if (assigned) {
        await unassignEmployeeFromService(service.id, employee.id);
        setAssignments((prev) => ({
          ...prev,
          [service.id]: (prev[service.id] || []).filter((a) => a.employeeId !== employee.id),
        }));
      } else {
        const added = await assignEmployeeToService(service.id, employee.id);
        setAssignments((prev) => ({
          ...prev,
          [service.id]: [...(prev[service.id] || []), added],
        }));
      }
    } catch {
      setAssignError("Could not update staff assignment. Please try again.");
    } finally {
      setAssignBusy(null);
    }
  };

  const inputClass = (field) =>
    `w-full border rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-400 ${errors[field] ? "border-red-400" : "border-gray-300"}`;

  return (
    <div className="max-w-3xl mx-auto">
      <div className="mb-6 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
        <h2 className="text-2xl font-bold text-slate-900">Manage Services</h2>
        <p className="text-sm text-slate-600 mt-1">
          Add the services a business offers — clients book these. Pick a business, then create or edit its services and assign staff.
        </p>
      </div>

      {loading && <p className="text-slate-600">Loading businesses...</p>}

      {!loading && error && (
        <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">{error}</div>
      )}

      {!loading && !error && businesses.length === 0 && (
        <p className="text-slate-600">You need at least one business before adding services.</p>
      )}

      {!loading && !error && businesses.length > 0 && (
        <>
          {/* Business selector */}
          <div className="mb-4 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-5">
            <label className="block text-sm font-medium text-slate-700 mb-2">Business</label>
            <select
              value={selectedBusinessId}
              onChange={handleSelectBusiness}
              className="w-full border border-blue-200 rounded-lg px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-blue-400"
            >
              {businesses.map((business) => (
                <option key={business.id} value={business.id}>
                  {business.businessName}
                </option>
              ))}
            </select>
          </div>

          {/* Feedback */}
          {successMessage && (
            <div className="mb-4 p-3 bg-emerald-50 text-emerald-800 border border-emerald-200 rounded-lg text-sm shadow-sm">{successMessage}</div>
          )}
          {serverErrors.length > 0 && (
            <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">
              <ul className="list-disc list-inside">
                {serverErrors.map((err, i) => <li key={i}>{err}</li>)}
              </ul>
            </div>
          )}

          {/* Create / edit form */}
          <form onSubmit={handleSubmit} className="space-y-4 rounded-2xl bg-white/80 backdrop-blur border border-blue-200/60 shadow-lg shadow-blue-950/5 p-6 mb-6">
            <h3 className="text-lg font-semibold text-slate-800">{editingId ? "Edit service" : "New service"}</h3>

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">Name *</label>
              <input
                type="text"
                name="name"
                value={form.name}
                onChange={handleChange}
                className={`${inputClass("name")} bg-white`}
              />
              {errors.name && <p className="text-red-500 text-xs mt-1">{errors.name}</p>}
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">Category *</label>
              <select
                name="category"
                value={form.category}
                onChange={handleChange}
                className={`${inputClass("category")} bg-white`}
              >
                <option value="">Select category</option>
                {categories.map((c) => (
                  <option key={c.value} value={c.value}>{c.label}</option>
                ))}
              </select>
              {errors.category && <p className="text-red-500 text-xs mt-1">{errors.category}</p>}
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div>
                <label className="block text-sm font-medium text-slate-700 mb-1">
                  Price{currency ? ` (${currency})` : ""} *
                </label>
                <input
                  type="number"
                  name="price"
                  value={form.price}
                  onChange={handleChange}
                  min="0"
                  step="0.01"
                  className={`${inputClass("price")} bg-white`}
                />
                {errors.price && <p className="text-red-500 text-xs mt-1">{errors.price}</p>}
              </div>
              <div>
                <label className="block text-sm font-medium text-slate-700 mb-1">Duration (minutes) *</label>
                <input
                  type="number"
                  name="durationMinutes"
                  value={form.durationMinutes}
                  onChange={handleChange}
                  min="5"
                  max="480"
                  step="5"
                  className={`${inputClass("durationMinutes")} bg-white`}
                />
                {errors.durationMinutes && <p className="text-red-500 text-xs mt-1">{errors.durationMinutes}</p>}
              </div>
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">Description</label>
              <textarea
                name="description"
                value={form.description}
                onChange={handleChange}
                rows={3}
                className={`${inputClass("description")} bg-white`}
              />
              {errors.description && <p className="text-red-500 text-xs mt-1">{errors.description}</p>}
            </div>

            <div className="flex gap-3">
              <button
                type="submit"
                disabled={saving}
                className="py-2 px-4 bg-slate-900 hover:bg-slate-700 text-white font-medium rounded-lg transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-lg shadow-slate-900/10"
              >
                {saving ? "Saving..." : editingId ? "Update service" : "Create service"}
              </button>
              {editingId && (
                <button
                  type="button"
                  onClick={resetForm}
                  className="py-2 px-4 border border-slate-300 text-slate-700 hover:bg-slate-100 rounded-lg transition-colors"
                >
                  Cancel
                </button>
              )}
            </div>
          </form>

          {/* Staff-assignment error (transient; does not hide the list) */}
          {assignError && (
            <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">{assignError}</div>
          )}

          {/* Services list */}
          {loadingServices && <p className="text-slate-600">Loading services...</p>}

          {!loadingServices && servicesError && (
            <div className="mb-4 p-3 bg-rose-50 text-rose-800 border border-rose-200 rounded-lg text-sm shadow-sm">{servicesError}</div>
          )}

          {!loadingServices && !servicesError && services.length === 0 && (
            <p className="text-slate-600">No services yet. Add your first one above.</p>
          )}

          {!loadingServices && !servicesError && services.length > 0 && (
            <div className="space-y-4">
              {services.map((service) => {
                const assignedStaff = assignments[service.id] || [];
                const expanded = expandedId === service.id;
                return (
                  <div
                    key={service.id}
                    className="p-4 bg-white/85 backdrop-blur border border-blue-200/60 rounded-2xl shadow-md shadow-blue-950/5"
                  >
                    <div className="flex items-start justify-between gap-4">
                      <div className="min-w-0">
                        <div className="flex items-center gap-2 flex-wrap">
                          <p className="font-bold text-slate-900 truncate">{service.name}</p>
                          <span className={`px-2 py-0.5 text-xs rounded-full border ${badgeClass(service.category)}`}>
                            {categoryLabel(service.category)}
                          </span>
                        </div>
                        {service.description && (
                          <p className="text-sm text-slate-600 mt-1">{service.description}</p>
                        )}
                        <p className="text-sm text-slate-700 mt-1 font-medium">
                          {Number(service.price).toFixed(2)} {currency} · {service.durationMinutes} min
                        </p>
                        {/* Assigned staff chips */}
                        <div className="mt-2 flex items-center gap-1.5 flex-wrap">
                          <span className="text-xs text-slate-500 mr-1">Staff:</span>
                          {assignedStaff.length === 0 ? (
                            <span className="text-xs text-slate-400">none yet</span>
                          ) : (
                            assignedStaff.map((staff) => (
                              <span
                                key={staff.employeeId}
                                title={staff.name}
                                className="inline-flex items-center justify-center w-6 h-6 rounded-full overflow-hidden bg-blue-100 text-blue-800 text-[10px] font-semibold border border-blue-200"
                              >
                                {staff.imageUrl ? (
                                  <img src={staff.imageUrl} alt={staff.name} className="w-full h-full object-cover" referrerPolicy="no-referrer" />
                                ) : (
                                  initials(staff.name)
                                )}
                              </span>
                            ))
                          )}
                        </div>
                      </div>
                      <div className="flex gap-2 shrink-0">
                        <button
                          onClick={() => handleEdit(service)}
                          className="px-3 py-1 text-sm bg-blue-50 text-blue-800 hover:bg-blue-100 rounded-md transition-colors"
                        >
                          Edit
                        </button>
                        <button
                          onClick={() => handleDelete(service)}
                          disabled={deletingId === service.id}
                          className="px-3 py-1 text-sm bg-rose-50 text-rose-700 hover:bg-rose-100 rounded-md transition-colors disabled:opacity-50"
                        >
                          {deletingId === service.id ? "Deleting..." : "Delete"}
                        </button>
                      </div>
                    </div>

                    {/* Assign-staff expandable panel */}
                    <div className="mt-3 border-t border-blue-100 pt-3">
                      <button
                        type="button"
                        onClick={() => toggleExpand(service.id)}
                        className="text-sm font-medium text-blue-700 hover:text-blue-900 transition-colors"
                      >
                        {expanded ? "Hide staff ▲" : "Assign staff ▼"}
                      </button>

                      {expanded && (
                        <div className="mt-3">
                          {employees.length === 0 ? (
                            <p className="text-xs text-slate-500">
                              No employees yet. Add staff via Manage Employees.
                            </p>
                          ) : (
                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                              {employees.map((employee) => {
                                const checked = isAssigned(service.id, employee.id);
                                const busy = assignBusy === `${service.id}:${employee.id}`;
                                return (
                                  <label
                                    key={employee.id}
                                    className="flex items-center gap-2 text-sm text-slate-700 px-2 py-1 rounded-md hover:bg-blue-50/60"
                                  >
                                    <input
                                      type="checkbox"
                                      checked={checked}
                                      disabled={busy}
                                      onChange={() => toggleAssignment(service, employee)}
                                      className="accent-blue-600 disabled:opacity-50"
                                    />
                                    <span className="truncate">{employee.name}</span>
                                  </label>
                                );
                              })}
                            </div>
                          )}
                        </div>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </>
      )}
    </div>
  );
}
