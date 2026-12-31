/**
 * In-memory mock authentication engine for development and preview.
 * IMPORTANT: No passwords or OTPs are ever persisted in localStorage/sessionStorage.
 * Designed to mirror the contract of the future Spring Boot + Spring Security + JWT backend.
 */
import { normalizeEmail } from '../utils/authUtils';

const OTP_TTL_MS = 5 * 60 * 1000; // 5 minutes validity
const RESEND_COOLDOWN_SECONDS = 60; // 60 seconds resend cooldown

function delay(ms = 420) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function generateOtp() {
  if (typeof crypto !== 'undefined' && crypto.getRandomValues) {
    const array = new Uint32Array(1);
    crypto.getRandomValues(array);
    return String(100000 + (array[0] % 900000));
  }
  return String(Math.floor(100000 + Math.random() * 900000));
}

function makeAuthError(code, message) {
  const error = new Error(message);
  error.code = code;
  return error;
}

// Ephemeral in-memory stores (cleared on page refresh)
const users = new Map([
  [
    'demo@flatsync.in',
    {
      id: 'usr-demo-01',
      fullName: 'Aarav Rao',
      email: 'demo@flatsync.in',
      password: 'FlatSync@2026',
      verified: true,
      createdAt: '2026-01-15T09:00:00.000Z',
    },
  ],
]);

// Keyed by `${purpose}:${email}` -> { code, expiresAt, resendAvailableAt }
const otpStore = new Map();

// Keyed by resetToken -> email
const resetTokens = new Map();

let currentSessionUser = null;

function sanitizeUser(record) {
  if (!record) return null;
  return {
    id: record.id,
    fullName: record.fullName,
    email: record.email,
    verified: record.verified,
    createdAt: record.createdAt,
  };
}

function createOtpRecord(email, purpose) {
  const key = `${purpose}:${email}`;
  const now = Date.now();
  const code = generateOtp();
  const record = {
    code,
    expiresAt: now + OTP_TTL_MS,
    resendAvailableAt: now + RESEND_COOLDOWN_SECONDS * 1000,
  };
  otpStore.set(key, record);
  return {
    code,
    expiresAt: record.expiresAt,
    resendCooldown: RESEND_COOLDOWN_SECONDS,
  };
}

