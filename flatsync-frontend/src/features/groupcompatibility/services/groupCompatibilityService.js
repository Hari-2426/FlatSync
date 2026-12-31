import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const groupCompatibilityService = {
  async getForListing(listingId, { signal } = {}) {
    return unwrap(await apiRequest(`/group-compatibility/listings/${listingId}`, { signal }));
  },
  async getForFlatmate(profileId, { signal } = {}) {
    return unwrap(await apiRequest(`/group-compatibility/flatmates/${profileId}`, { signal }));
  },
};
