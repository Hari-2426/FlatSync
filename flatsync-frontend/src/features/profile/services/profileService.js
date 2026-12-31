import { apiRequest, getAccessToken, getApiBaseUrl } from '../../../services/apiClient';

/**
 * Authenticated Profile API service.
 * Reuses the existing centralized API client (in-memory JWT + single shared refresh).
 */
export const profileService = {
  async getMyProfile() {
    const res = await apiRequest('/profile/me', { method: 'GET', auth: true });
    return res.data;
  },

  async updatePersonalInfo(payload) {
    const res = await apiRequest('/profile/personal-info', {
      method: 'PUT',
      auth: true,
      body: payload,
    });
    return res.data;
  },

  async updateAddress(payload) {
    const res = await apiRequest('/profile/address', {
      method: 'PUT',
      auth: true,
      body: payload,
    });
    return res.data;
  },

  async getPurposes() {
    const res = await apiRequest('/profile/purposes', { method: 'GET', auth: true });
    return res.data;
  },

  async updatePurposes(purposes) {
    const res = await apiRequest('/profile/purposes', {
      method: 'PUT',
      auth: true,
      body: { purposes },
    });
    return res.data;
  },

  async getCompletion() {
    const res = await apiRequest('/profile/completion', { method: 'GET', auth: true });
    return res.data;
  },

  async uploadProfilePicture(file) {
    const formData = new FormData();
    formData.append('file', file);

    const token = getAccessToken();
    const headers = token ? { Authorization: `Bearer ${token}` } : {};

    const response = await fetch(`${getApiBaseUrl()}/profile/picture`, {
      method: 'POST',
      headers,
      credentials: 'include',
      body: formData,
    });

    const parsed = await response.json().catch(() => null);
    if (!response.ok) {
      const err = new Error(parsed?.message || 'Could not upload profile picture.');
      err.code = parsed?.code || 'UPLOAD_ERROR';
      throw err;
    }
    return parsed.data;
  },

  async deleteProfilePicture() {
    await apiRequest('/profile/picture', { method: 'DELETE', auth: true });
  },

  /**
   * Fetches an authenticated avatar image as a temporary Object URL
   * so the Bearer JWT is properly attached without exposing public files.
   */
  async fetchAvatarObjectUrl(profileImageUrl) {
    if (!profileImageUrl) return null;
    const token = getAccessToken();
    const headers = token ? { Authorization: `Bearer ${token}` } : {};
    const fullUrl = profileImageUrl.startsWith('http')
      ? profileImageUrl
      : `${getApiBaseUrl().replace(/\/api\/v1$/, '')}${profileImageUrl}`;

    const response = await fetch(fullUrl, {
      method: 'GET',
      headers,
      credentials: 'include',
    });
    if (!response.ok) return null;
    const blob = await response.blob();
    return URL.createObjectURL(blob);
  },
};
