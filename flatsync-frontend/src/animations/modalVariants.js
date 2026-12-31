import { MOTION_EASE } from './motionConfig';

export const modalBackdropVariants = {
  hidden: { opacity: 0 },
  visible: {
    opacity: 1,
    transition: { duration: 0.2, ease: MOTION_EASE },
  },
  exit: {
    opacity: 0,
    transition: { duration: 0.16, ease: MOTION_EASE },
  },
};

export const modalDialogVariants = {
  hidden: {
    opacity: 0,
    scale: 0.95,
    y: 8,
  },
  visible: {
    opacity: 1,
    scale: 1,
    y: 0,
    transition: {
      duration: 0.24,
      ease: MOTION_EASE,
    },
  },
  exit: {
    opacity: 0,
    scale: 0.96,
    y: 5,
    transition: {
      duration: 0.18,
      ease: MOTION_EASE,
    },
  },
};

export const modalIconVariants = {
  hidden: { scale: 0.85, opacity: 0, x: -3 },
  visible: {
    scale: 1,
    opacity: 1,
    x: 0,
    transition: { duration: 0.28, delay: 0.06, ease: MOTION_EASE },
  },
};
