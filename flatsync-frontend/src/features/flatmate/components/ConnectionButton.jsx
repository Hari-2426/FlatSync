import { useState } from 'react';
import { Check, Loader2, UserRoundPlus, X } from 'lucide-react';
import { connectionService } from '../services/connectionService';
import { useFlatmateContext } from '../context/FlatmateContext';

export function ConnectionButton({
  profileId,
  displayName,
  status = 'NONE',
  requestId = null,
  incomingRequest = false,
  onStatusChange,
  compact = false,
}) {
  const { myProfile, refreshCounts, showToast } = useFlatmateContext();
  const [busy, setBusy] = useState(false);
  const [confirmHiddenOpen, setConfirmHiddenOpen] = useState(false);

  const isMyProfileHidden = myProfile && myProfile.visibility !== 'VISIBLE';

  const doSend = async () => {
    setBusy(true);
    try {
      const res = await connectionService.sendRequest(profileId);
      onStatusChange?.({ status: res.status, requestId: res.requestId, incomingRequest: false });
      refreshCounts();
      showToast(`Connection request sent to ${displayName || 'flatmate'}.`);
    } catch (err) {
      showToast(err?.message || 'Could not send request.', 'error');
    } finally {
      setBusy(false);
      setConfirmHiddenOpen(false);
    }
  };

  const handleConnect = (e) => {
    e.preventDefault();
    e.stopPropagation();
    if (isMyProfileHidden) {
      setConfirmHiddenOpen(true);
      return;
    }
    doSend();
  };

  const handleCancel = async (e) => {
    e.preventDefault();
    e.stopPropagation();
    if (!requestId) return;
    setBusy(true);
    try {
      await connectionService.cancel(requestId);
      onStatusChange?.({ status: 'NONE', requestId: null, incomingRequest: false });
      refreshCounts();
      showToast('Connection request cancelled.');
    } catch (err) {
      showToast(err?.message || 'Could not cancel request.', 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleAccept = async (e) => {
    e.preventDefault();
    e.stopPropagation();
    if (!requestId) return;
    setBusy(true);
    try {
      await connectionService.accept(requestId);
      onStatusChange?.({ status: 'ACCEPTED', requestId, incomingRequest: false });
      refreshCounts();
      showToast(`You are now connected with ${displayName || 'this member'}.`);
    } catch (err) {
      showToast(err?.message || 'Could not accept request.', 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleDecline = async (e) => {
    e.preventDefault();
    e.stopPropagation();
    if (!requestId) return;
    setBusy(true);
    try {
      await connectionService.decline(requestId);
      onStatusChange?.({ status: 'NONE', requestId: null, incomingRequest: false });
      refreshCounts();
      showToast('Request declined.');
    } catch (err) {
      showToast(err?.message || 'Could not decline request.', 'error');
    } finally {
      setBusy(false);
    }
  };

  if (status === 'ACCEPTED') {
    return (
      <span className="fm-conn-pill fm-conn-pill--connected" onClick={(e) => e.stopPropagation()}>
        <Check size={14} strokeWidth={2.4} />
        <span>Connected</span>
      </span>
    );
  }

  if (status === 'PENDING' && incomingRequest) {
    return (
      <div className="fm-conn-dual" onClick={(e) => e.stopPropagation()}>
        <button type="button" className="fm-btn-primary-sm" disabled={busy} onClick={handleAccept}>
          {busy ? <Loader2 size={14} className="fm-spin" /> : 'Accept'}
        </button>
        <button type="button" className="fm-btn-outline-sm" disabled={busy} onClick={handleDecline}>
          Decline
        </button>
      </div>
    );
  }

  if (status === 'PENDING') {
    return (
      <button
        type="button"
        className="fm-btn-outline-sm"
        disabled={busy}
        onClick={handleCancel}
      >
        {busy ? <Loader2 size={14} className="fm-spin" /> : <X size={14} />}
        <span>{compact ? 'Cancel' : 'Cancel request'}</span>
      </button>
    );
  }

  return (
    <>
      <button
        type="button"
        className="fm-connect-btn"
        disabled={busy}
        onClick={handleConnect}
      >
        {busy ? <Loader2 size={15} className="fm-spin" /> : <UserRoundPlus size={15} strokeWidth={2} />}
        <span>Connect</span>
      </button>

      {confirmHiddenOpen && (
        <div className="fm-modal-root" role="dialog" aria-modal="true" aria-labelledby="fm-hidden-req-title" onClick={(e) => e.stopPropagation()}>
          <div className="fm-modal-backdrop" onClick={() => !busy && setConfirmHiddenOpen(false)} />
          <div className="fm-modal-card fm-modal-card--sm">
            <h3 id="fm-hidden-req-title" className="fm-modal-title">Send request from hidden profile?</h3>
            <p className="fm-modal-desc">
              Your discovery profile is currently hidden. When you send this request, {displayName || 'the recipient'} will see your display name, occupation, general city, and shared lifestyle preferences so they can respond. Your email, phone number, and exact address remain private.
            </p>
            <div className="fm-modal-foot">
              <button type="button" className="fm-btn-outline-sm" disabled={busy} onClick={() => setConfirmHiddenOpen(false)}>
                Cancel
              </button>
              <button type="button" className="fm-connect-btn" disabled={busy} onClick={doSend}>
                {busy ? 'Sending…' : 'Send request'}
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
