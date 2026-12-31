import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { ArrowLeft, ArrowRight, ChevronDown, X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { householdInvitationService } from '../services/householdInvitationService';
import { householdJoinRequestService } from '../services/householdJoinRequestService';
import { GroupCompatibilityBadge } from '../../groupcompatibility/components/GroupCompatibilityBadge';
import { CompatibilityBreakdown } from '../../groupcompatibility/components/CompatibilityBreakdown';

const BHK_LABELS = {
  RK_1: '1 RK',
  BHK_1: '1 BHK',
  BHK_2: '2 BHK',
  BHK_3: '3 BHK',
  BHK_4: '4 BHK',
  BHK_5_PLUS: '5+ BHK',
};

const RULE_LABELS = {
  SMOKING: 'Smoking',
  DRINKING: 'Drinking',
  FOOD: 'Food & cooking',
  GUESTS: 'Guests',
  PETS: 'Pets',
  QUIET_HOURS: 'Quiet hours',
  CLEANLINESS: 'Cleanliness',
  SHARED_RESPONSIBILITIES: 'Shared responsibilities',
  CUSTOM: 'Custom',
};

const MAX_INTRO_LEN = 500;

export function JoinHouseholdModal({ isOpen, initialToken = '', onClose, onSubmitted }) {
  const [code, setCode] = useState('');
  const [preview, setPreview] = useState(null);
  const [message, setMessage] = useState('');
  const [view, setView] = useState('preview'); // 'preview' | 'compatibility'
  const [rulesExpanded, setRulesExpanded] = useState(false);
  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return undefined;
    setError('');
    setPreview(null);
    setMessage('');
    setView('preview');
    setRulesExpanded(false);
    if (initialToken) {
      setLoading(true);
      householdInvitationService.previewByToken(initialToken)
        .then((res) => setPreview(res))
        .catch((err) => setError(err?.message || 'This invitation link is invalid or expired.'))
        .finally(() => setLoading(false));
    }
    return undefined;
  }, [isOpen, initialToken]);

  useEffect(() => {
    if (!isOpen) return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape') {
        if (view === 'compatibility') setView('preview');
        else if (!submitting) onClose?.();
      }
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, view, submitting, onClose]);

  const handleLookup = async (e) => {
    e.preventDefault();
    if (!code.trim()) {
      setError('Enter an invitation code.');
      return;
    }
    setLoading(true);
    setError('');
    try {
      const res = await householdInvitationService.previewByCode(code.trim());
      setPreview(res);
      setView('preview');
    } catch (err) {
      setPreview(null);
      setError(err?.message || 'Invalid or expired invitation code.');
    } finally {
      setLoading(false);
    }
  };

  const handleRequestJoin = async () => {
    setSubmitting(true);
    setError('');
    try {
      const payload = {
        message: message.trim() || null,
        ...(initialToken ? { invitationToken: initialToken } : { invitationCode: code.trim() }),
      };
      const req = await householdJoinRequestService.submit(payload);
      onSubmitted?.(req);
      onClose?.();
    } catch (err) {
      setError(err?.message || 'Could not submit join request.');
    } finally {
      setSubmitting(false);
    }
  };

  const rules = Array.isArray(preview?.rules) ? preview.rules : [];

  return createPortal(
    <AnimatePresence>
      {isOpen && (
        <div className="hh-modal-root" role="dialog" aria-modal="true" aria-labelledby="hh-join-title">
          <motion.div
            className="hh-modal-backdrop"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => !submitting && onClose?.()}
          />
          <motion.div
            className={`hh-modal-card ${view === 'compatibility' ? 'hh-modal-card--compat' : 'hh-modal-card--sm'}`}
            initial={{ opacity: 0, y: 12, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 8, scale: 0.98 }}
            transition={{ duration: 0.22 }}
          >
            {view === 'compatibility' && preview ? (
              <>
                <div className="hh-modal-head">
                  <div>
                    <button type="button" className="hh-back-link" onClick={() => setView('preview')} style={{ marginBottom: 6 }}>
                      <ArrowLeft size={14} /> <span>Back</span>
                    </button>
                    <h3 id="hh-join-title" className="hh-modal-title">Household compatibility</h3>
                    <p className="hh-modal-sub">
                      See where your living preferences align and what you may want to discuss before moving in.
                    </p>
                  </div>
                  <button type="button" className="hh-icon-close" aria-label="Close" onClick={onClose}>
                    <X size={18} />
                  </button>
                </div>

                <div className="gc-modal-hero">
                  <GroupCompatibilityBadge compatibility={preview.compatibility} />
                </div>

                <CompatibilityBreakdown compatibility={preview.compatibility} showFormulaAccordion />

                <div className="hh-modal-foot">
                  <button type="button" className="hh-btn-primary" onClick={() => setView('preview')}>
                    Back to invitation
                  </button>
                </div>
              </>
            ) : (
              <>
                <div className="hh-modal-head">
                  <h3 id="hh-join-title" className="hh-modal-title">Join a Flat</h3>
                  <button type="button" className="hh-icon-close" aria-label="Close" onClick={onClose}>
                    <X size={18} />
                  </button>
                </div>

                {error && <div className="hh-alert-error">{error}</div>}

                {!preview && !initialToken && (
                  <form onSubmit={handleLookup} className="hh-form">
                    <label className="hh-field">
                      <span>Invitation code</span>
                      <input
                        type="text"
                        className="hh-input hh-code-input"
                        placeholder="XXXX-XXXX"
                        value={code}
                        onChange={(e) => setCode(e.target.value.toUpperCase())}
                        maxLength={12}
                      />
                    </label>
                    <div className="hh-modal-foot">
                      <button type="button" className="hh-btn-secondary" onClick={onClose}>Cancel</button>
                      <button type="submit" className="hh-btn-primary" disabled={loading}>
                        {loading ? 'Checking…' : 'Find flat'}
                      </button>
                    </div>
                  </form>
                )}

                {loading && initialToken && <p className="hh-muted">Checking invitation…</p>}

                {preview && (
                  <div className="hh-preview-box">
                    <div className="hh-preview-head">
                      <h4 className="hh-preview-box__name">{preview.householdName}</h4>
                      <p className="hh-preview-box__loc">{preview.locality}, {preview.city}</p>
                      <p className="hh-preview-box__meta">
                        {BHK_LABELS[preview.bhkConfiguration] || preview.bhkConfiguration}
                        {' · '}
                        {preview.activeMembers} of {preview.maximumMembers} member{preview.maximumMembers === 1 ? '' : 's'}
                        {' · '}
                        {preview.availableSpaces} available space{preview.availableSpaces === 1 ? '' : 's'}
                      </p>
                    </div>

                    {preview.compatibility && (
                      <div className="hh-preview-compat">
                        <GroupCompatibilityBadge compatibility={preview.compatibility} compact />
                        <button
                          type="button"
                          className="gc-link-btn"
                          onClick={() => setView('compatibility')}
                        >
                          <span>View compatibility</span>
                          <ArrowRight size={13} strokeWidth={2.2} />
                        </button>
                      </div>
                    )}

                    <div className="hh-preview-rules">
                      <button
                        type="button"
                        className="hh-preview-rules__trigger"
                        aria-expanded={rulesExpanded}
                        onClick={() => setRulesExpanded((x) => !x)}
                      >
                        <span className="hh-preview-rules__title">House rules</span>
                        <span className="hh-preview-rules__cta">
                          <span>{rulesExpanded ? 'Hide house rules' : 'View house rules'}</span>
                          <ChevronDown
                            size={14}
                            style={{
                              transform: rulesExpanded ? 'rotate(180deg)' : 'rotate(0deg)',
                              transition: 'transform 180ms ease',
                            }}
                          />
                        </span>
                      </button>

                      <AnimatePresence initial={false}>
                        {rulesExpanded && (
                          <motion.div
                            className="hh-preview-rules__body"
                            initial={{ opacity: 0, height: 0 }}
                            animate={{ opacity: 1, height: 'auto' }}
                            exit={{ opacity: 0, height: 0 }}
                            transition={{ duration: 0.2 }}
                          >
                            {rules.length === 0 ? (
                              <p className="hh-muted" style={{ padding: '10px 12px' }}>
                                No house rules have been added yet.
                              </p>
                            ) : (
                              <ul className="hh-preview-rules__list">
                                {rules.map((r) => (
                                  <li key={r.id || r.ruleType} className="hh-preview-rules__item">
                                    <span className="hh-preview-rules__key">{RULE_LABELS[r.ruleType] || r.ruleType}</span>
                                    <strong className="hh-preview-rules__val">{r.ruleValue}</strong>
                                  </li>
                                ))}
                              </ul>
                            )}
                          </motion.div>
                        )}
                      </AnimatePresence>
                    </div>

                    <label className="hh-field">
                      <span className="hh-field__label-row">
                        <span>Short introduction (Optional)</span>
                        <span className="hh-char-count">{message.length} / {MAX_INTRO_LEN}</span>
                      </span>
                      <textarea
                        className="hh-textarea"
                        rows={3}
                        placeholder="Introduce yourself to the household..."
                        value={message}
                        onChange={(e) => setMessage(e.target.value.slice(0, MAX_INTRO_LEN))}
                        maxLength={MAX_INTRO_LEN}
                      />
                    </label>

                    <div className="hh-modal-foot">
                      <button type="button" className="hh-btn-secondary" disabled={submitting} onClick={onClose}>
                        Cancel
                      </button>
                      <button type="button" className="hh-btn-primary" disabled={submitting} onClick={handleRequestJoin}>
                        {submitting ? 'Sending…' : 'Request to join'}
                      </button>
                    </div>
                  </div>
                )}
              </>
            )}
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
