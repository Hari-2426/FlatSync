import { apiRequest } from '../../../services/apiClient';

export const locationService = {
  async searchLocations(query = '', { includeProperties = false, limit = 10, signal } = {}) {
    const params = new URLSearchParams();
    if (query.trim()) params.set('query', query.trim());
    params.set('includeProperties', String(Boolean(includeProperties)));
    params.set('limit', String(limit));

    const res = await apiRequest(`/locations/search?${params.toString()}`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data || [];
  },

  async getPopularCities({ signal } = {}) {
    const res = await apiRequest('/locations/popular', {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data || [];
  },

  async getSelectedLocation({ signal } = {}) {
    const res = await apiRequest('/locations/selected', {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data || null;
  },

  async updateSelectedLocation({ locationMode, city = null, state = null, locality = null, locationSource = 'MANUAL' }) {
    const res = await apiRequest('/locations/selected', {
      method: 'PUT',
      auth: true,
      body: {
        locationMode,
        city: locationMode === 'CITY' ? city : null,
        state: locationMode === 'CITY' ? state || null : null,
        locality: locationMode === 'CITY' ? locality || null : null,
        locationSource,
      },
    });
    return res.data;
  },

  async getRecentLocations({ signal } = {}) {
    const res = await apiRequest('/locations/recent', {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data || [];
  },

  async removeRecentLocation(id) {
    await apiRequest(`/locations/recent/${id}`, {
      method: 'DELETE',
      auth: true,
    });
  },

  async clearRecentLocations() {
    await apiRequest('/locations/recent', {
      method: 'DELETE',
      auth: true,
    });
  },

  async reverseGeocode(latitude, longitude) {
    const res = await apiRequest('/locations/reverse-geocode', {
      method: 'POST',
      auth: true,
      body: { latitude, longitude },
    });
    return res.data;
  },
};
