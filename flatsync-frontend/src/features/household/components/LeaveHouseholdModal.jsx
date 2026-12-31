import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';

export function LeaveHouseholdModal({ isOpen, archiveMode = false, busy, onCancel, onConfirm }) {
  return createPortal(
    <AnimatePresence>
      {isOpen && (
        <div className="hh-modal-root" role="dialog" aria-modal="true" aria-labelledby="hh-leave-title">
          <motion.div className="hh-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => !busy && onCancel?.()} />
          <motion.div className="hh-modal-card hh-modal-card--xs" initial={{ opacity: 0, scale: 0.97 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: 0.97 }}>
            <h3 id="hh-leave-title" className="hh-modal-title">
              {archiveMode ? 'Archive and leave this flat?' : 'Are you sure you want to leave this flat?'}
            </h3>
            <p className="hh-modal-desc">
              {archiveMode
                ? 'You are the only remaining member. Leaving will archive this household and revoke active invitations.'
                : 'You will lose access to this household, its members, and house rules.'}
            </p>
            <div className="hh-modal-foot">
              <button type="button" className="hh-btn-secondary" disabled={busy} onClick={onCancel}>Cancel</button>
              <button type="button" className="hh-btn-danger" disabled={busy} onClick={onConfirm}>
                {busy ? (archiveMode ? 'Archiving…' : 'Leaving…') : (archiveMode ? 'Archive flat' : 'Leave flat')}
              </button>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
