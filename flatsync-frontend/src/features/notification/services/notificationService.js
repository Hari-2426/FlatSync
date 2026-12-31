import { apiRequest } from '../../../services/apiClient';

function unwrap(res) {
  return res?.data ?? res;
}

export const notificationService = {
  async list({ category = null, unreadOnly = false, cursor = null, limit = 20, signal } = {}) {
    const params = new URLSearchParams();
    if (category && category !== 'ALL' && category !== 'UNREAD') {
      params.set('category', category);
    }
    if (unreadOnly || category === 'UNREAD') {
      params.set('unreadOnly', 'true');
    }
    if (cursor) params.set('cursor', cursor);
    if (limit) params.set('limit', String(limit));
    const qs = params.toString();
    const res = await apiRequest(`/notifications${qs ? `?${qs}` : ''}`, { signal });
    return unwrap(res);
  },

  async getUnreadCount({ signal } = {}) {
    const res = await apiRequest('/notifications/unread-count', { signal });
    return unwrap(res);
  },

  async markAsRead(notificationId) {
    const res = await apiRequest(`/notifications/${notificationId}/read`, { method: 'PATCH' });
    return unwrap(res);
  },

  async markAllAsRead() {
    const res = await apiRequest('/notifications/read-all', { method: 'PATCH' });
    return unwrap(res);
  },

  async remove(notificationId) {
    const res = await apiRequest(`/notifications/${notificationId}`, { method: 'DELETE' });
    return unwrap(res);
  },

  async clearRead() {
    const res = await apiRequest('/notifications/read', { method: 'DELETE' });
    return unwrap(res);
  },

  async getPreferences({ signal } = {}) {
    const res = await apiRequest('/notifications/preferences', { signal });
    return unwrap(res);
  },

  async updatePreferences(payload) {
    const res = await apiRequest('/notifications/preferences', {
      method: 'PUT',
      body: payload,
    });
    return unwrap(res);
  },
};
