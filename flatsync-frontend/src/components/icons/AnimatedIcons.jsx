import { motion } from 'framer-motion';
import { MOTION_EASE, MOTION_SPRING_SNAPPY } from '../../animations/motionConfig';

const BASE_PROPS = {
  fill: 'none',
  stroke: 'currentColor',
  strokeWidth: 1.7,
  strokeLinecap: 'round',
  strokeLinejoin: 'round',
};

/** Home / Dashboard icon — subtle doorway lift on hover/active */
export function AnimatedHomeIcon({ size = 20, active = false, hovered = false, className = '' }) {
  const isAnimated = active || hovered;
  return (
    <motion.svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      className={className}
      aria-hidden="true"
    >
      <motion.path
        d="M3.5 10.5L12 3.5L20.5 10.5"
        {...BASE_PROPS}
        animate={{ y: isAnimated ? -1 : 0 }}
        transition={{ duration: 0.22, ease: MOTION_EASE }}
      />
      <path d="M5.5 9.8V19.5A1.5 1.5 0 0 0 7 21H17A1.5 1.5 0 0 0 18.5 19.5V9.8" {...BASE_PROPS} />
      <motion.path
        d="M9.5 21V14.5H14.5V21"
        {...BASE_PROPS}
        animate={{ scaleY: isAnimated ? 1.08 : 1 }}
        style={{ transformOrigin: '12px 21px' }}
        transition={{ duration: 0.22, ease: MOTION_EASE }}
      />
    </motion.svg>
  );
}

/** Find a Flat — magnifying glass glides across building outline */
export function AnimatedSearchIcon({ size = 20, hovered = false, className = '' }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true">
      <path d="M3.5 20V8.5L10 4L16.5 8.5V11" {...BASE_PROPS} />
      <path d="M3.5 20H12" {...BASE_PROPS} />
      <path d="M7.5 11.5H9.5M7.5 15H9.5" {...BASE_PROPS} strokeWidth="1.6" />
      <motion.g
        animate={hovered ? { x: 1.5, y: -1.5 } : { x: 0, y: 0 }}
        transition={{ duration: 0.26, ease: MOTION_EASE }}
      >
        <circle cx="15.5" cy="15.5" r="3.4" {...BASE_PROPS} stroke={hovered ? '#FF6855' : 'currentColor'} />
        <line x1="18.1" y1="18.1" x2="20.6" y2="20.6" {...BASE_PROPS} stroke={hovered ? '#FF6855' : 'currentColor'} />
      </motion.g>
    </svg>
  );
}

/** Find a Flatmate — two user silhouettes gently nudge closer together */
export function AnimatedFlatmatesIcon({ size = 20, hovered = false, className = '' }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true">
      <motion.g
        animate={{ x: hovered ? 1.1 : 0 }}
        transition={{ duration: 0.25, ease: MOTION_EASE }}
      >
        <circle cx="8.5" cy="8.5" r="2.8" {...BASE_PROPS} />
        <path d="M3.5 19C3.5 15.8 5.7 13.8 8.5 13.8C10.1 13.8 11.4 14.3 12.2 15.2" {...BASE_PROPS} />
      </motion.g>
      <motion.g
        animate={{ x: hovered ? -1.1 : 0 }}
        transition={{ duration: 0.25, ease: MOTION_EASE }}
      >
        <circle cx="16" cy="9.2" r="2.3" {...BASE_PROPS} stroke={hovered ? '#FF6855' : 'currentColor'} />
        <path d="M13 19C13 16.5 14.4 14.8 16.6 14.8C18.6 14.8 20.5 16.3 20.5 19" {...BASE_PROPS} />
      </motion.g>
    </svg>
  );
}

/** List a Flat — plus sign draws cleanly into place */
export function AnimatedListPlusIcon({ size = 20, hovered = false, className = '' }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true">
      <rect x="4" y="4" width="16" height="16" rx="4" {...BASE_PROPS} />
      <motion.path
        d="M12 8.2V15.8"
        {...BASE_PROPS}
        stroke={hovered ? '#FF6855' : 'currentColor'}
        animate={{ pathLength: hovered ? [0.2, 1] : 1, rotate: hovered ? 90 : 0 }}
        style={{ transformOrigin: '12px 12px' }}
        transition={{ duration: 0.28, ease: MOTION_EASE }}
      />
      <motion.path
        d="M8.2 12H15.8"
        {...BASE_PROPS}
        stroke={hovered ? '#FF6855' : 'currentColor'}
        animate={{ scaleX: hovered ? 1.08 : 1 }}
        style={{ transformOrigin: '12px 12px' }}
        transition={{ duration: 0.25, ease: MOTION_EASE }}
      />
    </svg>
  );
}

