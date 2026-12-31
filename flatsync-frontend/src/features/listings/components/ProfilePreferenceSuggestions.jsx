import { Button } from '../../../components/ui/Button';
import { findOptionLabel, LISTING_PREF_FIELDS } from '../constants/listingOptions';

/**
 * Maps authenticated user's personal lifestyle preferences into transparent
 * SUGGESTIONS only — never silently imposing personal habits as household rules.
 * Ambiguous values (e.g., OCCASIONALLY) are intentionally left unset ("No preference").
 */
export function buildSuggestionsFromProfile(life, listingType) {
  if (!life) return {};
  const suggested = {};
  const isEntireFlat = listingType === 'ENTIRE_FLAT';

  if (!isEntireFlat && life.foodPreference && life.foodPreference !== 'OTHER') {
    suggested.foodPreference = life.foodPreference;
  }
  if (life.smoking === 'NO') {
    suggested.smokingPolicy = 'NOT_ALLOWED';
  } else if (life.smoking === 'YES') {
    suggested.smokingPolicy = 'ALLOWED';
  }
  if (life.drinking === 'NO') {
    suggested.drinkingPolicy = 'NOT_ALLOWED';
  } else if (life.drinking === 'YES') {
    suggested.drinkingPolicy = 'ALLOWED';
  }
  if (life.petPreference === 'PET_FRIENDLY') {
    suggested.petPolicy = 'ALLOWED';
  } else if (life.petPreference === 'NOT_COMFORTABLE') {
    suggested.petPolicy = 'NOT_ALLOWED';
  }
  if (!isEntireFlat && life.cleanliness) {
    suggested.cleanlinessPreference = life.cleanliness;
  }
  if (!isEntireFlat && life.sleepSchedule) {
    suggested.sleepSchedule = life.sleepSchedule;
  }
  if (life.guestFrequency === 'RARELY') {
    suggested.guestPolicy = 'PRIOR_NOTICE';
  } else if (life.guestFrequency === 'FREQUENTLY') {
    suggested.guestPolicy = 'ALLOWED';
  }

  return suggested;
}

const PREF_KEYS_ORDER = [
  'foodPreference',
  'smokingPolicy',
  'drinkingPolicy',
  'petPolicy',
  'cleanlinessPreference',
  'sleepSchedule',
  'guestPolicy',
];

const SHORT_LABELS = {
  foodPreference: 'Food',
  smokingPolicy: 'Smoking',
  drinkingPolicy: 'Drinking',
  petPolicy: 'Pets',
  cleanlinessPreference: 'Cleanliness',
  sleepSchedule: 'Sleep schedule',
  guestPolicy: 'Guests',
};

export function ProfilePreferenceSuggestions({
  suggestions = {},
  isLoading = false,
  error = '',
  onEdit,
  onApply,
}) {
  const entries = PREF_KEYS_ORDER.filter((key) => Boolean(suggestions[key])).map((key) => {
    const field = LISTING_PREF_FIELDS.find((f) => f.key === key);
    return {
      key,
      label: SHORT_LABELS[key] || field?.label || key,
      valueLabel: field ? findOptionLabel(field.options, suggestions[key]) : suggestions[key],
    };
  });

  if (isLoading) {
    return (
      <div className="lsw-suggest-box">
        <p className="lsw-muted">Checking your lifestyle profile…</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="lsw-suggest-box">
        <p className="pf-field-error">{error}</p>
        <div className="lsw-suggest-box__actions">
          <Button variant="secondary" size="sm" onClick={onEdit}>
            Customize instead
          </Button>
        </div>
      </div>
    );
  }

  if (entries.length === 0) {
    return (
      <div className="lsw-suggest-box">
        <p className="lsw-muted">
          No clear household policy suggestions were found in your profile yet. You can customize preferences or skip this step.
        </p>
        <div className="lsw-suggest-box__actions">
          <Button variant="secondary" size="sm" onClick={onEdit}>
            Customize preferences
          </Button>
        </div>
      </div>
    );
  }

  return (
    <div className="lsw-suggest-box">
      <p className="lsw-suggest-box__note">
        Suggested from your lifestyle profile. Review before applying — these save only to this listing and will not change your profile.
      </p>

      <dl className="lsw-suggest-list">
        {entries.map((item) => (
          <div key={item.key} className="lsw-suggest-row">
            <dt>{item.label}</dt>
            <dd>{item.valueLabel}</dd>
          </div>
        ))}
      </dl>

      <div className="lsw-suggest-box__actions">
        <Button variant="secondary" size="sm" onClick={onEdit}>
          Edit preferences
        </Button>
        <Button variant="primary" size="sm" onClick={onApply}>
          Apply preferences
        </Button>
      </div>
    </div>
  );
}
