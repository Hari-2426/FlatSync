/**
 * Authentication Service — integrated with the Spring Boot + JWT backend.
 *
 * Uses the real backend API by default.
 * For UI-only development without a running backend, set VITE_USE_MOCK_AUTH=true.
 */
import {
  apiRequest,
  clearAccessToken,
  refreshAccessToken,
  restoreServerSession,
  setAccessToken,
} from '../../../services/apiClient';
import { mockAuthService } from './mockAuthService';

export const IS_MOCK_AUTH = import.meta.env.VITE_USE_MOCK_AUTH === 'true';

// Deduplicates startup session restoration across React 18 StrictMode double-mounts
// so a single page load sends at most one POST /api/v1/auth/refresh request.
let inFlightStartupRestore = null;

export const authService = {
  isMockMode: IS_MOCK_AUTH,

  async register({ fullName, email, password }) {
    if (IS_MOCK_AUTH) {
      return mockAuthService.register({ fullName, email, password });
    }
    const res = await apiRequest('/auth/signup', {
      method: 'POST',
      auth: false,
      body: { fullName, email, password },
    });
    return {
      email: res.data.email,
      expiresAt: new Date(res.data.expiresAt).getTime(),
      expirationMinutes: res.data.expirationMinutes,
      resendCooldown: res.data.resendCooldownSeconds,
      demoOtp: null, // Never returned by the real backend
    };
  },

  async verifyOtp({ email, otp, purpose }) {
    if (IS_MOCK_AUTH) {
      return mockAuthService.verifyOtp({ email, otp, purpose });
    }
    if (purpose === 'PASSWORD_RESET' || purpose === 'reset') {
      const res = await apiRequest('/auth/verify-reset-otp', {
        method: 'POST',
        auth: false,
        body: { email, otp },
      });
      return {
        verified: res.data.verified,
        email: res.data.email,
        resetToken: res.data.resetToken,
        expiresAt: new Date(res.data.expiresAt).getTime(),
      };
    }

    const res = await apiRequest('/auth/verify-otp', {
      method: 'POST',
      auth: false,
      body: { email, otp },
    });
    return {
      verified: res.data.verified,
      email: res.data.email,
    };
  },

  async resendOtp({ email, purpose }) {
    if (IS_MOCK_AUTH) {
      return mockAuthService.resendOtp({ email, purpose });
    }
    const apiPurpose =
      purpose === 'reset' || purpose === 'PASSWORD_RESET'
        ? 'PASSWORD_RESET'
        : 'EMAIL_VERIFICATION';

    const res = await apiRequest('/auth/resend-otp', {
      method: 'POST',
      auth: false,
      body: { email, purpose: apiPurpose },
    });
    return {
      email: res.data.email,
      expiresAt: new Date(res.data.expiresAt).getTime(),
      resendCooldown: res.data.resendCooldownSeconds,
      demoOtp: null,
    };
  },

  async login({ email, password }) {
    if (IS_MOCK_AUTH) {
      return mockAuthService.login({ email, password });
    }
    const res = await apiRequest('/auth/login', {
      method: 'POST',
      auth: false,
      body: { email, password },
    });
    setAccessToken(res.data.accessToken);
    return {
      user: res.data.user,
      expiresIn: res.data.expiresIn,
    };
  },

  async forgotPassword({ email }) {
    if (IS_MOCK_AUTH) {
      return mockAuthService.forgotPassword({ email });
    }
    const res = await apiRequest('/auth/forgot-password', {
      method: 'POST',
      auth: false,
      body: { email },
    });
    return {
      message: res.message,
      email: res.data.email,
      expiresAt: new Date(res.data.expiresAt).getTime(),
      resendCooldown: res.data.resendCooldownSeconds,
      demoOtp: null,
    };
  },

  async resetPassword({ resetToken, newPassword }) {
    if (IS_MOCK_AUTH) {
      return mockAuthService.resetPassword({ resetToken, newPassword });
    }
    const res = await apiRequest('/auth/reset-password', {
      method: 'POST',
      auth: false,
      body: { resetToken, newPassword },
    });
    return {
      success: res.data.reset,
      email: res.data.email,
    };
  },

  async changePassword({ currentPassword, newPassword }) {
    if (IS_MOCK_AUTH) {
      throw new Error('Password change requires the backend API.');
    }
    const res = await apiRequest('/auth/change-password', {
      method: 'POST',
      auth: true,
      body: { currentPassword, newPassword },
    });
    clearAccessToken();
    return {
      changed: res.data.changed,
      email: res.data.email,
      message: res.message,
    };
  },

  async logout() {
    if (IS_MOCK_AUTH) {
      return mockAuthService.logout();
    }
    try {
      await apiRequest('/auth/logout', { method: 'POST', auth: false });
    } finally {
      clearAccessToken();
    }
    return { success: true };
  },

  async restoreSession() {
    if (IS_MOCK_AUTH) {
      return mockAuthService.getCurrentUser();
    }
    if (inFlightStartupRestore) {
      return inFlightStartupRestore;
    }

    inFlightStartupRestore = (async () => {
      // Idempotent server-managed session check (never rotates refresh token on reload)
      const sessionResult = await restoreServerSession();
      if (sessionResult.status === 'authenticated' && sessionResult.data?.accessToken) {
        try {
          const me = await apiRequest('/users/me', {
            method: 'GET',
            auth: true,
            _retried: true,
          });
          return me.data || sessionResult.data.user || null;
        } catch {
          return sessionResult.data.user || null;
        }
      }

      // Definitive 401/403 from /auth/session means no active server session
      if (sessionResult.status === 'unauthenticated') {
        return null;
      }

      // Transient network error on startup: do not trigger destructive refresh rotation
      return null;
    })();

    return inFlightStartupRestore;
  },

  async getCurrentUserProfile() {
    if (IS_MOCK_AUTH) {
      return mockAuthService.getCurrentUser();
    }
    const res = await apiRequest('/users/me', { method: 'GET', auth: true });
    return res.data;
  },
};