/** My Listings — layered architectural building card slides gently */
export function AnimatedListingsIcon({ size = 20, hovered = false, className = '' }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true">
      <motion.path
        d="M8 5.5H18.5A1.5 1.5 0 0 1 20 7V15.5"
        {...BASE_PROPS}
        animate={{ x: hovered ? 1 : 0, y: hovered ? -1 : 0 }}
        transition={{ duration: 0.24, ease: MOTION_EASE }}
      />
      <rect x="4" y="8" width="13" height="12" rx="2" {...BASE_PROPS} />
      <path d="M8 12H13M8 15.5H11" {...BASE_PROPS} stroke={hovered ? '#FF6855' : 'currentColor'} />
    </svg>
  );
}

/** My Flat — key / doorway accent */
export function AnimatedMyFlatIcon({ size = 20, hovered = false, className = '' }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true">
      <path d="M4.5 10.5L12 4L19.5 10.5V19.5A1 1 0 0 1 18.5 20.5H5.5A1 1 0 0 1 4.5 19.5V10.5Z" {...BASE_PROPS} />
      <motion.path
        d="M9.5 20.5V14.5H14.5V20.5"
        {...BASE_PROPS}
        stroke={hovered ? '#FF6855' : 'currentColor'}
        animate={{ y: hovered ? -0.8 : 0 }}
        transition={{ duration: 0.22, ease: MOTION_EASE }}
      />
      <motion.circle
        cx="12"
        cy="10"
        r="1.1"
        fill={hovered ? '#FF6855' : 'currentColor'}
        animate={{ scale: hovered ? 1.25 : 1 }}
        style={{ transformOrigin: '12px 10px' }}
        transition={{ duration: 0.22, ease: MOTION_EASE }}
      />
    </svg>
  );
}

/** Expenses — wallet flap subtly tilts open */
export function AnimatedWalletIcon({ size = 20, hovered = false, className = '' }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true">
      <motion.path
        d="M5 7.5L16.2 4.5A1.3 1.3 0 0 1 17.8 5.8V7.5"
        {...BASE_PROPS}
        animate={{ rotate: hovered ? -7 : 0 }}
        style={{ transformOrigin: '5px 7.5px' }}
        transition={{ duration: 0.26, ease: MOTION_EASE }}
      />
      <rect x="3.5" y="7.5" width="17" height="12" rx="2.2" {...BASE_PROPS} />
      <path d="M16 12H20.5V15H16A1.5 1.5 0 0 1 16 12Z" {...BASE_PROPS} stroke={hovered ? '#FF6855' : 'currentColor'} />
    </svg>
  );
}

/** Tasks — checkmark draws using SVG pathLength */
export function AnimatedTasksIcon({ size = 20, hovered = false, className = '' }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" className={className} aria-hidden="true">
      <rect x="4" y="4" width="16" height="16" rx="3.5" {...BASE_PROPS} />
      <motion.path
        d="M8.5 12.2L11 14.8L15.8 9.6"
        {...BASE_PROPS}
        strokeWidth="2"
        stroke={hovered ? '#FF6855' : 'currentColor'}
        initial={false}
        animate={{ pathLength: hovered ? [0, 1] : 1 }}
        transition={{ duration: 0.34, ease: MOTION_EASE }}
      />
    </svg>
  );
}

/** Saved — heart smoothly fills with poppy spring */
export function AnimatedHeartIcon({ size = 20, active = false, hovered = false, className = '' }) {
  const filled = active;
  return (
    <motion.svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      className={className}
      aria-hidden="true"
      animate={{ scale: hovered ? 1.12 : filled ? [1, 1.18, 1] : 1 }}
      transition={MOTION_SPRING_SNAPPY}
    >
      <motion.path
        d="M12 20.2C12 20.2 4.2 15.2 4.2 9.4C4.2 6.8 6.2 4.8 8.7 4.8C10.2 4.8 11.4 5.5 12 6.7C12.6 5.5 13.8 4.8 15.3 4.8C17.8 4.8 19.8 6.8 19.8 9.4C19.8 15.2 12 20.2 12 20.2Z"
        strokeWidth="1.7"
        strokeLinecap="round"
        strokeLinejoin="round"
        animate={{
          fill: filled ? '#FF6855' : hovered ? 'rgba(255, 104, 85, 0.14)' : 'rgba(255, 104, 85, 0)',
          stroke: filled || hovered ? '#FF6855' : 'currentColor',
        }}
        transition={{ duration: 0.22, ease: MOTION_EASE }}
      />
    </motion.svg>
  );
}

