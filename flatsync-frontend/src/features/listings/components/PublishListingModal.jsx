import { useEffect, useRef } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { CheckCircle2 } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { modalBackdropVariants, modalDialogVariants } from '../../../animations/modalVariants';
import '../../../components/modals/modals.css';

/**
 * Charcoal confirmation modal for publishing a listing (never uses danger red).
 */
export function PublishListingModal({
  isOpen,
  isUpdatingPublished = false,
  isPublishing = false,
  error = '',
  onCancel,
  onConfirm,
}) {
  const cancelRef = useRef(null);
  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return undefined;
    const t = setTimeout(() => cancelRef.current?.focus(), 30);
    const onKey = (e) => {
      if (e.key === 'Escape' && !isPublishing) onCancel?.();
    };
    document.addEventListener('keydown', onKey);
    return () => {
      clearTimeout(t);
      document.removeEventListener('keydown', onKey);
    };
  }, [isOpen, isPublishing, onCancel]);

  if (typeof document === 'undefined') return null;

  return createPortal(
    <AnimatePresence>
      {isOpen && (
        <div className="fs-confirm-overlay" role="dialog" aria-modal="true" aria-labelledby="fs-pub-title">
          <motion.div
            className="fs-confirm-backdrop"
            variants={modalBackdropVariants}
            initial="hidden"
            animate="visible"
            exit="exit"
            onClick={() => {
              if (!isPublishing) onCancel?.();
            }}
          />
          <motion.div
            className="fs-confirm-dialog"
            variants={modalDialogVariants}
            initial="hidden"
            animate="visible"
            exit="exit"
          >
            <div className="fs-confirm-icon" style={{ backgroundColor: '#EEF7F2', color: '#216A4B' }} aria-hidden="true">
              <CheckCircle2 size={26} strokeWidth={1.9} />
            </div>
            <h2 id="fs-pub-title" className="fs-confirm-title">
              {isUpdatingPublished ? 'Publish updated changes?' : 'Publish this listing?'}
            </h2>
            <p className="fs-confirm-desc">
              {isUpdatingPublished
                ? 'Your saved draft edits will replace the currently active listing.'
                : 'Your property will become available for discovery once published.'}
            </p>
            {error && <div className="fs-confirm-error" role="alert">{error}</div>}
            <div className="fs-confirm-actions">
              <button
                ref={cancelRef}
                type="button"
                className="fs-confirm-btn fs-confirm-btn--cancel"
                disabled={isPublishing}
                onClick={onCancel}
              >
                Cancel
              </button>
              <button
                type="button"
                className="fs-confirm-btn"
                style={{ backgroundColor: '#262B31', color: '#FFFFFF' }}
                disabled={isPublishing}
                onClick={onConfirm}
              >
                {isPublishing && <span className="fs-confirm-spinner" aria-hidden="true" />}
                <span>{isPublishing ? 'Publishing…' : 'Publish Listing'}</span>
              </button>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
