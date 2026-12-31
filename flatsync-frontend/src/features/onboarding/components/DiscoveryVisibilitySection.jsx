import { Lock } from 'lucide-react';
import { VisibilitySelectionCards } from '../../flatmate/components/VisibilitySelectionCards';
import { FlatmateIntentSelector } from '../../flatmate/components/FlatmateIntentSelector';
import { formatIntentLabel } from '../../flatmate/utils/flatmateFormatters';
import '../../flatmate/styles/flatmate.css';
import '../../flatmate/styles/flatmateProfile.css';

/**
 * Embedded inside Onboarding Step 4 (LocationBudgetStep) when FIND_FLATMATE is selected.
 * Does NOT add an extra onboarding step.
 * Never auto-enables public visibility without an explicit user choice.
 */
export function DiscoveryVisibilitySection({
  visibilityChoice,
  onVisibilityChange,
  intent,
  onIntentChange,
  error = '',
  previewCity = '',
  previewBudgetLabel = '',
  displayName = '',
  occupation = '',
  localities = [],
}) {
  return (
    <section className="ob-vis-section" aria-label="Flatmate discovery visibility">
      <div className="ob-vis-section__head">
        <h2 className="ob-vis-section__title">Would you like other flatmates to discover you?</h2>
        <p className="ob-vis-section__desc">
          Make your profile visible to people looking for a compatible flatmate. You can change this anytime.
        </p>
      </div>

      <VisibilitySelectionCards
        value={visibilityChoice}
        onChange={onVisibilityChange}
      />

      {error && (
        <p className="ob-error" role="alert" style={{ marginTop: 8 }}>
          {error}
        </p>
      )}

      {visibilityChoice === 'VISIBLE' && (
        <div className="ob-vis-intent-block">
          <p className="pref-group__label">What are you looking for?</p>
          <FlatmateIntentSelector value={intent} onChange={onIntentChange} />

          <div className="ob-vis-summary" aria-label="Summary of information that will be shared">
            <p className="ob-vis-summary__label">Will be shared after you finish setup</p>
            <p className="ob-vis-summary__line">
              <strong>{displayName || 'Your name'}</strong>
              {occupation ? ` · ${occupation.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase())}` : ''}
              {' · '}
              {formatIntentLabel(intent)}
            </p>
            <p className="ob-vis-summary__line">
              {previewCity || 'Add a preferred city above'}
              {localities.length > 0 ? ` (${localities.slice(0, 2).join(', ')})` : ''}
              {previewBudgetLabel ? ` · ${previewBudgetLabel}` : ''}
            </p>
            <p className="fm-privacy-note" style={{ marginTop: 6 }}>
              <Lock size={12.5} strokeWidth={2} aria-hidden="true" />
              <span>Your email, mobile number, exact date of birth and address remain private.</span>
            </p>
          </div>
        </div>
      )}
    </section>
  );
}
