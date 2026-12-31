import { useMemo, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { SlidersHorizontal, Sparkles, Slash } from 'lucide-react';
import { useAppProfile } from '../../../context/AppProfileContext';
import { preferenceService } from '../../preferences/services/preferenceService';
import { MOTION_EASE } from '../../../animations/motionConfig';
import {
  buildSuggestionsFromProfile,
  ProfilePreferenceSuggestions,
} from './ProfilePreferenceSuggestions';

const EDITOR_FIELDS = [
  {
    key: 'foodPreference',
    label: 'Food preference',
    entireFlat: false,
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'VEGETARIAN', label: 'Vegetarian' },
      { value: 'NON_VEGETARIAN', label: 'Non-vegetarian' },
      { value: 'VEGAN', label: 'Vegan' },
      { value: 'EGGETARIAN', label: 'Eggetarian' },
    ],
  },
  {
    key: 'smokingPolicy',
    label: 'Smoking policy',
    entireFlat: true,
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'ALLOWED', label: 'Allowed' },
      { value: 'NOT_ALLOWED', label: 'Not allowed' },
      { value: 'DESIGNATED_AREAS', label: 'Designated areas only' },
    ],
  },
  {
    key: 'drinkingPolicy',
    label: 'Drinking policy',
    entireFlat: true,
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'ALLOWED', label: 'Allowed' },
      { value: 'NOT_ALLOWED', label: 'Not allowed' },
    ],
  },
  {
    key: 'petPolicy',
    label: 'Pets',
    entireFlat: true,
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'ALLOWED', label: 'Allowed' },
      { value: 'NOT_ALLOWED', label: 'Not allowed' },
      { value: 'DISCUSS_FIRST', label: 'Discuss first' },
    ],
  },
  {
    key: 'guestPolicy',
    label: 'Guests',
    entireFlat: true,
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'ALLOWED', label: 'Allowed' },
      { value: 'PRIOR_NOTICE', label: 'Prior notice required' },
      { value: 'RESTRICTED', label: 'Restricted' },
    ],
  },
  {
    key: 'cleanlinessPreference',
    label: 'Cleanliness',
    entireFlat: false,
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'RELAXED', label: 'Relaxed' },
      { value: 'MODERATE', label: 'Moderate' },
      { value: 'VERY_CLEAN', label: 'Very clean' },
    ],
  },
  {
    key: 'sleepSchedule',
    label: 'Sleep schedule',
    entireFlat: false,
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'EARLY_BIRD', label: 'Early bird' },
      { value: 'NIGHT_OWL', label: 'Night owl' },
      { value: 'FLEXIBLE', label: 'Flexible' },
    ],
  },
  {
    key: 'occupationPreference',
    label: 'Preferred occupation',
    entireFlat: false,
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'STUDENT', label: 'Student' },
      { value: 'WORKING_PROFESSIONAL', label: 'Working professional' },
      { value: 'OTHER', label: 'Other' },
    ],
  },
];

function hasAnyPreferenceSet(prefs = {}) {
  return Object.entries(prefs).some(([key, val]) => key !== 'version' && val && val !== 'NO_PREFERENCE');
}

