import { apiRequest } from '../../../services/apiClient';

export const recentlyViewedService = {
  recordView(listingId) {
    return apiRequest(`/users/me/recently-viewed/${listingId}`, { method: 'POST' });
  },

  list({ page = 0, size = 10, signal } = {}) {
    return apiRequest(`/users/me/recently-viewed?page=${page}&size=${size}`, { method: 'GET', signal });
  },
};