export const mockAuthService = {
  OTP_TTL_MS,
  RESEND_COOLDOWN_SECONDS,

  async register({ fullName, email, password }) {
    await delay(460);
    const normalized = normalizeEmail(email);

    const existing = users.get(normalized);
    if (existing && existing.verified) {
      throw makeAuthError(
        'EMAIL_EXISTS',
        'An account with this email already exists. Try signing in instead.'
      );
    }

    users.set(normalized, {
      id: existing?.id || `usr-${Date.now()}`,
      fullName: fullName.trim(),
      email: normalized,
      password,
      verified: false,
      createdAt: existing?.createdAt || new Date().toISOString(),
    });

    const otpInfo = createOtpRecord(normalized, 'signup');
    return {
      email: normalized,
      expiresAt: otpInfo.expiresAt,
      resendCooldown: otpInfo.resendCooldown,
      demoOtp: otpInfo.code,
    };
  },

  async verifyOtp({ email, otp, purpose }) {
    await delay(380);
    const normalized = normalizeEmail(email);
    const key = `${purpose}:${normalized}`;
    const record = otpStore.get(key);

    if (!record) {
      throw makeAuthError(
        'OTP_NOT_FOUND',
        'No active verification code found. Please request a new code.'
      );
    }

    if (Date.now() > record.expiresAt) {
      otpStore.delete(key);
      throw makeAuthError(
        'OTP_EXPIRED',
        'This verification code has expired. Please request a new one.'
      );
    }

    if (record.code !== otp) {
      throw makeAuthError(
        'OTP_INVALID',
        'That code does not match. Please double-check and try again.'
      );
    }

    otpStore.delete(key);

    if (purpose === 'signup') {
      const user = users.get(normalized);
      if (user) {
        user.verified = true;
      }
      return { verified: true, email: normalized };
    }

    // purpose === 'reset'
    const resetToken = `rst-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
    resetTokens.set(resetToken, {
      email: normalized,
      expiresAt: Date.now() + 10 * 60 * 1000,
    });
    return { verified: true, email: normalized, resetToken };
  },

  async resendOtp({ email, purpose }) {
    await delay(320);
    const normalized = normalizeEmail(email);
    const key = `${purpose}:${normalized}`;
    const existing = otpStore.get(key);

    if (existing && Date.now() < existing.resendAvailableAt) {
      const remaining = Math.ceil((existing.resendAvailableAt - Date.now()) / 1000);
      throw makeAuthError(
        'OTP_COOLDOWN',
        `Please wait ${remaining}s before requesting a new code.`
      );
    }

    // For reset on unregistered email, avoid leaking account existence
    if (purpose === 'reset' && !users.has(normalized)) {
      return {
        email: normalized,
        expiresAt: Date.now() + OTP_TTL_MS,
        resendCooldown: RESEND_COOLDOWN_SECONDS,
        demoOtp: null,
      };
    }

    const otpInfo = createOtpRecord(normalized, purpose);
    return {
      email: normalized,
      expiresAt: otpInfo.expiresAt,
      resendCooldown: otpInfo.resendCooldown,
      demoOtp: otpInfo.code,
    };
  },

  async login({ email, password }) {
    await delay(440);
    const normalized = normalizeEmail(email);
    const record = users.get(normalized);

    if (!record || record.password !== password) {
      throw makeAuthError(
        'INVALID_CREDENTIALS',
        'Incorrect email address or password. Please try again.'
      );
    }

    if (!record.verified) {
      const otpInfo = createOtpRecord(normalized, 'signup');
      const err = makeAuthError(
        'EMAIL_NOT_VERIFIED',
        'Please verify your email address before signing in.'
      );
      err.otpMeta = {
        email: normalized,
        expiresAt: otpInfo.expiresAt,
        resendCooldown: otpInfo.resendCooldown,
        demoOtp: otpInfo.code,
      };
      throw err;
    }

    currentSessionUser = sanitizeUser(record);
    return {
      user: currentSessionUser,
      accessToken: `mock-jwt-${Date.now()}`,
    };
  },

  async forgotPassword({ email }) {
    await delay(420);
    const normalized = normalizeEmail(email);
    const genericMessage =
      'If an account exists for that email, we have sent a 6-digit reset code.';

    if (!users.has(normalized)) {
      return {
        message: genericMessage,
        email: normalized,
        expiresAt: Date.now() + OTP_TTL_MS,
        resendCooldown: RESEND_COOLDOWN_SECONDS,
        demoOtp: null,
      };
    }

    const otpInfo = createOtpRecord(normalized, 'reset');
    return {
      message: genericMessage,
      email: normalized,
      expiresAt: otpInfo.expiresAt,
      resendCooldown: otpInfo.resendCooldown,
      demoOtp: otpInfo.code,
    };
  },

  async resetPassword({ resetToken, newPassword }) {
    await delay(420);
    const tokenEntry = resetTokens.get(resetToken);

    if (!tokenEntry || Date.now() > tokenEntry.expiresAt) {
      resetTokens.delete(resetToken);
      throw makeAuthError(
        'RESET_TOKEN_INVALID',
        'Your reset session has expired. Please request a new code.'
      );
    }

    const user = users.get(tokenEntry.email);
    if (!user) {
      throw makeAuthError('USER_NOT_FOUND', 'Unable to locate this account.');
    }

    user.password = newPassword;
    resetTokens.delete(resetToken);

    return {
      success: true,
      email: tokenEntry.email,
    };
  },

  async logout() {
    await delay(180);
    currentSessionUser = null;
    return { success: true };
  },

  getCurrentUser() {
    return currentSessionUser;
  },
};
