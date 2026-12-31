import { apiRequest } from '../../../services/apiClient';

function buildFilterParams(filters = {}) {
  const params = new URLSearchParams();

  if (filters.search) params.set('search', filters.search);
  if (filters.city) params.set('city', filters.city);
  if (Array.isArray(filters.localities) && filters.localities.length > 0) {
    filters.localities.forEach((loc) => params.append('localities', loc));
  }
  if (filters.minimumRent !== '' && filters.minimumRent !== null && filters.minimumRent !== undefined) {
    params.set('minimumRent', String(filters.minimumRent));
  }
  if (filters.maximumRent !== '' && filters.maximumRent !== null && filters.maximumRent !== undefined) {
    params.set('maximumRent', String(filters.maximumRent));
  }
  if (filters.maximumDeposit !== '' && filters.maximumDeposit !== null && filters.maximumDeposit !== undefined) {
    params.set('maximumDeposit', String(filters.maximumDeposit));
  }
  if (filters.listingType) params.set('listingType', filters.listingType);
  if (Array.isArray(filters.propertyTypes) && filters.propertyTypes.length > 0) {
    filters.propertyTypes.forEach((t) => params.append('propertyTypes', t));
  }
  if (Array.isArray(filters.configurations) && filters.configurations.length > 0) {
    filters.configurations.forEach((c) => params.append('configurations', c));
  }
  if (Array.isArray(filters.furnishingTypes) && filters.furnishingTypes.length > 0) {
    filters.furnishingTypes.forEach((f) => params.append('furnishingTypes', f));
  }
  if (filters.availableNow) params.set('availableNow', 'true');
  if (filters.availableBy) params.set('availableBy', filters.availableBy);
  if (Array.isArray(filters.amenities) && filters.amenities.length > 0) {
    filters.amenities.forEach((a) => params.append('amenities', a));
  }
  for (const key of [
    'smokingPolicy',
    'drinkingPolicy',
    'foodPreference',
    'petPolicy',
    'guestPolicy',
    'cleanlinessPreference',
    'sleepSchedule',
  ]) {
    if (filters[key] && filters[key] !== 'NO_PREFERENCE') {
      params.set(key, filters[key]);
    }
  }
  if (filters.brokerageFree) params.set('brokerageFree', 'true');
  if (filters.negotiable) params.set('negotiable', 'true');
  if (filters.sort) params.set('sort', filters.sort);
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 12));

  return params;
}

export const discoveryService = {
  async searchFlats(filters = {}, { signal } = {}) {
    const params = buildFilterParams(filters);
    const res = await apiRequest(`/discovery/flats?${params.toString()}`, {
      method: 'GET',
      auth: true,
      signal,
    });
    return res.data;
  },

  async getFlatDetails(listingId) {
    const res = await apiRequest(`/discovery/flats/${listingId}`, {
      method: 'GET',
      auth: true,
    });
    return res.data;
  },

  async getSuggestions(query = '', limit = 8) {
    const params = new URLSearchParams();
    if (query.trim()) params.set('query', query.trim());
    params.set('limit', String(limit));
    const res = await apiRequest(`/discovery/suggestions?${params.toString()}`, {
      method: 'GET',
      auth: true,
    });
    return res.data || [];
  },

  async getRecommended(limit = 3) {
    const res = await apiRequest(`/discovery/recommended?limit=${limit}`, {
      method: 'GET',
      auth: true,
    });
    return res.data || [];
  },
};
