import { apiRequest } from '../../../services/apiClient';

function buildSearchParams(filters = {}) {
  const sp = new URLSearchParams();
  if (filters.search) sp.set('search', filters.search);
  if (filters.city) sp.set('city', filters.city);
  (filters.localities || []).forEach((loc) => sp.append('localities', loc));
  if (filters.intent) sp.set('intent', filters.intent);
  if (filters.minimumBudget !== '' && filters.minimumBudget != null) {
    sp.set('minimumBudget', String(filters.minimumBudget));
  }
  if (filters.maximumBudget !== '' && filters.maximumBudget != null) {
    sp.set('maximumBudget', String(filters.maximumBudget));
  }
  if (filters.roomPreference) sp.set('roomPreference', filters.roomPreference);
  if (filters.availableNow) sp.set('availableNow', 'true');
  if (filters.moveInWithinDays) sp.set('moveInWithinDays', String(filters.moveInWithinDays));
  if (filters.moveInBy) sp.set('moveInBy', filters.moveInBy);
  if (filters.occupation) sp.set('occupation', filters.occupation);
  if (filters.foodPreference) sp.set('foodPreference', filters.foodPreference);
  if (filters.smoking) sp.set('smoking', filters.smoking);
  if (filters.drinking) sp.set('drinking', filters.drinking);
  if (filters.cleanliness) sp.set('cleanliness', filters.cleanliness);
  if (filters.sleepSchedule) sp.set('sleepSchedule', filters.sleepSchedule);
  if (filters.petPreference) sp.set('petPreference', filters.petPreference);
  if (filters.workingMode) sp.set('workingMode', filters.workingMode);
  if (filters.sort) sp.set('sort', filters.sort);
  sp.set('page', String(filters.page ?? 0));
  sp.set('size', String(filters.size ?? 12));
  return sp;
}

export const flatmateService = {
  async searchFlatmates(filters = {}, { signal } = {}) {
    const sp = buildSearchParams(filters);
    const res = await apiRequest(`/flatmates?${sp.toString()}`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async getDetails(profileId, { signal } = {}) {
    const res = await apiRequest(`/flatmates/${profileId}`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async getCompatibility(profileId, { signal } = {}) {
    const res = await apiRequest(`/flatmates/${profileId}/compatibility`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async getMyProfile({ signal } = {}) {
    const res = await apiRequest('/flatmates/me', {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async getMyPreview({ signal } = {}) {
    const res = await apiRequest('/flatmates/me/preview', {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async updateMyProfile(payload) {
    const res = await apiRequest('/flatmates/me', {
      method: 'PUT',
      auth: true,
      body: payload,
    });
    return res.data;
  },

  async updateVisibility(visibility) {
    const res = await apiRequest('/flatmates/me/visibility', {
      method: 'PATCH',
      auth: true,
      body: { visibility },
    });
    return res.data;
  },
};
