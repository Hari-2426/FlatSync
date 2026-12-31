import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

function buildQuery(params = {}) {
  const sp = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') {
      sp.set(k, String(v));
    }
  });
  const qs = sp.toString();
  return qs ? `?${qs}` : '';
}

function getClientTimezone() {
  try {
    return Intl.DateTimeFormat().resolvedOptions().timeZone || 'Asia/Kolkata';
  } catch {
    return 'Asia/Kolkata';
  }
}

export const dashboardService = {
  async getDashboard({ months = 6, scope = 'PERSONAL', weekStart = null, signal } = {}) {
    const timezone = getClientTimezone();
    const qs = buildQuery({ months, scope, weekStart, timezone });
    return unwrap(await apiRequest(`/dashboard${qs}`, { method: 'GET', signal }));
  },

  async getSummary({ signal } = {}) {
    const timezone = getClientTimezone();
    const qs = buildQuery({ timezone });
    return unwrap(await apiRequest(`/dashboard/summary${qs}`, { method: 'GET', signal }));
  },

  async getAttention({ page = 0, size = 5, category = null, expand = false, signal } = {}) {
    const qs = buildQuery({ page, size, category, expand: expand ? 'true' : undefined });
    return unwrap(await apiRequest(`/dashboard/attention${qs}`, { method: 'GET', signal }));
  },

  async getFinancial({ months = 6, scope = 'PERSONAL', signal } = {}) {
    const qs = buildQuery({ months, scope });
    return unwrap(await apiRequest(`/dashboard/financial${qs}`, { method: 'GET', signal }));
  },

  async getPlanner({ weekStart = null, signal } = {}) {
    const qs = buildQuery({ weekStart });
    return unwrap(await apiRequest(`/dashboard/planner${qs}`, { method: 'GET', signal }));
  },
};
