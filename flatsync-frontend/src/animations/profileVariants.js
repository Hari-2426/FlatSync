import { MOTION_EASE } from './motionConfig';

export const profileTabContentVariants = {
  initial: { opacity: 0, y: 8 },
  animate: {
    opacity: 1,
    y: 0,
    transition: { duration: 0.26, ease: MOTION_EASE },
  },
  exit: {
    opacity: 0,
    y: -5,
    transition: { duration: 0.15, ease: MOTION_EASE },
  },
};

export const profileModeSwapVariants = {
  initial: { opacity: 0, y: 4 },
  animate: {
    opacity: 1,
    y: 0,
    transition: { duration: 0.22, ease: MOTION_EASE },
  },
  exit: {
    opacity: 0,
    y: -3,
    transition: { duration: 0.12, ease: MOTION_EASE },
  },
};
