import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const balanceService = {
  async getMe({ signal } = {}) {
    return unwrap(await apiRequest('/balances/me', { signal }));
  },
  async getBreakdown({ signal } = {}) {
    return unwrap(await apiRequest('/balances/breakdown', { signal }));
  },
  async getSuggestions({ signal } = {}) {
    return unwrap(await apiRequest('/balances/suggestions', { signal }));
  },
};
