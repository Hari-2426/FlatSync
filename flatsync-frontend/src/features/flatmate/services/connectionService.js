import { apiRequest } from '../../../services/apiClient';

export const connectionService = {
  async sendRequest(profileId) {
    const res = await apiRequest(`/connections/requests/${profileId}`, {
      method: 'POST',
      auth: true,
    });
    return res.data;
  },

  async getReceived({ page = 0, size = 12, signal } = {}) {
    const res = await apiRequest(`/connections/requests/received?page=${page}&size=${size}`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async getSent({ page = 0, size = 12, signal } = {}) {
    const res = await apiRequest(`/connections/requests/sent?page=${page}&size=${size}`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async getCounts({ signal } = {}) {
    const res = await apiRequest('/connections/requests/count', {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data || { receivedPending: 0, sentPending: 0 };
  },

  async accept(requestId) {
    const res = await apiRequest(`/connections/requests/${requestId}/accept`, {
      method: 'PATCH',
      auth: true,
    });
    return res.data;
  },

  async decline(requestId) {
    const res = await apiRequest(`/connections/requests/${requestId}/decline`, {
      method: 'PATCH',
      auth: true,
    });
    return res.data;
  },

  async cancel(requestId) {
    const res = await apiRequest(`/connections/requests/${requestId}`, {
      method: 'DELETE',
      auth: true,
    });
    return res.data;
  },

  async listConnections({ search = '', page = 0, size = 12, signal } = {}) {
    const sp = new URLSearchParams();
    if (search.trim()) sp.set('search', search.trim());
    sp.set('page', String(page));
    sp.set('size', String(size));
    const res = await apiRequest(`/connections?${sp.toString()}`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async removeConnection(connectionId) {
    const res = await apiRequest(`/connections/${connectionId}`, {
      method: 'DELETE',
      auth: true,
    });
    return res.data;
  },
};
