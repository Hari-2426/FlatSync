import { apiRequest } from '../../../services/apiClient';

export const messagingService = {
  async getHistory(conversationId, { beforeSequence, afterSequence, limit = 30, signal } = {}) {
    const sp = new URLSearchParams();
    if (beforeSequence != null) sp.set('beforeSequence', String(beforeSequence));
    if (afterSequence != null) sp.set('afterSequence', String(afterSequence));
    sp.set('limit', String(limit));
    const res = await apiRequest(`/conversations/${conversationId}/messages?${sp.toString()}`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async sendMessageRest(conversationId, { clientMessageId, content }) {
    const res = await apiRequest(`/conversations/${conversationId}/messages`, {
      method: 'POST',
      auth: true,
      body: { conversationId, clientMessageId, content },
    });
    return res.data;
  },

  async markDelivered(conversationId, messageSequence) {
    const res = await apiRequest(`/conversations/${conversationId}/delivered`, {
      method: 'PATCH',
      auth: true,
      body: { conversationId, messageSequence },
    });
    return res.data;
  },

  async markRead(conversationId, messageSequence) {
    const res = await apiRequest(`/conversations/${conversationId}/read`, {
      method: 'PATCH',
      auth: true,
      body: { conversationId, messageSequence },
    });
    return res.data;
  },
};
