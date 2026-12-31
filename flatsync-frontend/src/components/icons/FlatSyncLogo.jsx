import { motion } from 'framer-motion';
import { MOTION_EASE } from '../../animations/motionConfig';

let hasAnimatedOnce = false;

/**
 * Custom minimal SVG logo for the FlatSync authenticated workspace.
 * Two connected architectural roofs representing shared living & synchronization.
 * Primary colour: Charcoal (#262B31) with a small Poppy (#FF6855) accent detail.
 */
export function FlatSyncLogo({ size = 32, showWordmark = true, className = '' }) {
  const shouldDraw = !hasAnimatedOnce;
  if (typeof window !== 'undefined' && !hasAnimatedOnce) {
    hasAnimatedOnce = true;
  }

  return (
    <motion.span
      className={`fs-logo ${className}`.trim()}
      whileHover="hover"
      initial={shouldDraw ? 'hidden' : 'visible'}
      animate="visible"
      style={{
        display: 'inline-flex',
        alignItems: 'center',
        gap: '10px',
        color: 'var(--fs-primary)',
        userSelect: 'none',
      }}
    >
      <svg
        width={size}
        height={size}
        viewBox="0 0 36 36"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
        style={{ flexShrink: 0 }}
      >
        {/* Left architectural frame */}
        <motion.path
          d="M4.5 18.5L13.5 10L22.5 18.5V29.5H4.5V18.5Z"
          stroke="#262B31"
          strokeWidth="1.9"
          strokeLinecap="round"
          strokeLinejoin="round"
          variants={{
            hidden: { pathLength: 0, opacity: 0 },
            visible: {
              pathLength: 1,
              opacity: 1,
              transition: { duration: 0.65, ease: MOTION_EASE },
            },
            hover: {
              x: -0.6,
              transition: { duration: 0.2, ease: MOTION_EASE },
            },
          }}
        />
        {/* Connected right architectural frame */}
        <motion.path
          d="M15.5 15.5L23.5 8L31.5 15.5V29.5H22.5"
          stroke="#262B31"
          strokeWidth="1.9"
          strokeLinecap="round"
          strokeLinejoin="round"
          variants={{
            hidden: { pathLength: 0, opacity: 0 },
            visible: {
              pathLength: 1,
              opacity: 1,
              transition: { duration: 0.65, delay: 0.12, ease: MOTION_EASE },
            },
            hover: {
              x: 0.6,
              transition: { duration: 0.2, ease: MOTION_EASE },
            },
          }}
        />
        {/* Shared sync doorway */}
        <motion.path
          d="M10.5 29.5V22.5H16.5V29.5"
          stroke="#262B31"
          strokeWidth="1.75"
          strokeLinecap="round"
          strokeLinejoin="round"
          variants={{
            hidden: { pathLength: 0, opacity: 0 },
            visible: {
              pathLength: 1,
              opacity: 1,
              transition: { duration: 0.45, delay: 0.26, ease: MOTION_EASE },
            },
          }}
        />
        {/* Small poppy accent square (shared sync node) */}
        <motion.rect
          x="24.5"
          y="19"
          width="3.6"
          height="3.6"
          rx="0.9"
          fill="#FF6855"
          variants={{
            hidden: { scale: 0, opacity: 0 },
            visible: {
              scale: 1,
              opacity: 1,
              transition: { duration: 0.3, delay: 0.42, ease: MOTION_EASE },
            },
            hover: {
              scale: 1.22,
              transition: { duration: 0.2, ease: MOTION_EASE },
            },
          }}
          style={{ transformOrigin: '26.3px 20.8px' }}
        />
      </svg>

      {showWordmark && (
        <span
          style={{
            fontSize: '20px',
            fontWeight: 800,
            letterSpacing: '-0.045em',
            lineHeight: 1,
            color: 'var(--fs-text)',
          }}
        >
          FlatSync
        </span>
      )}
    </motion.span>
  );
}
