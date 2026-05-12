import axios from "axios";

const api = axios.create({
  baseURL: "/api/v1",
  headers: { "Content-Type": "application/json" },
});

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
