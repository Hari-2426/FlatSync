import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { RefreshCw, Trash2, X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { householdInvitationService } from '../services/householdInvitationService';
import { InvitationCodeCard } from './InvitationCodeCard';

export function InviteMemberModal({ isOpen, householdId, onClose, onToast }) {
  const [generated, setGenerated] = useState(null);
  const [history, setHistory] = useState([]);
  const [busy, setBusy] = useState(false);

  useScrollLock(isOpen);

  const loadHistory = () => {
    if (!householdId) return;
    householdInvitationService.listForHousehold(householdId)
      .then((res) => setHistory(Array.isArray(res) ? res : []))
      .catch(() => setHistory([]));
  };

  useEffect(() => {
    if (!isOpen) return undefined;
    setGenerated(null);
    loadHistory();
    const onKey = (e) => {
      if (e.key === 'Escape') onClose?.();
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, householdId, onClose]);

  const handleGenerate = async () => {
    setBusy(true);
    try {
      const inv = await householdInvitationService.create(householdId, { maximumUses: 1 });
      setGenerated(inv);
      loadHistory();
    } catch (err) {
      onToast?.(err?.message || 'Could not generate invitation.', 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleRevoke = async (id) => {
    try {
      await householdInvitationService.revoke(householdId, id);
      loadHistory();
      onToast?.('Invitation revoked.');
    } catch (err) {
      onToast?.(err?.message || 'Could not revoke invitation.', 'error');
    }
  };

  const activeInvites = history.filter((i) => i.status === 'ACTIVE');

  return createPortal(
    <AnimatePresence>
      {isOpen && (
        <div className="hh-modal-root" role="dialog" aria-modal="true" aria-labelledby="hh-inv-title">
          <motion.div className="hh-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={onClose} />
          <motion.div
            className="hh-modal-card hh-modal-card--sm"
            initial={{ opacity: 0, y: 12, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 8, scale: 0.98 }}
            transition={{ duration: 0.22 }}
          >
            <div className="hh-modal-head">
              <h3 id="hh-inv-title" className="hh-modal-title">Invite member</h3>
              <button type="button" className="hh-icon-close" aria-label="Close" onClick={onClose}><X size={18} /></button>
            </div>

            {generated ? (
              <InvitationCodeCard invitation={generated} />
            ) : (
              <p className="hh-modal-desc">
                Generate a private 48-hour invitation code and link. Anyone invited must still be approved before joining.
              </p>
            )}

            <button type="button" className="hh-btn-primary" disabled={busy} onClick={handleGenerate} style={{ width: '100%', marginTop: 12 }}>
              <RefreshCw size={15} />
              <span>{generated ? 'Regenerate invitation' : busy ? 'Generating…' : 'Generate invitation code'}</span>
            </button>

            {activeInvites.length > 0 && (
              <div className="hh-inv-history">
                <h4 className="hh-inv-history__title">Active invitations ({activeInvites.length})</h4>
                {activeInvites.map((inv) => (
                  <div key={inv.id} className="hh-inv-history__row">
                    <span>
                      {inv.invitedUserName ? `Direct invite to ${inv.invitedUserName}` : 'Shareable invite'}
                      {' · '}Expires {new Date(inv.expiresAt).toLocaleDateString('en-IN', { day: 'numeric', month: 'short' })}
                    </span>
                    <button type="button" className="hh-icon-danger" aria-label="Revoke invitation" onClick={() => handleRevoke(inv.id)}>
                      <Trash2 size={14} />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
