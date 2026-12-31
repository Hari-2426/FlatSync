import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const householdService = {
  async getMine({ signal } = {}) {
    return unwrap(await apiRequest('/households/me', { signal }));
  },
  async getById(householdId, { signal } = {}) {
    return unwrap(await apiRequest(`/households/${householdId}`, { signal }));
  },
  async getSummaryByListing(listingId, { signal } = {}) {
    return unwrap(await apiRequest(`/households/by-listing/${listingId}`, { signal }));
  },
  async create(payload) {
    return unwrap(await apiRequest('/households', { method: 'POST', body: payload }));
  },
  async update(householdId, payload) {
    return unwrap(await apiRequest(`/households/${householdId}`, { method: 'PATCH', body: payload }));
  },
  async archive(householdId) {
    return unwrap(await apiRequest(`/households/${householdId}/archive`, { method: 'POST' }));
  },
  async getRules(householdId, { signal } = {}) {
    return unwrap(await apiRequest(`/households/${householdId}/rules`, { signal }));
  },
  async replaceRules(householdId, rules) {
    return unwrap(await apiRequest(`/households/${householdId}/rules`, {
      method: 'PUT',
      body: { rules },
    }));
  },
  async importRulesFromListing(householdId) {
    return unwrap(await apiRequest(`/households/${householdId}/rules/import-from-listing`, { method: 'POST' }));
  },
  async getActivity(householdId, { cursor = null, limit = 20, signal } = {}) {
    const qs = new URLSearchParams();
    if (cursor) qs.set('cursor', cursor);
    if (limit) qs.set('limit', String(limit));
    return unwrap(await apiRequest(`/households/${householdId}/activity?${qs}`, { signal }));
  },
};
