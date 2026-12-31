import { Lock } from 'lucide-react';

export const LIFESTYLE_SHARE_FLAGS = [
  { key: 'showFoodPreference', label: 'Food preferences' },
  { key: 'showSmoking', label: 'Smoking habits' },
  { key: 'showDrinking', label: 'Drinking habits' },
  { key: 'showCleanliness', label: 'Cleanliness' },
  { key: 'showSleepSchedule', label: 'Sleep schedule' },
  { key: 'showPetPreference', label: 'Pets' },
  { key: 'showWorkingMode', label: 'Work mode' },
  { key: 'showGuestFrequency', label: 'Guest frequency' },
  { key: 'showPersonality', label: 'Personality' },
];

const ALWAYS_PUBLIC_FIELDS = [
  'Display name',
  'Profile photograph (or initials)',
  'Preferred city',
  'Flatmate intention',
];

const OPTIONAL_PROFILE_FIELDS = [
  'Occupation',
  'About me',
  'Preferred localities',
  'Budget range',
  'Move-in preferences',
];

const NEVER_SHARED_FIELDS = [
  'Email address',
  'Mobile number',
  'Exact date of birth',
  'Exact residential address',
  'Password & authentication credentials',
];

/**
 * Reusable shared-information permission editor backed by the 9 real
 * FlatmateDiscoveryProfile share_* columns (including V11 share_personality).
 */
export function SharedInformationEditor({
  flags = {},
  disabled = false,
  onToggleFlag,
  showMetaGroups = true,
  compact = false,
}) {
  return (
    <div className={`fm-share-editor ${compact ? 'is-compact' : ''}`}>
      {showMetaGroups && (
        <div className="fm-share-meta-grid">
          <div className="fm-share-meta-box">
            <span className="fm-share-meta-box__label">Required for discovery</span>
            <div className="fm-share-meta-chips">
              {ALWAYS_PUBLIC_FIELDS.map((item) => (
                <span key={item} className="fm-meta-chip fm-meta-chip--req">{item}</span>
              ))}
            </div>
          </div>
          <div className="fm-share-meta-box">
            <span className="fm-share-meta-box__label">Included when set on your profile</span>
            <div className="fm-share-meta-chips">
              {OPTIONAL_PROFILE_FIELDS.map((item) => (
                <span key={item} className="fm-meta-chip">{item}</span>
              ))}
            </div>
          </div>
        </div>
      )}

      <div className="fm-share-toggle-block">
        <span className="fm-share-meta-box__label">Lifestyle preferences (choose what to share)</span>
        <div className="fm-share-grid">
          {LIFESTYLE_SHARE_FLAGS.map((item) => {
            const checked = flags[item.key] !== false;
            return (
              <label key={item.key} className={`fm-share-chip ${checked ? 'is-on' : ''} ${disabled ? 'is-disabled' : ''}`}>
                <input
                  type="checkbox"
                  checked={checked}
                  disabled={disabled}
                  onChange={(e) => onToggleFlag?.(item.key, e.target.checked)}
                />
                <span>{item.label}</span>
              </label>
            );
          })}
        </div>
      </div>

      <p className="fm-privacy-note fm-privacy-note--box">
        <Lock size={14} strokeWidth={2} aria-hidden="true" />
        <span>
          <strong>Always private:</strong> {NEVER_SHARED_FIELDS.join(', ')}.
        </span>
      </p>
    </div>
  );
}
