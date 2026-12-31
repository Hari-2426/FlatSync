import { AnimatePresence, motion } from 'framer-motion';
import { EyeOff, X } from 'lucide-react';

/**
 * Subtle dismissible banner rendered on Find a Flatmate when user is HIDDEN
 * or unconfigured. Smoothly collapses when profile becomes VISIBLE.
 */
export function VisibilityBanner({ show, onMakeVisible, onDismiss }) {
  return (
    <AnimatePresence initial={false}>
      {show && (
        <motion.div
          className="fm-vis-banner-wrap"
          initial={{ opacity: 0, height: 0, marginTop: -8 }}
          animate={{ opacity: 1, height: 'auto', marginTop: 0 }}
          exit={{ opacity: 0, height: 0, marginTop: -8 }}
          transition={{ duration: 0.24, ease: [0.22, 1, 0.36, 1] }}
        >
          <div className="fm-vis-banner" role="region" aria-label="Profile visibility notice">
            <div className="fm-vis-banner__left">
              <span className="fm-vis-banner__icon" aria-hidden="true">
                <EyeOff size={17} strokeWidth={1.9} />
              </span>
              <div className="fm-vis-banner__copy">
                <strong className="fm-vis-banner__title">You&apos;re currently browsing privately</strong>
                <p className="fm-vis-banner__desc">
                  Other flatmates cannot discover your profile or send you new connection requests.
                </p>
              </div>
            </div>

            <div className="fm-vis-banner__actions">
              <button type="button" className="fm-btn-primary-sm" onClick={onMakeVisible}>
                Make me visible
              </button>
              <button
                type="button"
                className="fm-vis-banner__dismiss"
                aria-label="Dismiss visibility notice"
                onClick={onDismiss}
              >
                <X size={16} strokeWidth={2} />
              </button>
            </div>
          </div>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
