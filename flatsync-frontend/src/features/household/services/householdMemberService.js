import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const householdMemberService = {
  async list(householdId, { signal } = {}) {
    return unwrap(await apiRequest(`/households/${householdId}/members`, { signal }));
  },
  async remove(householdId, targetUserId) {
    return unwrap(await apiRequest(`/households/${householdId}/members/${targetUserId}`, { method: 'DELETE' }));
  },
  async leave(householdId) {
    return unwrap(await apiRequest(`/households/${householdId}/leave`, { method: 'POST' }));
  },
  async requestAdminTransfer(householdId, targetUserId) {
    return unwrap(await apiRequest(`/households/${householdId}/admin-transfer`, {
      method: 'POST',
      body: { targetUserId },
    }));
  },
  async getPendingTransfer({ signal } = {}) {
    return unwrap(await apiRequest('/households/admin-transfers/me', { signal }));
  },
  async respondToTransfer(transferId, action) {
    return unwrap(await apiRequest(`/households/admin-transfers/${transferId}/respond?action=${action}`, {
      method: 'POST',
    }));
  },
  async cancelTransfer(transferId) {
    return unwrap(await apiRequest(`/households/admin-transfers/${transferId}`, { method: 'DELETE' }));
  },
};
