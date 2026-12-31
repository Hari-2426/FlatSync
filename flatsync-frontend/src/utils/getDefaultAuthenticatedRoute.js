import { FEATURE_FLAGS } from '../config/featureFlags';

const LAST_ROUTE_KEY = 'flatsync_last_accessible_route';

const ACCESSIBLE_PREFIXES = [
  '/find-flat',
  '/find-flatmate',
  '/messages',
  '/notifications',
  '/my-flat',
  '/listings',
  '/saved',
  '/profile',
  '/settings',
];

export function isAccessibleAuthenticatedPath(path) {
  if (!path || typeof path !== 'string') return false;
  const clean = path.split('?')[0].split('#')[0];
  if (clean === '/dashboard') {
    return FEATURE_FLAGS.DASHBOARD_ENABLED;
  }
  return ACCESSIBLE_PREFIXES.some(
    (prefix) => clean === prefix || clean.startsWith(`${prefix}/`)
  );
}

export function saveLastVisitedRoute(pathname) {
  if (!pathname || !isAccessibleAuthenticatedPath(pathname)) return;
  try {
    sessionStorage.setItem(LAST_ROUTE_KEY, pathname);
  } catch {
    // Ignore storage quota / privacy mode errors
  }
}

export function getLastVisitedRoute() {
  try {
    const val = sessionStorage.getItem(LAST_ROUTE_KEY);
    return isAccessibleAuthenticatedPath(val) ? val : null;
  } catch {
    return null;
  }
}

/**
 * Centralized default authenticated destination helper.
 *
 * Rules:
 * - Incomplete onboarding -> /onboarding
 * - DASHBOARD_ENABLED = true -> /dashboard
 * - DASHBOARD_ENABLED = false:
 *     - Single purpose:
 *         FIND_FLAT     -> /find-flat
 *         LIST_FLAT     -> /listings
 *         FIND_FLATMATE -> /find-flatmate
 *         MANAGE_FLAT   -> /find-flat (until implemented)
 *     - Multiple purposes: last valid visited accessible feature if available,
 *       otherwise first implemented feature matching their purposes.
 *     - Default fallback -> /find-flat
 */
export function getDefaultAuthenticatedRoute({
  onboardingCompleted = true,
  purposes = [],
  lastVisitedPath = null,
} = {}) {
  if (onboardingCompleted === false) {
    return '/onboarding';
  }

  if (FEATURE_FLAGS.DASHBOARD_ENABLED) {
    return '/dashboard';
  }

  const list = Array.isArray(purposes) ? purposes.filter(Boolean) : [];
  const hasFindFlat = list.includes('FIND_FLAT');
  const hasFindFlatmate = list.includes('FIND_FLATMATE');
  const hasListFlat = list.includes('LIST_FLAT');

  if (list.length > 1) {
    const candidate = lastVisitedPath || getLastVisitedRoute();
    if (candidate && isAccessibleAuthenticatedPath(candidate)) {
      return candidate;
    }
    if (hasFindFlat) return '/find-flat';
    if (hasFindFlatmate) return '/find-flatmate';
    if (hasListFlat) return '/listings';
    return '/find-flat';
  }

  if (list.length === 1) {
    if (list[0] === 'LIST_FLAT') return '/listings';
    if (list[0] === 'FIND_FLATMATE') return '/find-flatmate';
    return '/find-flat';
  }

  return '/find-flat';
}

export function getDefaultAuthenticatedLabel(purposes = []) {
  if (FEATURE_FLAGS.DASHBOARD_ENABLED) {
    return 'Dashboard';
  }
  const route = getDefaultAuthenticatedRoute({ onboardingCompleted: true, purposes });
  if (route === '/listings') return 'My Listings';
  if (route === '/find-flatmate') return 'Find a Flatmate';
  return 'Explore Flats';
}
