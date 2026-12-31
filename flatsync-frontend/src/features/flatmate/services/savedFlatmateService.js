import { apiRequest } from '../../../services/apiClient';

export const savedFlatmateService = {
  async list({ search = '', page = 0, size = 12, signal } = {}) {
    const sp = new URLSearchParams();
    if (search.trim()) sp.set('search', search.trim());
    sp.set('page', String(page));
    sp.set('size', String(size));
    const res = await apiRequest(`/saved-flatmates?${sp.toString()}`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async listIds({ signal } = {}) {
    const res = await apiRequest('/saved-flatmates/ids', {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data || [];
  },

  async save(profileId) {
    const res = await apiRequest(`/saved-flatmates/${profileId}`, {
      method: 'PUT',
      auth: true,
    });
    return res.data;
  },

  async unsave(profileId) {
    const res = await apiRequest(`/saved-flatmates/${profileId}`, {
      method: 'DELETE',
      auth: true,
    });
    return res.data;
  },
};
