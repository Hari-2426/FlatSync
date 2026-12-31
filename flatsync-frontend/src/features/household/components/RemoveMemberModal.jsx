import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

export function RemoveMemberModal({ member, busy, onCancel, onConfirm }) {
  return createPortal(
    <AnimatePresence>
      {member && (
        <div className="hh-modal-root" role="dialog" aria-modal="true" aria-labelledby="hh-rm-title">
          <motion.div className="hh-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => !busy && onCancel?.()} />
          <motion.div className="hh-modal-card hh-modal-card--xs" initial={{ opacity: 0, scale: 0.97 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: 0.97 }}>
            <div className="hh-member-confirm-head">
              <FlatmateAvatar src={member.avatarUrl} name={member.displayName} size={42} />
              <div>
                <h3 id="hh-rm-title" className="hh-modal-title">Remove {member.displayName} from this flat?</h3>
                <p className="hh-modal-desc" style={{ marginTop: 4 }}>
                  {member.displayName} will lose access to this household.
                </p>
              </div>
            </div>
            <div className="hh-modal-foot">
              <button type="button" className="hh-btn-secondary" disabled={busy} onClick={onCancel}>Cancel</button>
              <button type="button" className="hh-btn-danger" disabled={busy} onClick={onConfirm}>
                {busy ? 'Removing…' : 'Remove member'}
              </button>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
