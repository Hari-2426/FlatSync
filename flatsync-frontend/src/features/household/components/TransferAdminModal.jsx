import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { X } from 'lucide-react';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

export function TransferAdminModal({ isOpen, members = [], busy, onClose, onSubmit }) {
  const candidates = members.filter((m) => !m.self && m.role !== 'ADMIN');
  const [selectedUserId, setSelectedUserId] = useState(candidates[0]?.userId || '');

  useEffect(() => {
    if (isOpen && (!selectedUserId || !candidates.some((c) => c.userId === selectedUserId))) {
      setSelectedUserId(candidates[0]?.userId || '');
    }
  }, [isOpen, candidates, selectedUserId]);

  const activeId = selectedUserId || candidates[0]?.userId || '';

  return createPortal(
    <AnimatePresence>
      {isOpen && (
        <div className="hh-modal-root" role="dialog" aria-modal="true" aria-labelledby="hh-xfer-title">
          <motion.div className="hh-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => !busy && onClose?.()} />
          <motion.div className="hh-modal-card hh-modal-card--xs" initial={{ opacity: 0, scale: 0.97 }} animate={{ opacity: 1, scale: 1 }} exit={{ opacity: 0, scale: 0.97 }}>
            <div className="hh-modal-head">
              <h3 id="hh-xfer-title" className="hh-modal-title">Transfer administration</h3>
              <button type="button" className="hh-icon-close" aria-label="Close" onClick={onClose}><X size={18} /></button>
            </div>
            <p className="hh-modal-desc">
              The selected member must accept before ownership transfers. Active invitations will be revoked automatically on transfer.
            </p>
            <div className="hh-xfer-list" role="radiogroup" aria-label="Choose new household admin">
              {candidates.map((m) => {
                const selected = activeId === m.userId;
                return (
                  <button
                    key={m.userId}
                    type="button"
                    role="radio"
                    aria-checked={selected}
                    className={`hh-xfer-option ${selected ? 'is-selected' : ''}`}
                    onClick={() => setSelectedUserId(m.userId)}
                  >
                    <FlatmateAvatar src={m.avatarUrl} name={m.displayName} size={34} />
                    <span className="hh-xfer-option__name">{m.displayName}</span>
                    <span className="hh-xfer-option__dot" aria-hidden="true" />
                  </button>
                );
              })}
            </div>
            <div className="hh-modal-foot">
              <button type="button" className="hh-btn-secondary" disabled={busy} onClick={onClose}>Cancel</button>
              <button
                type="button"
                className="hh-btn-primary"
                disabled={busy || candidates.length === 0}
                onClick={() => onSubmit?.(activeId)}
              >
                {busy ? 'Sending…' : 'Send transfer request'}
              </button>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
