import { useState } from 'react';
import { moderationService } from '../services/moderationService';
import { useFlatmateContext } from '../context/FlatmateContext';

export function BlockUserModal({ isOpen, profileId, displayName, onClose, onBlocked }) {
  const { showToast, refreshCounts, refreshSavedIds } = useFlatmateContext();
  const [busy, setBusy] = useState(false);

  if (!isOpen) return null;

  const confirmBlock = async () => {
    setBusy(true);
    try {
      await moderationService.block(profileId);
      showToast(`${displayName || 'User'} has been blocked.`);
      refreshCounts();
      refreshSavedIds();
      onBlocked?.(profileId);
      onClose();
    } catch (err) {
      showToast(err?.message || 'Could not block user.', 'error');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="fm-modal-root" role="dialog" aria-modal="true" aria-labelledby="fm-block-title">
      <div className="fm-modal-backdrop" onClick={() => !busy && onClose()} />
      <div className="fm-modal-card fm-modal-card--sm">
        <h3 id="fm-block-title" className="fm-modal-title">Block {displayName || 'this user'}?</h3>
        <p className="fm-modal-desc">
          Blocking removes any existing connection, cancels pending requests in both directions, and hides both profiles from each other in discovery. You can unblock them anytime in Settings.
        </p>
        <div className="fm-modal-foot">
          <button type="button" className="fm-btn-outline-sm" disabled={busy} onClick={onClose}>
            Cancel
          </button>
          <button type="button" className="fm-btn-danger" disabled={busy} onClick={confirmBlock}>
            {busy ? 'Blocking…' : 'Block user'}
          </button>
        </div>
      </div>
    </div>
  );
}
