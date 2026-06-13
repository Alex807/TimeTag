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
