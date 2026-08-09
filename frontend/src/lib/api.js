import { getToken } from "./auth";

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080";

async function request(path, { method = "GET", body, isFormData = false, auth = true } = {}) {
  const headers = {};

  if (!isFormData) {
    headers["Content-Type"] = "application/json";
  }

  if (auth) {
    const token = getToken();
    if (token) {
      headers["Authorization"] = `Bearer ${token}`;
    }
  }

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers,
      body: isFormData ? body : body ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new Error("Unable to reach the server. Please check your connection and try again.");
  }

  let data = null;
  const contentType = response.headers.get("content-type") || "";
  if (contentType.includes("application/json")) {
    try {
      data = await response.json();
    } catch {
      data = null;
    }
  }

  if (!response.ok) {
    const message = data?.message || `Request failed (${response.status})`;
    const error = new Error(message);
    error.status = response.status;
    throw error;
  }

  return data;
}

export const api = {
  register: (email, password) =>
    request("/api/v1/auth/register", { method: "POST", body: { email, password }, auth: false }),

  login: (email, password) =>
    request("/api/v1/auth/login", { method: "POST", body: { email, password }, auth: false }),

  loginWithGoogle: (idToken) =>
    request("/api/v1/auth/google", { method: "POST", body: { idToken }, auth: false }),

  getPreferences: () => request("/api/v1/preferences", { method: "GET" }),

  savePreferences: (preferences) =>
    request("/api/v1/preferences", { method: "PUT", body: preferences }),

  uploadResume: (file) => {
    const formData = new FormData();
    formData.append("file", file);
    return request("/api/v1/resume", { method: "POST", body: formData, isFormData: true });
  },

  getMatches: (page = 0, size = 20) =>
    request(`/api/v1/matches?page=${page}&size=${size}`, { method: "GET" }),

  updateMatchStatus: (jobId, status) =>
    request(`/api/v1/matches/${jobId}/status`, { method: "PUT", body: { status } }),
};

export default api;
