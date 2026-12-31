import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const householdJoinRequestService = {
  async submit(payload) {
    return unwrap(await apiRequest('/households/join-requests', { method: 'POST', body: payload }));
  },
  async listForHousehold(householdId, { signal } = {}) {
    return unwrap(await apiRequest(`/households/${householdId}/join-requests`, { signal }));
  },
  async listMyPending({ signal } = {}) {
    return unwrap(await apiRequest('/households/join-requests/me', { signal }));
  },
  async review(householdId, requestId, action) {
    return unwrap(await apiRequest(`/households/${householdId}/join-requests/${requestId}`, {
      method: 'PATCH',
      body: { action },
    }));
  },
  async cancel(requestId) {
    return unwrap(await apiRequest(`/households/join-requests/${requestId}`, { method: 'DELETE' }));
  },
};