export function LivingPreferences({ listingType, data = {}, onChange }) {
  const { profile } = useAppProfile();
  const [mode, setMode] = useState(null); // null | 'profile' | 'custom' | 'none'
  const [profileLoading, setProfileLoading] = useState(false);
  const [profileError, setProfileError] = useState('');
  const [suggestions, setSuggestions] = useState({});
  const [appliedBanner, setAppliedBanner] = useState('');
  const [confirmClear, setConfirmClear] = useState(false);

  const isEntireFlat = listingType === 'ENTIRE_FLAT';
  const visibleFields = useMemo(
    () => (isEntireFlat ? EDITOR_FIELDS.filter((f) => f.entireFlat) : EDITOR_FIELDS),
    [isEntireFlat]
  );

  const hasSavedPrefs = hasAnyPreferenceSet(data);

  const handleSelectProfile = async () => {
    setMode('profile');
    setAppliedBanner('');
    setConfirmClear(false);
    setProfileError('');

    const cached = profile?.lifestylePreferences;
    if (cached) {
      setSuggestions(buildSuggestionsFromProfile(cached, listingType));
      return;
    }

    setProfileLoading(true);
    try {
      const fresh = await preferenceService.getLifestyle();
      setSuggestions(buildSuggestionsFromProfile(fresh, listingType));
    } catch {
      setProfileError('Could not load your lifestyle preferences right now.');
    } finally {
      setProfileLoading(false);
    }
  };

  const handleSelectCustom = () => {
    setMode('custom');
    setAppliedBanner('');
    setConfirmClear(false);
  };

  const handleSelectNone = () => {
    setAppliedBanner('');
    if (hasSavedPrefs) {
      setMode('none');
      setConfirmClear(true);
    } else {
      setMode('none');
      setConfirmClear(false);
    }
  };

  const handleConfirmClear = () => {
    onChange({
      occupationPreference: null,
      foodPreference: null,
      smokingPolicy: null,
      drinkingPolicy: null,
      petPolicy: null,
      guestPolicy: null,
      cleanlinessPreference: null,
      sleepSchedule: null,
      houseRules: null,
    });
    setConfirmClear(false);
    setAppliedBanner('Listing preferences cleared. Your profile was not changed.');
  };

  const handleApplySuggestions = () => {
    onChange({ ...suggestions });
    setAppliedBanner('Preferences applied to this listing. Your profile remains unchanged.');
    setMode('custom');
  };

  const handleEditSuggestions = () => {
    onChange({ ...suggestions });
    setAppliedBanner('');
    setMode('custom');
  };

  return (
    <div className="lsw-prefs-wrap">
      <div>
        <h3 className="lsw-subhead">Living preferences</h3>
        <p className="lsw-subdesc">Help people understand what living here is like.</p>
      </div>

      <div className="lsw-pref-modes" role="group" aria-label="Living preference mode">
        <button
          type="button"
          className={`lsw-pref-mode ${mode === 'profile' ? 'is-selected' : ''}`}
          aria-pressed={mode === 'profile'}
          onClick={handleSelectProfile}
        >
          <Sparkles size={15} strokeWidth={1.9} aria-hidden="true" />
          <span>Use my profile</span>
        </button>

        <button
          type="button"
          className={`lsw-pref-mode ${mode === 'custom' ? 'is-selected' : ''}`}
          aria-pressed={mode === 'custom'}
          onClick={handleSelectCustom}
        >
          <SlidersHorizontal size={15} strokeWidth={1.9} aria-hidden="true" />
          <span>Customize preferences</span>
        </button>

        <button
          type="button"
          className={`lsw-pref-mode ${mode === 'none' ? 'is-selected' : ''}`}
          aria-pressed={mode === 'none'}
          onClick={handleSelectNone}
        >
          <Slash size={15} strokeWidth={1.9} aria-hidden="true" />
          <span>No preferences</span>
        </button>
      </div>

      {appliedBanner && (
        <div className="pf-notice-banner pf-notice-banner--success" role="status">
          {appliedBanner}
        </div>
      )}

      <AnimatePresence mode="wait" initial={false}>
        {mode === 'profile' && (
          <motion.div
            key="profile"
            initial={{ opacity: 0, y: 6 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -4 }}
            transition={{ duration: 0.2, ease: MOTION_EASE }}
          >
            <ProfilePreferenceSuggestions
              suggestions={suggestions}
              isLoading={profileLoading}
              error={profileError}
              onEdit={handleEditSuggestions}
              onApply={handleApplySuggestions}
            />
          </motion.div>
        )}

        {mode === 'custom' && (
          <motion.div
            key="custom"
            initial={{ opacity: 0, y: 6 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -4 }}
            transition={{ duration: 0.2, ease: MOTION_EASE }}
            className="lsw-pref-editor"
          >
            <div className="lsw-grid-2">
              {visibleFields.map((field) => (
                <div key={field.key} className="pf-form-field">
                  <label htmlFor={`lsw-pref-${field.key}`} className="pf-label">
                    {field.label}
                  </label>
                  <select
                    id={`lsw-pref-${field.key}`}
                    className="pf-select"
                    value={data[field.key] || 'NO_PREFERENCE'}
                    onChange={(e) => {
                      const val = e.target.value === 'NO_PREFERENCE' ? null : e.target.value;
                      onChange({ [field.key]: val });
                    }}
                  >
                    {field.options.map((opt) => (
                      <option key={opt.value} value={opt.value}>
                        {opt.label}
                      </option>
                    ))}
                  </select>
                </div>
              ))}
            </div>

            <div className="pf-form-field" style={{ marginTop: 14 }}>
              <label htmlFor="lsw-house-rules" className="pf-label">
                House rules <span className="pf-label__opt">(Optional)</span>
              </label>
              <textarea
                id="lsw-house-rules"
                rows={3}
                maxLength={1000}
                placeholder="Quiet hours, shared cleaning, or anything helpful before moving in."
                className="pf-textarea"
                value={data.houseRules || ''}
                onChange={(e) => onChange({ houseRules: e.target.value })}
              />
              <div className="pf-field-hint">
                <span>Saved only for this listing.</span>
                <span>{(data.houseRules || '').length}/1000</span>
              </div>
            </div>
          </motion.div>
        )}

        {mode === 'none' && confirmClear && (
          <motion.div
            key="none-confirm"
            initial={{ opacity: 0, y: 6 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -4 }}
            transition={{ duration: 0.2, ease: MOTION_EASE }}
            className="lsw-suggest-box"
          >
            <p className="lsw-muted">
              Selecting <strong>No preferences</strong> will clear the preferences saved on this listing. Your profile will not be modified.
            </p>
            <div className="lsw-suggest-box__actions">
              <button type="button" className="lsw-link-btn" onClick={() => setMode(null)}>
                Keep saved preferences
              </button>
              <button
                type="button"
                className="lsw-btn-danger-ghost"
                onClick={handleConfirmClear}
              >
                Clear listing preferences
              </button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {mode === null && hasSavedPrefs && (
        <div className="lsw-saved-prefs-note">
          <span>Preferences saved on this listing.</span>
          <button type="button" className="lsw-link-btn" onClick={handleSelectCustom}>
            Edit
          </button>
        </div>
      )}
    </div>
  );
}
