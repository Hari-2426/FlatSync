const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

let inMemoryAdminToken = null;
let sharedRestorePromise = null;
let onAdminExpired = null;

export function setAdminAccessToken(t) { inMemoryAdminToken = t || null; }
export function getAdminAccessToken() { return inMemoryAdminToken; }
export function clearAdminAccessToken() { inMemoryAdminToken = null; }
export function setAdminSessionExpiredHandler(fn) { onAdminExpired = fn; }

export class AdminApiError extends Error {
  constructor(message, { status = 0, code = 'API_ERROR' } = {}) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

export async function restoreAdminSession() {
  if (sharedRestorePromise) return sharedRestorePromise;
  sharedRestorePromise = (async () => {
    try {
      const res = await fetch(`${API_BASE_URL}/admin/auth/session`, {
        method: 'POST',
        credentials: 'include',
        headers: { Accept: 'application/json' },
      });
      if (!res.ok) {
        if (res.status === 401 || res.status === 403) clearAdminAccessToken();
        return null;
      }
      const json = await res.json().catch(() => null);
      if (json?.data?.accessToken) {
        setAdminAccessToken(json.data.accessToken);
        return json.data;
      }
      return null;
    } catch {
      return null;
    }
  })().finally(() => { sharedRestorePromise = null; });
  return sharedRestorePromise;
}

export async function adminRequest(path, { method = 'GET', body, auth = true, signal, _retried = false } = {}) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (auth && inMemoryAdminToken) headers.Authorization = `Bearer ${inMemoryAdminToken}`;

  const res = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers,
    credentials: 'include',
    signal,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (res.status === 401 && auth && !_retried) {
    const restored = await restoreAdminSession();
    if (restored?.accessToken) {
      return adminRequest(path, { method, body, auth, signal, _retried: true });
    }
    onAdminExpired?.();
  }

  const parsed = await res.json().catch(() => null);
  if (!res.ok) {
    throw new AdminApiError(parsed?.message || 'Request failed.', {
      status: res.status,
      code: parsed?.code || 'API_ERROR',
    });
  }
  return parsed && Object.prototype.hasOwnProperty.call(parsed, 'success') ? parsed.data : parsed;
}
