import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const taskSwapService = {
  async list({ signal } = {}) {
    return unwrap(await apiRequest('/task-swaps', { signal }));
  },
  async create(payload) {
    return unwrap(await apiRequest('/task-swaps', { method: 'POST', body: payload }));
  },
  async accept(swapId) {
    return unwrap(await apiRequest(`/task-swaps/${swapId}/accept`, { method: 'POST' }));
  },
  async reject(swapId) {
    return unwrap(await apiRequest(`/task-swaps/${swapId}/reject`, { method: 'POST' }));
  },
  async cancel(swapId) {
    return unwrap(await apiRequest(`/task-swaps/${swapId}/cancel`, { method: 'POST' }));
  },
};
