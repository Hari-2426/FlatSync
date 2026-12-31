import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const settlementService = {
  async list(status = 'ALL', { signal } = {}) {
    return unwrap(await apiRequest(`/settlements?status=${encodeURIComponent(status)}`, { signal }));
  },
  async getDetails(settlementId, { signal } = {}) {
    return unwrap(await apiRequest(`/settlements/${settlementId}`, { signal }));
  },
  async create(payload) {
    return unwrap(await apiRequest('/settlements', { method: 'POST', body: payload }));
  },
  async confirm(settlementId, note = '') {
    return unwrap(await apiRequest(`/settlements/${settlementId}/confirm`, {
      method: 'POST',
      body: note ? { note } : {},
    }));
  },
  async reject(settlementId, reason = '') {
    return unwrap(await apiRequest(`/settlements/${settlementId}/reject`, {
      method: 'POST',
      body: reason ? { reason } : {},
    }));
  },
  async cancel(settlementId) {
    return unwrap(await apiRequest(`/settlements/${settlementId}/cancel`, { method: 'POST' }));
  },
  async requestCorrection(settlementId, reason) {
    return unwrap(await apiRequest(`/settlements/${settlementId}/corrections`, {
      method: 'POST',
      body: { reason },
    }));
  },
  async confirmCorrection(correctionId) {
    return unwrap(await apiRequest(`/settlements/corrections/${correctionId}/confirm`, { method: 'POST' }));
  },
};
