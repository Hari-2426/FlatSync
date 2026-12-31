import { useState } from 'react';
import { moderationService } from '../services/moderationService';
import { useFlatmateContext } from '../context/FlatmateContext';
import { REPORT_REASONS } from '../utils/flatmateFormatters';

export function ReportUserModal({ isOpen, profileId, displayName, onClose }) {
  const { showToast } = useFlatmateContext();
  const [reason, setReason] = useState('FAKE_PROFILE');
  const [description, setDescription] = useState('');
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState('');

  if (!isOpen) return null;

  const submit = async (e) => {
    e.preventDefault();
    setErr('');
    setBusy(true);
    try {
      await moderationService.report({
        reportedProfileId: profileId,
        reason,
        description,
      });
      showToast('Report submitted. Thank you for keeping FlatSync safe.');
      setDescription('');
      onClose();
    } catch (error) {
      setErr(error?.message || 'Could not submit report.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="fm-modal-root" role="dialog" aria-modal="true" aria-labelledby="fm-report-title">
      <div className="fm-modal-backdrop" onClick={() => !busy && onClose()} />
      <form className="fm-modal-card fm-modal-card--sm" onSubmit={submit}>
        <h3 id="fm-report-title" className="fm-modal-title">Report {displayName || 'profile'}</h3>
        <p className="fm-modal-desc">
          Reports are confidential and reviewed by our team. They are never shared with the reported user.
        </p>
        {err && <div className="fm-alert-error" role="alert">{err}</div>}

        <div className="pf-form-field">
          <label htmlFor="fm-rep-reason" className="pf-label">Reason</label>
          <select id="fm-rep-reason" className="pf-select" value={reason} onChange={(e) => setReason(e.target.value)}>
            {REPORT_REASONS.map((r) => (
              <option key={r.value} value={r.value}>{r.label}</option>
            ))}
          </select>
        </div>

        <div className="pf-form-field">
          <label htmlFor="fm-rep-desc" className="pf-label">Details (optional)</label>
          <textarea
            id="fm-rep-desc"
            rows={3}
            maxLength={500}
            className="pf-input"
            style={{ height: 'auto', padding: '10px 12px', resize: 'vertical' }}
            placeholder="Share any context that can help us review this report."
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
        </div>

        <div className="fm-modal-foot">
          <button type="button" className="fm-btn-outline-sm" disabled={busy} onClick={onClose}>
            Cancel
          </button>
          <button type="submit" className="fm-btn-danger" disabled={busy}>
            {busy ? 'Submitting…' : 'Submit report'}
          </button>
        </div>
      </form>
    </div>
  );
}
