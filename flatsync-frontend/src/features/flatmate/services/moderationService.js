import { apiRequest } from '../../../services/apiClient';

export const moderationService = {
  async block(profileId) {
    await apiRequest(`/blocks/${profileId}`, {
      method: 'POST',
      auth: true,
    });
  },

  async unblock(profileId) {
    await apiRequest(`/blocks/${profileId}`, {
      method: 'DELETE',
      auth: true,
    });
  },

  async listBlocked({ signal } = {}) {
    const res = await apiRequest('/blocks', {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data || [];
  },

  async report({ reportedProfileId, reason, description }) {
    const res = await apiRequest('/reports', {
      method: 'POST',
      auth: true,
      body: { reportedProfileId, reason, description: description?.trim() || null },
    });
    return res.data;
  },
};
