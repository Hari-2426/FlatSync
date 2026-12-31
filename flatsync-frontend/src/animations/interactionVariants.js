import { MOTION_DURATION, MOTION_EASE, MOTION_SPRING_SNAPPY } from './motionConfig';

export const buttonTapMotion = {
  whileHover: { y: -1, transition: { duration: MOTION_DURATION.fast, ease: MOTION_EASE } },
  whileTap: { scale: 0.975, y: 0, transition: { duration: 0.08, ease: MOTION_EASE } },
};

export const iconButtonTapMotion = {
  whileHover: { scale: 1.04, transition: { duration: MOTION_DURATION.fast, ease: MOTION_EASE } },
  whileTap: { scale: 0.94, transition: { duration: 0.08, ease: MOTION_EASE } },
};

export const cardHoverMotion = {
  whileHover: {
    y: -3,
    transition: { duration: MOTION_DURATION.standard, ease: MOTION_EASE },
  },
  whileTap: {
    scale: 0.992,
    transition: { duration: 0.1, ease: MOTION_EASE },
  },
};

export const heartSpringTransition = MOTION_SPRING_SNAPPY;
