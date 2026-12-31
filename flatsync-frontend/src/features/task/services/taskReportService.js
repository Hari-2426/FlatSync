import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const taskReportService = {
  async getSummary(period = 'THIS_MONTH', { signal } = {}) {
    return unwrap(await apiRequest(`/tasks/reports/summary?period=${encodeURIComponent(period)}`, { signal }));
  },
  async getMembers(period = 'THIS_MONTH', { signal } = {}) {
    return unwrap(await apiRequest(`/tasks/reports/members?period=${encodeURIComponent(period)}`, { signal }));
  },
  async getCategories(period = 'THIS_MONTH', { signal } = {}) {
    return unwrap(await apiRequest(`/tasks/reports/categories?period=${encodeURIComponent(period)}`, { signal }));
  },
};
