import { useState } from 'react';
import { Building2, Check, Home, LayoutDashboard, Users } from 'lucide-react';
import { PURPOSE_OPTIONS } from '../../preferences/constants/profileOptions';

const PURPOSE_ICONS = {
  FIND_FLAT: Home,
  FIND_FLATMATE: Users,
  LIST_FLAT: Building2,
  MANAGE_FLAT: LayoutDashboard,
};

export function PurposeSelectionStep({
  initialPurposes = [],
  onSave,
  onBack,
  onCancel,
  submitLabel,
  isEmbedded = false,
}) {
  const [selected, setSelected] = useState(initialPurposes);
  const [error, setError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const togglePurpose = (value) => {
    setError('');
    setSelected((prev) =>
      prev.includes(value) ? prev.filter((item) => item !== value) : [...prev, value]
    );
  };

  const requiresDiscovery =
    selected.includes('FIND_FLAT') || selected.includes('FIND_FLATMATE');

  const computedLabel =
    submitLabel || (requiresDiscovery ? 'Continue' : 'Finish Setup');

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (selected.length === 0) {
      setError('Please select at least one option to continue.');
      return;
    }

    setError('');
    setIsSubmitting(true);
    try {
      await onSave(selected);
    } catch (err) {
      setError(err.message || 'Could not save your selections.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} noValidate>
      {!isEmbedded && (
        <header className="ob-step-header">
          <p className="ob-eyebrow">STEP 2 · YOUR GOALS</p>
          <h1 className="ob-heading">
            What brings you to <em>FlatSync?</em>
          </h1>
          <p className="ob-desc">
            Choose one or more options that describe what you need. You can update these anytime.
          </p>
        </header>
      )}

      {error && <div className="auth-alert auth-alert--error" role="alert">{error}</div>}

      <div className="purpose-grid" role="group" aria-label="Select one or more FlatSync purposes">
        {PURPOSE_OPTIONS.map((option) => {
          const Icon = PURPOSE_ICONS[option.value] || Home;
          const isSelected = selected.includes(option.value);
          return (
            <button
              key={option.value}
              type="button"
              aria-pressed={isSelected}
              onClick={() => togglePurpose(option.value)}
              className={`purpose-card ${isSelected ? 'is-selected' : ''}`}
            >
              <span className="purpose-card__check" aria-hidden="true">
                <Check size={14} strokeWidth={3} />
              </span>
              <span className="purpose-card__icon" aria-hidden="true">
                <Icon size={20} strokeWidth={1.9} />
              </span>
              <span className="purpose-card__title">{option.title}</span>
              <span className="purpose-card__desc">{option.description}</span>
            </button>
          );
        })}
      </div>

      <div className="ob-actions">
        <div>
          {onBack && (
            <button type="button" className="fs-btn fs-btn--outline" onClick={onBack}>
              Previous
            </button>
          )}
          {onCancel && !onBack && (
            <button type="button" className="fs-btn fs-btn--outline" onClick={onCancel}>
              Cancel
            </button>
          )}
        </div>
        <div className="ob-actions__right">
          <button type="submit" className="fs-btn fs-btn--navy" disabled={isSubmitting}>
            {isSubmitting ? 'Saving…' : computedLabel}
          </button>
        </div>
      </div>
    </form>
  );
}
