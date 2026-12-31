import { apiRequest } from '../../../services/apiClient';

export const preferenceService = {
  async getLifestyle() {
    const res = await apiRequest('/preferences/lifestyle', { method: 'GET', auth: true });
    return res.data;
  },

  async updateLifestyle(payload) {
    const res = await apiRequest('/preferences/lifestyle', {
      method: 'PUT',
      auth: true,
      body: payload,
    });
    return res.data;
  },

  async getDiscovery() {
    const res = await apiRequest('/preferences/discovery', { method: 'GET', auth: true });
    return res.data;
  },

  async updateDiscovery(payload) {
    const res = await apiRequest('/preferences/discovery', {
      method: 'PUT',
      auth: true,
      body: payload,
    });
    return res.data;
  },
};
