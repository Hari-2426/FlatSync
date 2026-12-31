import { useEffect, useRef } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { useScrollLock } from '../../hooks/useScrollLock';
import {
  modalBackdropVariants,
  modalDialogVariants,
  modalIconVariants,
} from '../../animations/modalVariants';
import './modals.css';

/**
 * Reusable accessible confirmation dialog with:
 * - Focus trap (Tab / Shift+Tab stays inside)
 * - Default focus target (defaults to Cancel for destructive flows)
 * - Focus restoration on close
 * - Escape key & backdrop click handling
 * - Body scroll locking
 */
export function ConfirmationModal({
  isOpen,
  title,
  description,
  icon,
  iconTone = 'danger',
  warningMessage = '',
  errorMessage = '',
  cancelLabel = 'Cancel',
  confirmLabel = 'Confirm',
  confirmLoading = false,
  confirmDisabled = false,
  defaultFocus = 'cancel',
  onCancel,
  onConfirm,
}) {
  const dialogRef = useRef(null);
  const cancelBtnRef = useRef(null);
  const confirmBtnRef = useRef(null);
  const previousFocusRef = useRef(null);

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return undefined;

    previousFocusRef.current = document.activeElement;
    const focusTimer = setTimeout(() => {
      const target = defaultFocus === 'confirm' ? confirmBtnRef.current : cancelBtnRef.current;
      target?.focus();
    }, 30);

    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        if (!confirmLoading) {
          event.preventDefault();
          onCancel?.();
        }
        return;
      }

      if (event.key === 'Tab' && dialogRef.current) {
        const focusables = dialogRef.current.querySelectorAll(
          'button:not([disabled]), [href], input:not([disabled]), [tabindex]:not([tabindex="-1"])'
        );
        if (focusables.length === 0) return;
        const first = focusables[0];
        const last = focusables[focusables.length - 1];
        if (event.shiftKey && document.activeElement === first) {
          event.preventDefault();
          last.focus();
        } else if (!event.shiftKey && document.activeElement === last) {
          event.preventDefault();
          first.focus();
        }
      }
    };

    document.addEventListener('keydown', handleKeyDown);
    return () => {
      clearTimeout(focusTimer);
      document.removeEventListener('keydown', handleKeyDown);
      previousFocusRef.current?.focus?.();
    };
  }, [isOpen, defaultFocus, confirmLoading, onCancel]);

  if (typeof document === 'undefined') return null;

  return createPortal(
    <AnimatePresence>
      {isOpen && (
        <div
          className="fs-confirm-overlay"
          role="dialog"
          aria-modal="true"
          aria-labelledby="fs-confirm-title"
          aria-describedby="fs-confirm-desc"
        >
          <motion.div
            className="fs-confirm-backdrop"
            variants={modalBackdropVariants}
            initial="hidden"
            animate="visible"
            exit="exit"
            onClick={() => {
              if (!confirmLoading) onCancel?.();
            }}
          />

          <motion.div
            ref={dialogRef}
            className="fs-confirm-dialog"
            variants={modalDialogVariants}
            initial="hidden"
            animate="visible"
            exit="exit"
          >
            {icon && (
              <motion.div
                className={`fs-confirm-icon fs-confirm-icon--${iconTone}`}
                variants={modalIconVariants}
                initial="hidden"
                animate="visible"
                aria-hidden="true"
              >
                {icon}
              </motion.div>
            )}

            <h2 id="fs-confirm-title" className="fs-confirm-title">
              {title}
            </h2>
            <p id="fs-confirm-desc" className="fs-confirm-desc">
              {description}
            </p>

            {warningMessage && (
              <div className="fs-confirm-warning" role="alert">
                {warningMessage}
              </div>
            )}

            {errorMessage && (
              <div className="fs-confirm-error" role="alert">
                {errorMessage}
              </div>
            )}

            <div className="fs-confirm-actions">
              <motion.button
                ref={cancelBtnRef}
                type="button"
                className="fs-confirm-btn fs-confirm-btn--cancel"
                disabled={confirmLoading}
                whileTap={{ scale: 0.98 }}
                onClick={onCancel}
              >
                {cancelLabel}
              </motion.button>

              <motion.button
                ref={confirmBtnRef}
                type="button"
                className="fs-confirm-btn fs-confirm-btn--danger"
                disabled={confirmLoading || confirmDisabled}
                whileTap={{ scale: 0.98 }}
                onClick={onConfirm}
              >
                {confirmLoading && <span className="fs-confirm-spinner" aria-hidden="true" />}
                <span>{confirmLoading ? 'Working…' : confirmLabel}</span>
              </motion.button>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
