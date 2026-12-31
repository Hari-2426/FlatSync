import { useEffect } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { useScrollLock } from '../../../hooks/useScrollLock';

export function HideProfileConfirmation({ isOpen, isUpdating = false, onCancel, onConfirm }) {
  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape' && !isUpdating) onCancel?.();
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, isUpdating, onCancel]);

  return (
    <AnimatePresence>
      {isOpen && (
        <div className="fm-modal-root" role="dialog" aria-modal="true" aria-labelledby="fm-hide-prof-title">
          <motion.div
            className="fm-modal-backdrop"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.2 }}
            onClick={() => !isUpdating && onCancel?.()}
          />
          <motion.div
            className="fm-modal-card fm-modal-card--sm"
            initial={{ opacity: 0, y: 12, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 8, scale: 0.98 }}
            transition={{ duration: 0.22, ease: [0.22, 1, 0.36, 1] }}
          >
            <h3 id="fm-hide-prof-title" className="fm-modal-title">Hide your profile?</h3>
            <p className="fm-modal-desc">
              Other users will no longer find you in flatmate discovery or send you new connection requests. Your existing connections will remain unchanged.
            </p>
            <div className="fm-modal-foot">
              <button type="button" className="fm-btn-outline-sm" disabled={isUpdating} onClick={onCancel}>
                Cancel
              </button>
              <button type="button" className="fm-btn-primary-sm" disabled={isUpdating} onClick={onConfirm}>
                {isUpdating ? 'Hiding…' : 'Hide profile'}
              </button>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}
