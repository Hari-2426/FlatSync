import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const householdInvitationService = {
  async create(householdId, payload = {}) {
    return unwrap(await apiRequest(`/households/${householdId}/invitations`, {
      method: 'POST',
      body: payload,
    }));
  },
  async listForHousehold(householdId, { signal } = {}) {
    return unwrap(await apiRequest(`/households/${householdId}/invitations`, { signal }));
  },
  async listMyPending({ signal } = {}) {
    return unwrap(await apiRequest('/households/invitations/me', { signal }));
  },
  async previewByToken(token, { signal } = {}) {
    return unwrap(await apiRequest(`/households/invitations/preview?token=${encodeURIComponent(token)}`, { signal }));
  },
  async previewByCode(code, { signal } = {}) {
    return unwrap(await apiRequest(`/households/invitations/preview?code=${encodeURIComponent(code)}`, { signal }));
  },
  async revoke(householdId, invitationId) {
    return unwrap(await apiRequest(`/households/${householdId}/invitations/${invitationId}`, { method: 'DELETE' }));
  },
};
