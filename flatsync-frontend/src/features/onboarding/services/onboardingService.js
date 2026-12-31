import { apiRequest } from '../../../services/apiClient';

export const onboardingService = {
  async getStatus() {
    const res = await apiRequest('/onboarding/status', { method: 'GET', auth: true });
    return res.data;
  },

  async skipStep(step) {
    const res = await apiRequest('/onboarding/skip', {
      method: 'POST',
      auth: true,
      body: { step },
    });
    return res.data;
  },

  async completeOnboarding() {
    const res = await apiRequest('/onboarding/complete', {
      method: 'POST',
      auth: true,
    });
    return res.data;
  },
};
