import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { Eye, EyeOff, Lock, X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { flatmateService } from '../services/flatmateService';
import { useFlatmateContext } from '../context/FlatmateContext';
import { FlatmateIntentSelector } from './FlatmateIntentSelector';
import { FlatmateAvatar } from './FlatmateAvatar';
import { SharedInformationEditor } from './SharedInformationEditor';
import { formatBudgetDisplay, formatIntentLabel, formatOccupationLabel } from '../utils/flatmateFormatters';

export function FlatmateVisibilityModal({ isOpen, onClose, onSaved }) {
  const navigate = useNavigate();
  const { myProfile, setMyProfile, showToast } = useFlatmateContext();
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const [intent, setIntent] = useState('NEEDS_ROOM');
  const [visibility, setVisibility] = useState('HIDDEN');
  const [linkedListingId, setLinkedListingId] = useState('');
  const [overrideCity, setOverrideCity] = useState('');
  const [overrideLocalitiesText, setOverrideLocalitiesText] = useState('');
  const [overrideMinBudget, setOverrideMinBudget] = useState('');
  const [overrideMaxBudget, setOverrideMaxBudget] = useState('');
  const [overrideMoveInDate, setOverrideMoveInDate] = useState('');
  const [overrideFlexibleMove, setOverrideFlexibleMove] = useState(false);
  const [overrideBio, setOverrideBio] = useState('');
  const [flags, setFlags] = useState({});

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen || !myProfile) return;
    setError('');
    setIntent(myProfile.intent || 'NEEDS_ROOM');
    setVisibility(myProfile.visibility || 'HIDDEN');
    setLinkedListingId(myProfile.linkedListingId || '');
    setOverrideCity(myProfile.overrideCity || '');
    setOverrideLocalitiesText((myProfile.overrideLocalities || []).join(', '));
    setOverrideMinBudget(myProfile.overrideMinBudget ?? '');
    setOverrideMaxBudget(myProfile.overrideMaxBudget ?? '');
    setOverrideMoveInDate(myProfile.overrideMoveInDate || '');
    setOverrideFlexibleMove(Boolean(myProfile.overrideFlexibleMove));
    setOverrideBio(myProfile.overrideBio || '');
    setFlags({
      showFoodPreference: myProfile.showFoodPreference !== false,
      showSmoking: myProfile.showSmoking !== false,
      showDrinking: myProfile.showDrinking !== false,
      showCleanliness: myProfile.showCleanliness !== false,
      showSleepSchedule: myProfile.showSleepSchedule !== false,
      showPetPreference: myProfile.showPetPreference !== false,
      showGuestFrequency: myProfile.showGuestFrequency !== false,
      showWorkingMode: myProfile.showWorkingMode !== false,
      showPersonality: myProfile.showPersonality !== false,
    });
  }, [isOpen, myProfile]);

  useEffect(() => {
    if (!isOpen) return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, onClose]);

  const handleSave = async () => {
    setError('');
    if (overrideMinBudget !== '' && overrideMaxBudget !== '' && Number(overrideMinBudget) > Number(overrideMaxBudget)) {
      setError('Minimum budget cannot exceed maximum budget.');
      return;
    }
    const effectiveCityCheck = overrideCity.trim() || myProfile?.effectiveCity || '';
    if (visibility === 'VISIBLE' && !effectiveCityCheck) {
      setError('Please enter your intended city before making your profile visible.');
      return;
    }
    setSaving(true);
    try {
      const locs = overrideLocalitiesText
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
      const updated = await flatmateService.updateMyProfile({
        intent,
        visibility,
        linkedListingId: intent === 'HAS_FLAT' && linkedListingId ? linkedListingId : null,
        overrideCity: overrideCity.trim() || null,
        overrideLocalities: locs,
        overrideMinBudget: overrideMinBudget !== '' ? Number(overrideMinBudget) : null,
        overrideMaxBudget: overrideMaxBudget !== '' ? Number(overrideMaxBudget) : null,
        overrideMoveInDate: overrideFlexibleMove ? null : overrideMoveInDate || null,
        overrideFlexibleMove,
        overrideBio: overrideBio.trim() || null,
        ...flags,
      });
      setMyProfile(updated);
      showToast(
        visibility === 'VISIBLE'
          ? 'Your profile is now visible to potential flatmates.'
          : 'Your profile is now hidden from discovery.'
      );
      onSaved?.(updated);
      onClose();
    } catch (err) {
      setError(err?.message || 'Could not save visibility settings.');
    } finally {
      setSaving(false);
    }
  };

  const previewCity = overrideCity.trim() || myProfile?.effectiveCity || '';
  const previewLocs = overrideLocalitiesText
    ? overrideLocalitiesText.split(',').map((s) => s.trim()).filter(Boolean)
    : myProfile?.effectiveLocalities || [];
  const previewBudget = formatBudgetDisplay({
    intent,
    minBudget: overrideMinBudget !== '' ? overrideMinBudget : myProfile?.effectiveMinBudget,
    maxBudget: overrideMaxBudget !== '' ? overrideMaxBudget : myProfile?.effectiveMaxBudget,
    monthlyRent: overrideMaxBudget !== '' ? overrideMaxBudget : myProfile?.effectiveMonthlyRent,
  });

  return (
    <AnimatePresence>
      {isOpen && (
        <div className="fm-modal-root" role="dialog" aria-modal="true" aria-labelledby="fm-vis-title">
          <motion.div
            className="fm-modal-backdrop"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => !saving && onClose()}
          />
          <motion.div
            className="fm-modal-card fm-modal-card--lg"
            initial={{ opacity: 0, y: 14, scale: 0.985 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 10, scale: 0.985 }}
            transition={{ duration: 0.22, ease: [0.22, 1, 0.36, 1] }}
          >
            <header className="fm-modal-head">
              <div>
                <h2 id="fm-vis-title" className="fm-modal-title">My visibility</h2>
                <p className="fm-modal-sub">Choose how you&apos;d like to appear to potential flatmates.</p>
              </div>
              <button type="button" className="fs-icon-btn" aria-label="Close visibility settings" onClick={onClose}>
                <X size={19} />
              </button>
            </header>

            <div className="fm-modal-body">
              {error && <div className="fm-alert-error" role="alert">{error}</div>}

              {/* Intent selection */}
              <section className="fm-sec">
                <h3 className="fm-sec__label">Discovery intent</h3>
                <FlatmateIntentSelector value={intent} onChange={setIntent} />
              </section>

              {/* HAS_FLAT optional linked listing */}
              {intent === 'HAS_FLAT' && (myProfile?.eligibleListings?.length || 0) > 0 && (
                <section className="fm-sec">
                  <label htmlFor="fm-vis-listing" className="fm-sec__label">Link an active flat listing (optional)</label>
                  <select
                    id="fm-vis-listing"
                    className="pf-select"
                    value={linkedListingId}
                    onChange={(e) => setLinkedListingId(e.target.value)}
                  >
                    <option value="">Manual setup (no linked listing)</option>
                    {myProfile.eligibleListings.map((l) => (
                      <option key={l.listingId} value={l.listingId}>
                        {l.listingTitle} — {[l.locality, l.city].filter(Boolean).join(', ')}
                      </option>
                    ))}
                  </select>
                </section>
              )}

              {/* Discovery-specific overrides (leaves personal profile untouched!) */}
              <section className="fm-sec">
                <h3 className="fm-sec__label">Accommodation details (optional overrides)</h3>
                <div className="fm-form-grid-2">
                  <div className="pf-form-field">
                    <label htmlFor="fm-vis-city" className="pf-label">Intended city</label>
                    <input
                      id="fm-vis-city"
                      type="text"
                      className="pf-input"
                      placeholder={myProfile?.effectiveCity || 'e.g. Bengaluru'}
                      value={overrideCity}
                      onChange={(e) => setOverrideCity(e.target.value)}
                    />
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-vis-locs" className="pf-label">Preferred localities (comma-separated)</label>
                    <input
                      id="fm-vis-locs"
                      type="text"
                      className="pf-input"
                      placeholder={(myProfile?.effectiveLocalities || []).join(', ') || 'e.g. Indiranagar, BTM Layout'}
                      value={overrideLocalitiesText}
                      onChange={(e) => setOverrideLocalitiesText(e.target.value)}
                    />
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-vis-min" className="pf-label">Min budget (₹)</label>
                    <input
                      id="fm-vis-min"
                      type="number"
                      min={0}
                      className="pf-input"
                      placeholder={myProfile?.effectiveMinBudget ? String(myProfile.effectiveMinBudget) : 'Any'}
                      value={overrideMinBudget}
                      onChange={(e) => setOverrideMinBudget(e.target.value)}
                    />
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-vis-max" className="pf-label">{intent === 'HAS_FLAT' ? 'Monthly rent (₹)' : 'Max budget (₹)'}</label>
                    <input
                      id="fm-vis-max"
                      type="number"
                      min={0}
                      className="pf-input"
                      placeholder={myProfile?.effectiveMaxBudget ? String(myProfile.effectiveMaxBudget) : 'Any'}
                      value={overrideMaxBudget}
                      onChange={(e) => setOverrideMaxBudget(e.target.value)}
                    />
                  </div>
                </div>
                <div className="fm-movein-row">
                  <label className="lsw-inline-check">
                    <input
                      type="checkbox"
                      checked={overrideFlexibleMove}
                      onChange={(e) => setOverrideFlexibleMove(e.target.checked)}
                    />
                    <span>Flexible move-in</span>
                  </label>
                  {!overrideFlexibleMove && (
                    <input
                      type="date"
                      className="pf-input"
                      style={{ maxWidth: 190 }}
                      value={overrideMoveInDate}
                      aria-label="Target move-in date"
                      onChange={(e) => setOverrideMoveInDate(e.target.value)}
                    />
                  )}
                </div>
                <div className="pf-form-field">
                  <label htmlFor="fm-vis-bio" className="pf-label">Short intro for flatmates</label>
                  <textarea
                    id="fm-vis-bio"
                    rows={2}
                    maxLength={300}
                    className="pf-input"
                    style={{ height: 'auto', padding: '10px 12px', resize: 'vertical' }}
                    placeholder={myProfile?.effectiveBio || 'Reuses your profile bio unless overridden here.'}
                    value={overrideBio}
                    onChange={(e) => setOverrideBio(e.target.value)}
                  />
                </div>
              </section>

              {/* Public visibility toggle + lifestyle field sharing */}
              <section className="fm-sec">
                <label className={`fm-vis-toggle-card ${visibility === 'VISIBLE' ? 'is-visible' : ''}`}>
                  <div className="fm-vis-toggle-card__left">
                    {visibility === 'VISIBLE' ? <Eye size={18} /> : <EyeOff size={18} />}
                    <div>
                      <strong>Visible to potential flatmates</strong>
                      <small>
                        {visibility === 'VISIBLE'
                          ? 'Eligible members can discover you and send requests.'
                          : 'Your profile is hidden from discovery and new requests.'}
                      </small>
                    </div>
                  </div>
                  <input
                    type="checkbox"
                    checked={visibility === 'VISIBLE'}
                    onChange={(e) => setVisibility(e.target.checked ? 'VISIBLE' : 'HIDDEN')}
                  />
                </label>

                <SharedInformationEditor
                  flags={flags}
                  disabled={saving}
                  showMetaGroups={false}
                  compact
                  onToggleFlag={(key, checked) => setFlags((prev) => ({ ...prev, [key]: checked }))}
                />
              </section>

              {/* Compact live preview */}
              <section className="fm-sec">
                <h3 className="fm-sec__label">Preview of what others see</h3>
                <div className="fm-preview-card">
                  <FlatmateAvatar src={myProfile?.avatarUrl} name={myProfile?.displayName} size={48} />
                  <div className="fm-preview-card__body">
                    <div className="fm-preview-card__top">
                      <strong>{myProfile?.displayName || 'Your Name'}</strong>
                      <span className="fm-intent-badge">{formatIntentLabel(intent)}</span>
                    </div>
                    <small>
                      {[formatOccupationLabel(myProfile?.occupation), [previewLocs[0], previewCity].filter(Boolean).join(', ')]
                        .filter(Boolean)
                        .join(' · ') || 'General city'}
                    </small>
                    <small>{intent === 'HAS_FLAT' ? 'Rent' : 'Budget'}: {previewBudget}</small>
                  </div>
                </div>
                <p className="fm-privacy-note">
                  <Lock size={13} strokeWidth={2} aria-hidden="true" />
                  <span>Your email, phone number and exact address remain private.</span>
                </p>
              </section>
            </div>

            <footer className="fm-modal-foot fm-modal-foot--between">
              <button
                type="button"
                className="fm-link-btn"
                onClick={() => {
                  onClose();
                  navigate('/profile?tab=lifestyle');
                }}
              >
                Edit profile
              </button>
              <div className="fm-modal-foot__right">
                <button type="button" className="fm-btn-outline-sm" disabled={saving} onClick={onClose}>
                  Cancel
                </button>
                <button type="button" className="fm-connect-btn" disabled={saving} onClick={handleSave}>
                  {saving ? 'Saving…' : 'Save changes'}
                </button>
              </div>
            </footer>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}
