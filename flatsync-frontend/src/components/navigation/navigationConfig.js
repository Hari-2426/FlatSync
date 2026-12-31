import { FEATURE_FLAGS } from '../../config/featureFlags';

/**
 * Authenticated Navigation Configuration
 * Primary navbar items: [Dashboard when enabled], Explore (mega menu), Saved, Messages
 * Desktop Explore mega menu: 3 balanced columns (Discover, Listings, Household)
 * WITHOUT duplicating Dashboard, Saved, or Messages.
 */

export const PRIMARY_NAV_ITEMS = [
  ...(FEATURE_FLAGS.DASHBOARD_ENABLED
    ? [{ id: 'dashboard', label: 'Dashboard', to: '/dashboard', type: 'link' }]
    : []),
  { id: 'explore', label: 'Explore', type: 'megamenu' },
  { id: 'saved', label: 'Saved', to: '/saved', type: 'link' },
  { id: 'messages', label: 'Messages', to: '/messages', type: 'link' },
];

export const MEGA_MENU_COLUMNS = [
  {
    id: 'discover',
    label: 'Discover',
    items: [
      {
        id: 'find-flat',
        label: 'Find a Flat',
        description: 'Browse available homes by city, locality and budget.',
        to: '/find-flat',
        icon: 'search',
      },
      {
        id: 'find-flatmate',
        label: 'Find a Flatmate',
        description: 'Discover people with compatible lifestyles.',
        to: '/find-flatmate',
        icon: 'flatmates',
      },
    ],
  },
  {
    id: 'listings',
    label: 'Listings',
    items: [
      {
        id: 'list-flat',
        label: 'List a Flat',
        description: 'Publish your available property.',
        to: '/listings/new',
        icon: 'list-plus',
      },
      {
        id: 'my-listings',
        label: 'My Listings',
        description: 'Manage your property listings and enquiries.',
        to: '/listings',
        icon: 'listings',
      },
    ],
  },
  {
    id: 'household',
    label: 'Household',
    items: [
      {
        id: 'my-flat',
        label: 'My Flat',
        description: 'Manage your flat and flatmates.',
        to: '/my-flat',
        icon: 'my-flat',
      },
      {
        id: 'expenses',
        label: 'Expenses',
        description: 'Track and split shared expenses.',
        to: '/expenses',
        icon: 'wallet',
      },
      {
        id: 'tasks',
        label: 'Tasks',
        description: 'Organize household responsibilities.',
        to: '/tasks',
        icon: 'tasks',
      },
    ],
  },
];

export const EXPLORE_ROUTE_PREFIXES = [
  '/find-flat',
  '/find-flatmate',
  '/flats',
  '/flatmates',
  '/listings',
  '/my-flat',
  '/expenses',
  '/tasks',
];

export function isExplorePathActive(pathname) {
  return EXPLORE_ROUTE_PREFIXES.some(
    (prefix) => pathname === prefix || pathname.startsWith(`${prefix}/`)
  );
}
