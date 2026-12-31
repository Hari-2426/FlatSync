import { apiRequest } from '../../../services/apiClient';

export const listingService = {
  async createDraft(initial = {}) {
    const res = await apiRequest('/listings/drafts', {
      method: 'POST',
      auth: true,
      body: initial,
    });
    return res.data;
  },

  async getDraft(listingId) {
    const res = await apiRequest(`/listings/${listingId}/draft`, {
      method: 'GET',
      auth: true,
    });
    return res.data;
  },

  async saveProperty(listingId, payload) {
    const res = await apiRequest(`/listings/${listingId}/property`, {
      method: 'PUT',
      auth: true,
      body: payload,
    });
    return res.data;
  },

  async saveLocation(listingId, payload) {
    const res = await apiRequest(`/listings/${listingId}/location`, {
      method: 'PUT',
      auth: true,
      body: payload,
    });
    return res.data;
  },

  async savePricing(listingId, payload) {
    const res = await apiRequest(`/listings/${listingId}/pricing`, {
      method: 'PUT',
      auth: true,
      body: payload,
    });
    return res.data;
  },

  async saveAmenities(listingId, payload) {
    const res = await apiRequest(`/listings/${listingId}/amenities`, {
      method: 'PUT',
      auth: true,
      body: payload,
    });
    return res.data;
  },

  async savePreferences(listingId, payload) {
    const res = await apiRequest(`/listings/${listingId}/preferences`, {
      method: 'PUT',
      auth: true,
      body: payload,
    });
    return res.data;
  },

  async updateProgress(listingId, lastVisitedStep, version) {
    const res = await apiRequest(`/listings/${listingId}/progress`, {
      method: 'PATCH',
      auth: true,
      body: { lastVisitedStep, version },
    });
    return res.data;
  },

  async startEditRevision(listingId) {
    const res = await apiRequest(`/listings/${listingId}/revisions`, {
      method: 'POST',
      auth: true,
    });
    return res.data;
  },

  async discardPendingDraft(listingId) {
    await apiRequest(`/listings/${listingId}/draft`, {
      method: 'DELETE',
      auth: true,
    });
  },

  async getPreview(listingId, preferDraft = true) {
    const res = await apiRequest(`/listings/${listingId}/preview?draft=${preferDraft}`, {
      method: 'GET',
      auth: true,
    });
    return res.data;
  },

  async publish(listingId, { version, termsConfirmed }) {
    const res = await apiRequest(`/listings/${listingId}/publish`, {
      method: 'POST',
      auth: true,
      body: { version, termsConfirmed },
    });
    return res.data;
  },

  async getMyListings({ status = null, search = '', sort = 'updated', page = 0, size = 12 } = {}) {
    const params = new URLSearchParams();
    if (status) params.set('status', status);
    if (search.trim()) params.set('search', search.trim());
    params.set('sort', sort);
    params.set('page', String(page));
    params.set('size', String(size));
    const res = await apiRequest(`/listings/me?${params.toString()}`, {
      method: 'GET',
      auth: true,
    });
    return res.data;
  },

  async updateStatus(listingId, status) {
    const res = await apiRequest(`/listings/${listingId}/status`, {
      method: 'PATCH',
      auth: true,
      body: { status },
    });
    return res.data;
  },

  async removeListing(listingId) {
    await apiRequest(`/listings/${listingId}`, {
      method: 'DELETE',
      auth: true,
    });
  },

  async getAmenitiesCatalog() {
    const res = await apiRequest('/listings/amenities', {
      method: 'GET',
      auth: true,
    });
    return res.data;
  },
};
