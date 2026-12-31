import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { ArrowLeft, ArrowRight, ChevronDown } from 'lucide-react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { householdInvitationService } from '../services/householdInvitationService';
import { householdJoinRequestService } from '../services/householdJoinRequestService';
import { GroupCompatibilityBadge } from '../../groupcompatibility/components/GroupCompatibilityBadge';
import { CompatibilityBreakdown } from '../../groupcompatibility/components/CompatibilityBreakdown';
import '../styles/household.css';
import '../styles/householdModal.css';
import '../../groupcompatibility/styles/groupCompatibility.css';

const PENDING_TOKEN_KEY = 'flatsync_pending_invite_token';
const MAX_INTRO_LEN = 500;
const BHK_LABELS = { RK_1: '1 RK', BHK_1: '1 BHK', BHK_2: '2 BHK', BHK_3: '3 BHK', BHK_4: '4 BHK', BHK_5_PLUS: '5+ BHK' };
const RULE_LABELS = {
  SMOKING: 'Smoking', DRINKING: 'Drinking', FOOD: 'Food & cooking', GUESTS: 'Guests',
  PETS: 'Pets', QUIET_HOURS: 'Quiet hours', CLEANLINESS: 'Cleanliness',
  SHARED_RESPONSIBILITIES: 'Shared responsibilities', CUSTOM: 'Custom',
};

export function JoinFlatPage() {
  const [params, setParams] = useSearchParams();
  const navigate = useNavigate();
  const { isAuthenticated, isInitializing } = useAuth();

  const [token, setToken] = useState('');
  const [preview, setPreview] = useState(null);
  const [message, setMessage] = useState('');
  const [view, setView] = useState('preview');
  const [rulesExpanded, setRulesExpanded] = useState(false);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    const urlToken = params.get('token');
    if (urlToken) {
      sessionStorage.setItem(PENDING_TOKEN_KEY, urlToken);
      setToken(urlToken);
      params.delete('token');
      setParams(params, { replace: true });
      return;
    }
    const stored = sessionStorage.getItem(PENDING_TOKEN_KEY);
    if (stored) setToken(stored);
    else setLoading(false);
  }, [params, setParams]);

  useEffect(() => {
    if (isInitializing || !token) return;
    if (!isAuthenticated) {
      navigate('/', { replace: true });
      return;
    }
    setLoading(true);
    setError('');
    householdInvitationService.previewByToken(token)
      .then((res) => setPreview(res))
      .catch((err) => setError(err?.message || 'This invitation link is invalid or expired.'))
      .finally(() => setLoading(false));
  }, [isAuthenticated, isInitializing, token, navigate]);

  const handleJoin = async () => {
    setSubmitting(true);
    setError('');
    try {
      await householdJoinRequestService.submit({
        invitationToken: token,
        message: message.trim() || null,
      });
      sessionStorage.removeItem(PENDING_TOKEN_KEY);
      navigate('/my-flat', { replace: true });
    } catch (err) {
      setError(err?.message || 'Could not submit join request.');
    } finally {
      setSubmitting(false);
    }
  };

  const rules = Array.isArray(preview?.rules) ? preview.rules : [];

  return (
    <div className="hh-page hh-page--narrow">
      <div className="hh-section">
        {view === 'compatibility' && preview ? (
          <>
            <button type="button" className="hh-back-link" onClick={() => setView('preview')}>
              <ArrowLeft size={14} /> <span>Back</span>
            </button>
            <h1 className="hh-header__title">Household compatibility</h1>
            <p className="hh-modal-sub" style={{ marginTop: -8 }}>
              See where your living preferences align and what you may want to discuss before moving in.
            </p>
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
            <h1 className="hh-header__title">Join household</h1>
            {error && <div className="hh-alert-error">{error}</div>}
            {loading ? (
              <p className="hh-muted">Checking invitation…</p>
            ) : !preview ? (
              <div className="hh-preview-box">
                <p className="hh-muted">No active invitation link found.</p>
                <button type="button" className="hh-btn-primary" onClick={() => navigate('/my-flat')}>
                  Go to My Flat
                </button>
              </div>
            ) : (
              <div className="hh-preview-box">
                <div className="hh-preview-head">
                  <h2 className="hh-preview-box__name">{preview.householdName}</h2>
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
                    <button type="button" className="gc-link-btn" onClick={() => setView('compatibility')}>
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
                      <ChevronDown size={14} style={{ transform: rulesExpanded ? 'rotate(180deg)' : 'rotate(0deg)', transition: 'transform 180ms ease' }} />
                    </span>
                  </button>
                  <AnimatePresence initial={false}>
                    {rulesExpanded && (
                      <motion.div className="hh-preview-rules__body" initial={{ opacity: 0, height: 0 }} animate={{ opacity: 1, height: 'auto' }} exit={{ opacity: 0, height: 0 }}>
                        {rules.length === 0 ? (
                          <p className="hh-muted" style={{ padding: '10px 12px' }}>No house rules have been added yet.</p>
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
                    value={message}
                    onChange={(e) => setMessage(e.target.value.slice(0, MAX_INTRO_LEN))}
                    maxLength={MAX_INTRO_LEN}
                    placeholder="Tell the flatmates a little about yourself..."
                  />
                </label>

                <div className="hh-modal-foot">
                  <button type="button" className="hh-btn-secondary" onClick={() => {
                    sessionStorage.removeItem(PENDING_TOKEN_KEY);
                    navigate('/my-flat');
                  }}>
                    Cancel
                  </button>
                  <button type="button" className="hh-btn-primary" disabled={submitting} onClick={handleJoin}>
                    {submitting ? 'Submitting…' : 'Request to join'}
                  </button>
                </div>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
