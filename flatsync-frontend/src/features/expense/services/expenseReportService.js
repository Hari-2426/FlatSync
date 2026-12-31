import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const expenseReportService = {
  async getSummary({ scope = 'PERSONAL', months = 6 } = {}, { signal } = {}) {
    return unwrap(await apiRequest(`/expenses/reports/summary?scope=${encodeURIComponent(scope)}&months=${months}`, { signal }));
  },
};
