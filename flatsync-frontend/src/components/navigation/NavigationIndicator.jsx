import { motion } from 'framer-motion';
import { MOTION_SPRING } from '../../animations/motionConfig';

/**
 * Shared layoutId poppy underline indicator that smoothly travels
 * between active navigation items.
 */
export function NavigationIndicator() {
  return (
    <motion.span
      layoutId="fs-active-nav-indicator"
      className="fs-nav__indicator"
      transition={MOTION_SPRING}
      aria-hidden="true"
    />
  );
}
