import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const expenseService = {
  async preview(payload, { signal } = {}) {
    return unwrap(await apiRequest('/expenses/preview', { method: 'POST', body: payload, signal }));
  },
  async create(payload) {
    return unwrap(await apiRequest('/expenses', { method: 'POST', body: payload }));
  },
  async list(params = {}, { signal } = {}) {
    const qs = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '') qs.set(k, String(v));
    });
    return unwrap(await apiRequest(`/expenses?${qs.toString()}`, { signal }));
  },
  async getDetails(expenseId, { signal } = {}) {
    return unwrap(await apiRequest(`/expenses/${expenseId}`, { signal }));
  },
  async update(expenseId, payload) {
    return unwrap(await apiRequest(`/expenses/${expenseId}`, { method: 'PUT', body: payload }));
  },
  async remove(expenseId, reason = '') {
    const qs = reason ? `?reason=${encodeURIComponent(reason)}` : '';
    return unwrap(await apiRequest(`/expenses/${expenseId}${qs}`, { method: 'DELETE' }));
  },
  async confirmPayer(expenseId) {
    return unwrap(await apiRequest(`/expenses/${expenseId}/confirm-payer`, { method: 'POST' }));
  },
  async rejectPayer(expenseId, reason = '') {
    const qs = reason ? `?reason=${encodeURIComponent(reason)}` : '';
    return unwrap(await apiRequest(`/expenses/${expenseId}/reject-payer${qs}`, { method: 'POST' }));
  },
};
