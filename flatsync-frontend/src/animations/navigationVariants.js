import { MOTION_DURATION, MOTION_EASE } from './motionConfig';

export const navbarEntranceVariants = {
  hidden: { opacity: 0, y: -12 },
  visible: {
    opacity: 1,
    y: 0,
    transition: {
      duration: MOTION_DURATION.entrance,
      ease: MOTION_EASE,
    },
  },
};

export const megaMenuVariants = {
  hidden: {
    opacity: 0,
    y: -12,
    scale: 0.985,
  },
  visible: {
    opacity: 1,
    y: 0,
    scale: 1,
    transition: {
      duration: MOTION_DURATION.megaMenu,
      ease: MOTION_EASE,
      when: 'beforeChildren',
      staggerChildren: 0.045,
    },
  },
  exit: {
    opacity: 0,
    y: -8,
    scale: 0.99,
    transition: {
      duration: MOTION_DURATION.fast,
      ease: MOTION_EASE,
    },
  },
};

export const megaMenuColumnVariants = {
  hidden: { opacity: 0, y: -6 },
  visible: {
    opacity: 1,
    y: 0,
    transition: {
      duration: MOTION_DURATION.standard,
      ease: MOTION_EASE,
      staggerChildren: 0.035,
    },
  },
};

export const megaMenuItemVariants = {
  hidden: { opacity: 0, y: 4 },
  visible: {
    opacity: 1,
    y: 0,
    transition: {
      duration: MOTION_DURATION.standard,
      ease: MOTION_EASE,
    },
  },
};

export const dropdownVariants = {
  hidden: {
    opacity: 0,
    y: -6,
    scale: 0.975,
  },
  visible: {
    opacity: 1,
    y: 0,
    scale: 1,
    transition: {
      duration: MOTION_DURATION.dropdown,
      ease: MOTION_EASE,
      staggerChildren: 0.03,
    },
  },
  exit: {
    opacity: 0,
    y: -4,
    scale: 0.985,
    transition: {
      duration: MOTION_DURATION.fast,
      ease: MOTION_EASE,
    },
  },
};

export const dropdownItemVariants = {
  hidden: { opacity: 0, y: 3 },
  visible: {
    opacity: 1,
    y: 0,
    transition: {
      duration: 0.18,
      ease: MOTION_EASE,
    },
  },
};

export const mobileSheetBackdropVariants = {
  hidden: { opacity: 0 },
  visible: {
    opacity: 1,
    transition: { duration: MOTION_DURATION.standard, ease: MOTION_EASE },
  },
  exit: {
    opacity: 0,
    transition: { duration: MOTION_DURATION.fast, ease: MOTION_EASE },
  },
};

export const mobileSheetVariants = {
  hidden: { y: '100%' },
  visible: {
    y: 0,
    transition: { duration: 0.34, ease: MOTION_EASE },
  },
  exit: {
    y: '100%',
    transition: { duration: 0.24, ease: MOTION_EASE },
  },
};
