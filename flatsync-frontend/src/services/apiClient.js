/**
 * Centralized API Client for FlatSync.
 *
 * Security & Resilience features:
 * - Access token stored strictly in JS memory (never localStorage/sessionStorage).
 * - Sends HttpOnly refresh cookies via credentials: 'include'.
 * - Single shared refresh promise prevents duplicate concurrent /auth/refresh calls.
 * - Retries a failed authenticated request AT MOST ONCE after refreshing.
 * - Normalizes backend ErrorResponseDTO { success, code, message, errors }.
 */

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

let inMemoryAccessToken = null;
let sharedRefreshPromise = null;
let onSessionExpiredCallback = null;

export function setAccessToken(token) {
  inMemoryAccessToken = token || null;
}

export function getAccessToken() {
  return inMemoryAccessToken;
}

export function clearAccessToken() {
  inMemoryAccessToken = null;
}

export function setSessionExpiredHandler(handler) {
  onSessionExpiredCallback = handler;
}

export function getApiBaseUrl() {
  return API_BASE_URL;
}

export class ApiError extends Error {
  constructor(message, { status = 0, code = 'API_ERROR', errors = null } = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.errors = errors;
  }
}

async function parseJsonSafe(response) {
  try {
    return await response.json();
  } catch {
    return null;
  }
}

function buildApiError(response, body) {
  const fallback =
    response.status >= 500
      ? 'Server error. Please try again in a moment.'
      : 'Request failed. Please check your details and try again.';
  return new ApiError(body?.message || fallback, {
    status: response.status,
    code: body?.code || 'API_ERROR',
    errors: body?.errors || null,
  });
}

async function executeRefreshRequest() {
  try {
    const response = await fetch(`${API_BASE_URL}/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
    });

    const body = await parseJsonSafe(response);
    if (response.status === 401 || response.status === 403) {
      clearAccessToken();
      return null;
    }
    if (!response.ok || !body?.data?.accessToken) {
      // Transient 5xx — do not treat as definitive logout
      return null;
    }

    setAccessToken(body.data.accessToken);
    return body.data;
  } catch {
    // Temporary network interruption / aborted request — never wipe active credentials
    return null;
  }
}

/**
 * Idempotent server-managed session restoration (POST /api/v1/auth/session).
 * Does NOT rotate the refresh token, so rapid F5 reloads, aborted responses,
 * and simultaneous browser tabs can never trigger false-positive reuse revocation.
 */
export async function restoreServerSession() {
  try {
    const response = await fetch(`${API_BASE_URL}/auth/session`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
    });

    const body = await parseJsonSafe(response);
    if (response.status === 401 || response.status === 403) {
      clearAccessToken();
      return { status: 'unauthenticated', data: null };
    }
    if (!response.ok || !body?.data?.accessToken) {
      return { status: 'transient_error', data: null };
    }

    setAccessToken(body.data.accessToken);
    return { status: 'authenticated', data: body.data };
  } catch {
    // Aborted/offline request — do not destroy session
    return { status: 'transient_error', data: null };
  }
}

/**
 * Single shared refresh-token request (plus Web Locks serialization across tabs).
 * Prevents React StrictMode, concurrent 401 responses, and simultaneous browser
 * tabs from racing against single-use refresh token rotation.
 */
export async function refreshAccessToken() {
  if (sharedRefreshPromise) {
    return sharedRefreshPromise;
  }

  const run = async () => {
    if (typeof navigator !== 'undefined' && navigator.locks?.request) {
      return navigator.locks.request('flatsync-auth-refresh', executeRefreshRequest);
    }
    return executeRefreshRequest();
  };

  sharedRefreshPromise = run().finally(() => {
    sharedRefreshPromise = null;
  });

  return sharedRefreshPromise;
}

/**
 * Performs an HTTP request against the FlatSync Spring Boot API.
 *
 * @param {string} path - API path relative to /api/v1 (e.g. '/auth/login', '/users/me')
 * @param {object} options
 * @param {string} [options.method='GET']
 * @param {object} [options.body]
 * @param {boolean} [options.auth=true] - Attach in-memory Bearer access token & refresh on 401
 * @param {boolean} [options._retried=false] - Internal single-retry guard
 */
export async function apiRequest(
  path,
  { method = 'GET', body, auth = true, headers = {}, signal, _retried = false } = {}
) {
  const requestHeaders = {
    Accept: 'application/json',
    ...headers,
  };

  if (body !== undefined) {
    requestHeaders['Content-Type'] = 'application/json';
  }

  if (auth && inMemoryAccessToken) {
    requestHeaders.Authorization = `Bearer ${inMemoryAccessToken}`;
  }

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers: requestHeaders,
      credentials: 'include',
      signal,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch (err) {
    if (err?.name === 'AbortError') {
      throw err;
    }
    throw new ApiError(
      'Unable to reach the FlatSync server. Please check that the backend is running.',
      { status: 0, code: 'NETWORK_ERROR' }
    );
  }

  // Automatic single retry on 401 for authenticated requests
  if (response.status === 401 && auth && !_retried) {
    const refreshed = await refreshAccessToken();
    if (refreshed?.accessToken) {
      return apiRequest(path, { method, body, auth, headers, signal, _retried: true });
    }
    onSessionExpiredCallback?.();
  }

  const parsed = await parseJsonSafe(response);
  if (!response.ok) {
    throw buildApiError(response, parsed);
  }

  return parsed;
}