/** Messages — chat bubble gently lifts */
export function AnimatedMessagesIcon({ size = 20, active = false, hovered = false, className = '' }) {
  const isAnimated = active || hovered;
  return (
    <motion.svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      className={className}
      aria-hidden="true"
      animate={{ y: isAnimated ? -1.4 : 0 }}
      transition={{ duration: 0.22, ease: MOTION_EASE }}
    >
      <path
        d="M4.5 6.5A2.5 2.5 0 0 1 7 4H17A2.5 2.5 0 0 1 19.5 6.5V14A2.5 2.5 0 0 1 17 16.5H9.5L5.2 20V16.5H7A2.5 2.5 0 0 1 4.5 14V6.5Z"
        {...BASE_PROPS}
      />
      <motion.circle cx="9.2" cy="10.2" r="0.9" fill={isAnimated ? '#FF6855' : 'currentColor'} />
      <motion.circle cx="12" cy="10.2" r="0.9" fill={isAnimated ? '#FF6855' : 'currentColor'} />
      <motion.circle cx="14.8" cy="10.2" r="0.9" fill={isAnimated ? '#FF6855' : 'currentColor'} />
    </motion.svg>
  );
}

/** Notifications — controlled bell swing on hover */
export function AnimatedNotificationIcon({ size = 20, hovered = false, hasUnread = false, className = '' }) {
  return (
    <motion.svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      className={className}
      aria-hidden="true"
      animate={hovered ? { rotate: [0, -12, 10, -5, 0] } : { rotate: 0 }}
      style={{ transformOrigin: '12px 4px' }}
      transition={{ duration: 0.5, ease: MOTION_EASE }}
    >
      <path d="M18 9A6 6 0 1 0 6 9C6 15.2 3.8 17 3.8 17H20.2C20.2 17 18 15.2 18 9Z" {...BASE_PROPS} />
      <path d="M10 19.5A2.2 2.2 0 0 0 14 19.5" {...BASE_PROPS} />
      {hasUnread && <circle cx="17.5" cy="5.5" r="2.8" fill="#FF6855" stroke="#FFFFFF" strokeWidth="1.2" />}
    </motion.svg>
  );
}

/** Settings — small controlled rotation */
export function AnimatedSettingsIcon({ size = 20, hovered = false, className = '' }) {
  return (
    <motion.svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      className={className}
      aria-hidden="true"
      animate={{ rotate: hovered ? 42 : 0 }}
      transition={{ duration: 0.36, ease: MOTION_EASE }}
    >
      <circle cx="12" cy="12" r="3" {...BASE_PROPS} />
      <path
        d="M19.4 15A1.65 1.65 0 0 0 19.73 16.82L19.79 16.88A2 2 0 1 1 16.96 19.71L16.9 19.65A1.65 1.65 0 0 0 15.08 19.32A1.65 1.65 0 0 0 14.08 20.83V21A2 2 0 1 1 10.08 21V20.91A1.65 1.65 0 0 0 9 19.4A1.65 1.65 0 0 0 7.18 19.73L7.12 19.79A2 2 0 1 1 4.29 16.96L4.35 16.9A1.65 1.65 0 0 0 4.68 15.08A1.65 1.65 0 0 0 3.17 14.08H3A2 2 0 1 1 3 10.08H3.09A1.65 1.65 0 0 0 4.6 9A1.65 1.65 0 0 0 4.27 7.18L4.21 7.12A2 2 0 1 1 7.04 4.29L7.1 4.35A1.65 1.65 0 0 0 8.92 4.68H9A1.65 1.65 0 0 0 10 3.17V3A2 2 0 1 1 14 3V3.09A1.65 1.65 0 0 0 15 4.6A1.65 1.65 0 0 0 16.82 4.27L16.88 4.21A2 2 0 1 1 19.71 7.04L19.65 7.1A1.65 1.65 0 0 0 19.32 8.92V9A1.65 1.65 0 0 0 20.83 10H21A2 2 0 1 1 21 14H20.91A1.65 1.65 0 0 0 19.4 15Z"
        {...BASE_PROPS}
      />
    </motion.svg>
  );
}
