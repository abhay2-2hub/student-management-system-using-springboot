const HOST = window.location.hostname || "127.0.0.1";
export const BACKEND_ORIGIN = `http://${HOST}:8000`;
const API_BASE = `${BACKEND_ORIGIN}/api`;

const STORAGE_KEY = "sms_auth_session";

export function getSession() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function setSession(session) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
}

export function clearSession() {
  localStorage.removeItem(STORAGE_KEY);
}

export async function apiFetch(path, options = {}) {
  const session = getSession();
  const headers = new Headers(options.headers || {});
  if (session?.token) {
    headers.set("Authorization", `Bearer ${session.token}`);
  }
  const isFormData = options.body instanceof FormData;
  if (!isFormData && options.body && typeof options.body === "object" && !(options.body instanceof String)) {
    headers.set("Content-Type", "application/json");
    options = { ...options, body: JSON.stringify(options.body) };
  }

  const res = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
  });

  const data = await res.json().catch(() => ({}));
  if (res.status === 401 && path !== "/login/" && path !== "/logout/") {
    clearSession();
    window.dispatchEvent(new CustomEvent("sms:unauthorized"));
  }
  if (!res.ok) {
    throw new Error(data.error || `Request failed (${res.status})`);
  }
  return data;
}

export async function logoutSession() {
  try {
    await apiFetch("/logout/", { method: "POST" }).catch(() => {});
  } finally {
    clearSession();
  }
}
