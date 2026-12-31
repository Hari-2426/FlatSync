import { useState } from 'react';
import { LIFESTYLE_FIELDS } from '../../preferences/constants/profileOptions';

export function LifestyleStep({
  initialData,
  onSave,
  onSkip,
  onBack,
  onCancel,
  submitLabel = 'Save and Continue',
  isEmbedded = false,
}) {
  const [form, setForm] = useState({
    foodPreference: initialData?.foodPreference || null,
    smoking: initialData?.smoking || null,
    drinking: initialData?.drinking || null,
    sleepSchedule: initialData?.sleepSchedule || null,
    cleanliness: initialData?.cleanliness || null,
    petPreference: initialData?.petPreference || null,
    guestFrequency: initialData?.guestFrequency || null,
    workingMode: initialData?.workingMode || null,
    personality: initialData?.personality || null,
  });
  const [error, setError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const toggleOption = (key, value) => {
    setForm((prev) => ({
      ...prev,
      [key]: prev[key] === value ? null : value,
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');
    setIsSubmitting(true);
    try {
      await onSave(form);
    } catch (err) {
      setError(err.message || 'Could not save lifestyle preferences.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} noValidate>
      {!isEmbedded && (
        <header className="ob-step-header">
          <p className="ob-eyebrow">STEP 3 · LIFESTYLE PREFERENCES</p>
          <h1 className="ob-heading">
            What&apos;s your <em>living style?</em>
          </h1>
          <p className="ob-desc">
            Help us understand your everyday habits to find more compatible flatmates. All fields are optional.
          </p>
        </header>
      )}

      {error && <div className="auth-alert auth-alert--error">{error}</div>}

      <div className="pref-sections">
        {LIFESTYLE_FIELDS.map((field) => (
          <div key={field.key}>
            <p className="pref-group__label">{field.label}</p>
            <div className="chip-group" role="group" aria-label={field.label}>
              {field.options.map((opt) => {
                const isSelected = form[field.key] === opt.value;
                return (
                  <button
                    key={opt.value}
                    type="button"
                    aria-pressed={isSelected}
                    className={`chip-btn ${isSelected ? 'is-selected' : ''}`}
                    onClick={() => toggleOption(field.key, opt.value)}
                  >
                    {opt.label}
                  </button>
                );
              })}
            </div>
          </div>
        ))}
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
          {onSkip && (
            <button type="button" className="ob-skip-btn" onClick={onSkip} disabled={isSubmitting}>
              Skip for now
            </button>
          )}
          <button type="submit" className="fs-btn fs-btn--navy" disabled={isSubmitting}>
            {isSubmitting ? 'Saving…' : submitLabel}
          </button>
        </div>
      </div>
    </form>
  );
}
