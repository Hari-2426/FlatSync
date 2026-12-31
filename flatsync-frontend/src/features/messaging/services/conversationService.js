import { apiRequest } from '../../../services/apiClient';

export const conversationService = {
  async list({ filter = 'ALL', search = '', signal } = {}) {
    const sp = new URLSearchParams();
    if (filter && filter !== 'ALL') sp.set('filter', filter);
    if (search && search.trim()) sp.set('search', search.trim());
    const q = sp.toString();
    const res = await apiRequest(`/conversations${q ? `?${q}` : ''}`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data || [];
  },

  async getOne(conversationId, { signal } = {}) {
    const res = await apiRequest(`/conversations/${conversationId}`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async openFlatmate(profileId) {
    const res = await apiRequest(`/conversations/flatmate/${profileId}`, {
      method: 'POST',
      auth: true,
    });
    return res.data;
  },

  async openPropertyEnquiry(listingId) {
    const res = await apiRequest(`/conversations/property/${listingId}`, {
      method: 'POST',
      auth: true,
    });
    return res.data;
  },

  async getUnreadCount({ signal } = {}) {
    const res = await apiRequest('/conversations/unread-count', {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data || { totalUnread: 0, unreadConversations: 0 };
  },

  async acceptEnquiry(conversationId) {
    const res = await apiRequest(`/conversations/${conversationId}/accept`, {
      method: 'PATCH',
      auth: true,
    });
    return res.data;
  },

  async declineEnquiry(conversationId) {
    const res = await apiRequest(`/conversations/${conversationId}/decline`, {
      method: 'PATCH',
      auth: true,
    });
    return res.data;
  },
};
