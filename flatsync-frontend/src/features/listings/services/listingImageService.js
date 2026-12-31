import { apiRequest, getAccessToken, getApiBaseUrl } from '../../../services/apiClient';

/**
 * Authenticated listing image API service.
 * Uses XMLHttpRequest for real per-image upload progress and Bearer fetch for
 * authorized preview retrieval (no public draft image exposure).
 */
export const listingImageService = {
  uploadWithProgress(listingId, file, onProgress) {
    return new Promise((resolve, reject) => {
      const xhr = new XMLHttpRequest();
      const formData = new FormData();
      formData.append('file', file);

      xhr.open('POST', `${getApiBaseUrl()}/listings/${listingId}/images`);
      xhr.withCredentials = true;

      const token = getAccessToken();
      if (token) {
        xhr.setRequestHeader('Authorization', `Bearer ${token}`);
      }

      xhr.upload.onprogress = (event) => {
        if (event.lengthComputable && typeof onProgress === 'function') {
          onProgress(Math.round((event.loaded / event.total) * 100));
        }
      };

      xhr.onload = () => {
        let parsed = null;
        try {
          parsed = JSON.parse(xhr.responseText);
        } catch {
          parsed = null;
        }
        if (xhr.status >= 200 && xhr.status < 300) {
          resolve(parsed?.data);
        } else {
          const err = new Error(parsed?.message || 'Could not upload photograph.');
          err.status = xhr.status;
          err.code = parsed?.code || 'UPLOAD_ERROR';
          reject(err);
        }
      };

      xhr.onerror = () => reject(new Error('Network error while uploading image.'));
      xhr.send(formData);
    });
  },

  async setCover(listingId, imageId) {
    const res = await apiRequest(`/listings/${listingId}/images/${imageId}/cover`, {
      method: 'PUT',
      auth: true,
    });
    return res.data;
  },

  async reorder(listingId, orderedImageIds) {
    const res = await apiRequest(`/listings/${listingId}/images/order`, {
      method: 'PUT',
      auth: true,
      body: { orderedImageIds },
    });
    return res.data;
  },

  async remove(listingId, imageId) {
    const res = await apiRequest(`/listings/${listingId}/images/${imageId}`, {
      method: 'DELETE',
      auth: true,
    });
    return res.data;
  },

  async fetchObjectUrl(imageUrl) {
    if (!imageUrl) return null;
    const token = getAccessToken();
    const headers = token ? { Authorization: `Bearer ${token}` } : {};
    const fullUrl = imageUrl.startsWith('http')
      ? imageUrl
      : `${getApiBaseUrl().replace(/\/api\/v1$/, '')}${imageUrl}`;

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
