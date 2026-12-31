import { apiRequest } from '../../../services/apiClient';

export const savedPropertyService = {
  async save(listingId) {
    const res = await apiRequest(`/saved-listings/${listingId}`, {
      method: 'PUT',
      auth: true,
    });
    return res.data;
  },

  async unsave(listingId) {
    const res = await apiRequest(`/saved-listings/${listingId}`, {
      method: 'DELETE',
      auth: true,
    });
    return res.data;
  },

  async list({ search = '', listingType = '', sort = 'RECENT', page = 0, size = 12 } = {}) {
    const params = new URLSearchParams();
    if (search.trim()) params.set('search', search.trim());
    if (listingType) params.set('listingType', listingType);
    params.set('sort', sort);
    params.set('page', String(page));
    params.set('size', String(size));
    const res = await apiRequest(`/saved-listings?${params.toString()}`, {
      method: 'GET',
      auth: true,
    });
    return res.data;
  },

  async getCount() {
    const res = await apiRequest('/saved-listings/count', {
      method: 'GET',
      auth: true,
    });
    return res.data?.count ?? 0;
  },

  async getIds() {
    const res = await apiRequest('/saved-listings/ids', {
      method: 'GET',
      auth: true,
    });
    return res.data || [];
  },
};
