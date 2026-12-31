import { useEffect } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { GroupCompatibilityBadge } from './GroupCompatibilityBadge';
import { CompatibilityBreakdown } from './CompatibilityBreakdown';

export function GroupCompatibilityModal({ isOpen, title = 'Household compatibility', compatibility, onClose }) {
  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape') onClose?.();
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, onClose]);

  return createPortal(
    <AnimatePresence>
      {isOpen && (
        <div className="hh-modal-root" role="dialog" aria-modal="true" aria-label={title}>
          <motion.div
            className="hh-modal-backdrop"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={onClose}
          />
          <motion.div
            className="hh-modal-card hh-modal-card--compat"
            initial={{ opacity: 0, y: 12, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 8, scale: 0.98 }}
            transition={{ duration: 0.22, ease: [0.22, 1, 0.36, 1] }}
          >
            <div className="hh-modal-head">
              <div>
                <h3 className="hh-modal-title">{title}</h3>
                <p className="hh-modal-sub">
                  See where your living preferences align and what you may want to discuss before moving in.
                </p>
              </div>
              <button type="button" className="hh-icon-close" aria-label="Close" onClick={onClose}>
                <X size={18} />
              </button>
            </div>

            <div className="gc-modal-hero">
              <GroupCompatibilityBadge compatibility={compatibility} />
              {typeof compatibility?.personalScore === 'number' && (
                <div className="gc-personal-pill">
                  <span>Personal match</span>
                  <strong>{compatibility.personalScore}%</strong>
                </div>
              )}
            </div>

            <CompatibilityBreakdown compatibility={compatibility} showFormulaAccordion />

            <div className="hh-modal-foot">
              <button type="button" className="hh-btn-primary" onClick={onClose}>
                Done
              </button>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
