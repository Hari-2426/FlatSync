/**
 * FlatSync Centralized Motion Configuration
 * Consistent durations, easing curves, and physics springs for the authenticated app.
 */

export const MOTION_DURATION = {
  fast: 0.15,
  standard: 0.22,
  dropdown: 0.26,
  megaMenu: 0.30,
  page: 0.32,
  entrance: 0.42,
  stagger: 0.045,
};

export const MOTION_EASE = [0.22, 1, 0.36, 1];

export const MOTION_SPRING = {
  type: 'spring',
  stiffness: 320,
  damping: 28,
  mass: 0.8,
};

export const MOTION_SPRING_SOFT = {
  type: 'spring',
  stiffness: 260,
  damping: 26,
  mass: 0.9,
};

export const MOTION_SPRING_SNAPPY = {
  type: 'spring',
  stiffness: 420,
  damping: 30,
  mass: 0.7,
};
