/**
 * Utility helpers for the FlatSync authentication module.
 */

export function getUserInitials(fullName = '') {
  const parts = fullName
    .trim()
    .split(/\s+/)
    .filter(Boolean);
  if (parts.length === 0) return 'FS';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export function formatCountdown(totalSeconds) {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const minutes = Math.floor(safe / 60);
  const seconds = safe % 60;
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
}

export function normalizeEmail(email = '') {
  return email.trim().toLowerCase();
}

export const AUTH_VIEW_META = {
  login: {
    image: '/images/hero-apartment.webp',
    alt: 'Warm glowing modern apartment building at golden hour',
    eyebrow: 'MEMBER ACCESS',
    line1: 'Welcome home.',
    line2: 'Your space awaits.',
    caption: 'Sign in to check saved flats, flatmate matches, and shared household lists.',
  },
  signup: {
    image: '/images/apartment-interior.webp',
    alt: 'Sunlit furnished apartment living room opening to a sunset balcony',
    eyebrow: 'JOIN FLATSYNC',
    line1: 'Start fresh.',
    line2: 'Live better together.',
    caption: 'Create one account to discover flats, match routines, and split bills effortlessly.',
  },
  'verify-otp': {
    image: '/images/shared-living.webp',
    alt: 'Wooden table with apartment keys and handwritten weekly checklist',
    eyebrow: 'SECURITY CHECK',
    line1: 'Almost there.',
    line2: 'Verify your email.',
    caption: 'We sent a 6-digit verification code so we know it is really you.',
  },
  'forgot-password': {
    image: '/images/city-skyline.webp',
    alt: 'Hyderabad city skyline and apartment towers at dusk',
    eyebrow: 'ACCOUNT RECOVERY',
    line1: 'Safe & sound.',
    line2: 'Back in seconds.',
    caption: 'Enter your registered email and we will send a temporary reset code.',
  },
  'reset-password': {
    image: '/images/shared-expenses.webp',
    alt: 'Warm open kitchen and dining table in a modern shared apartment',
    eyebrow: 'NEW CREDENTIALS',
    line1: 'Fresh key.',
    line2: 'Same calm home.',
    caption: 'Choose a strong password to keep your household account secure.',
  },
};
