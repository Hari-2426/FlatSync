/**
 * FlatSync API service layer.
 * Ready for future integration with a Java Spring Boot REST API backend.
 * Configure VITE_API_BASE_URL in .env when connecting a live backend.
 */
import { sampleFlats, sampleFlatmates } from '../data/sampleData';

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

async function request(endpoint, options = {}) {
  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    headers: {
      'Content-Type': 'application/json',
      ...options.headers,
    },
    ...options,
  });

  if (!response.ok) {
    throw new Error(`FlatSync API error: ${response.status} ${response.statusText}`);
  }

  return response.json();
}

export const flatSyncApi = {
  baseUrl: API_BASE_URL,

  async getFlats(query = '') {
    // Future endpoint: GET /api/v1/flats?q=...
    if (import.meta.env.VITE_USE_LIVE_API === 'true') {
      return request(`/flats?q=${encodeURIComponent(query)}`);
    }
    const q = query.trim().toLowerCase();
    if (!q) return sampleFlats;
    return sampleFlats.filter((flat) =>
      `${flat.locality} ${flat.configuration} ${flat.furnishing} ${flat.amenities}`
        .toLowerCase()
        .includes(q)
    );
  },

  async getFlatmates(query = '') {
    // Future endpoint: GET /api/v1/flatmates?q=...
    if (import.meta.env.VITE_USE_LIVE_API === 'true') {
      return request(`/flatmates?q=${encodeURIComponent(query)}`);
    }
    const q = query.trim().toLowerCase();
    if (!q) return sampleFlatmates;
    return sampleFlatmates.filter((mate) =>
      `${mate.name} ${mate.locality} ${mate.bio}`.toLowerCase().includes(q)
    );
  },

  async saveListingDraft(draft) {
    // Future endpoint: POST /api/v1/listings/drafts
    if (import.meta.env.VITE_USE_LIVE_API === 'true') {
      return request('/listings/drafts', {
        method: 'POST',
        body: JSON.stringify(draft),
      });
    }
    return {
      ...draft,
      id: `draft-${Date.now()}`,
      status: 'LOCAL_DRAFT',
      savedAt: new Date().toISOString(),
    };
  },
};
