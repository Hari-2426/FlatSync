import { useState } from 'react';
import { Plus, X } from 'lucide-react';
import {
  formatINR,
  FURNISHING_OPTIONS,
  INDIAN_CITIES,
  ROOM_SHARING_OPTIONS,
} from '../../preferences/constants/profileOptions';
import { validateDiscoveryPreferences } from '../../profile/validators/profileValidators';
import { DiscoveryVisibilitySection } from './DiscoveryVisibilitySection';

export function LocationBudgetStep({
  initialData,
  onSave,
  onSkip,
  onBack,
  onCancel,
  submitLabel = 'Finish Setup',
  isEmbedded = false,
  showFlatmateVisibility = false,
  visibilityChoice = null,
  onVisibilityChoiceChange,
  flatmateIntent = 'NEEDS_ROOM',
  onFlatmateIntentChange,
  displayName = '',
  occupation = '',
}) {
  const [form, setForm] = useState({
    preferredCity: initialData?.preferredCity || '',
    preferredLocalities: initialData?.preferredLocalities || [],
    minimumBudget: initialData?.minimumBudget ?? '',
    maximumBudget: initialData?.maximumBudget ?? '',
    moveInDate: initialData?.moveInDate || '',
    flexibleMoveIn: Boolean(initialData?.flexibleMoveIn),
    roomSharingPreference: initialData?.roomSharingPreference || null,
    furnishingPreference: initialData?.furnishingPreference || null,
  });
  const [localityDraft, setLocalityDraft] = useState('');
  const [errors, setErrors] = useState({});
  const [visibilityError, setVisibilityError] = useState('');
  const [formError, setFormError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const todayStr = new Date().toISOString().split('T')[0];

  const addLocality = () => {
    const cleaned = localityDraft.trim().replace(/\s{2,}/g, ' ');
    if (!cleaned) return;
    const exists = form.preferredLocalities.some(
      (item) => item.toLowerCase() === cleaned.toLowerCase()
    );
    if (!exists && form.preferredLocalities.length < 15) {
      setForm((prev) => ({
        ...prev,
        preferredLocalities: [...prev.preferredLocalities, cleaned],
      }));
    }
    setLocalityDraft('');
  };

  const removeLocality = (name) => {
    setForm((prev) => ({
      ...prev,
      preferredLocalities: prev.preferredLocalities.filter((item) => item !== name),
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    const validationErrors = validateDiscoveryPreferences(form);
    let visErr = '';

    if (showFlatmateVisibility && !isEmbedded) {
      if (!visibilityChoice) {
        visErr = 'Please choose whether you would like to be visible or browse privately.';
      } else if (visibilityChoice === 'VISIBLE' && !form.preferredCity.trim()) {
        validationErrors.preferredCity = 'Preferred city is required to make your flatmate profile visible.';
      }
    }

    if (Object.keys(validationErrors).length > 0 || visErr) {
      setErrors(validationErrors);
      setVisibilityError(visErr);
      return;
    }

    setErrors({});
    setVisibilityError('');
    setFormError('');
    setIsSubmitting(true);

    try {
      await onSave({
        preferredCity: form.preferredCity.trim() || null,
        preferredLocalities: form.preferredLocalities,
        minimumBudget: form.minimumBudget === '' ? null : Number(form.minimumBudget),
        maximumBudget: form.maximumBudget === '' ? null : Number(form.maximumBudget),
        moveInDate: form.flexibleMoveIn || !form.moveInDate ? null : form.moveInDate,
        flexibleMoveIn: form.flexibleMoveIn,
        roomSharingPreference: form.roomSharingPreference,
        furnishingPreference: form.furnishingPreference,
      });
    } catch (err) {
      setFormError(err.message || 'Could not save location and budget preferences.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} noValidate>
      {!isEmbedded && (
        <header className="ob-step-header">
          <p className="ob-eyebrow">STEP 4 · LOCATION &amp; BUDGET</p>
          <h1 className="ob-heading">
            Where would you <em>like to live?</em>
          </h1>
          <p className="ob-desc">
            Add your preferred neighbourhoods and monthly budget range. You can refine this anytime.
          </p>
        </header>
      )}

      {formError && <div className="auth-alert auth-alert--error">{formError}</div>}

      <div className="ob-form-grid">
        <div className="ob-field ob-field--full">
          <label htmlFor="dp-city" className="ob-label">Preferred City</label>
          <input
            id="dp-city"
            list="flatsync-pref-cities"
            type="text"
            className={`ob-input ${errors.preferredCity ? 'has-error' : ''}`}
            value={form.preferredCity}
            onChange={(e) => {
              setForm((prev) => ({ ...prev, preferredCity: e.target.value }));
              if (errors.preferredCity) setErrors((prev) => ({ ...prev, preferredCity: '' }));
            }}
            placeholder="e.g. Hyderabad"
          />
          <datalist id="flatsync-pref-cities">
            {INDIAN_CITIES.map((c) => <option key={c} value={c} />)}
          </datalist>
          {errors.preferredCity && <span className="ob-error">{errors.preferredCity}</span>}
        </div>

        <div className="ob-field ob-field--full">
          <label htmlFor="dp-locality" className="ob-label">Preferred Localities</label>
          <div className="locality-input-row">
            <input
              id="dp-locality"
              type="text"
              className="ob-input"
              value={localityDraft}
              onChange={(e) => setLocalityDraft(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter') {
                  e.preventDefault();
                  addLocality();
                }
              }}
              placeholder="e.g. Madhapur, Kondapur, Gachibowli"
            />
            <button type="button" className="fs-btn fs-btn--outline" onClick={addLocality}>
              <Plus size={15} />
              <span>Add</span>
            </button>
          </div>
          {form.preferredLocalities.length > 0 && (
            <div className="locality-chips">
              {form.preferredLocalities.map((loc) => (
                <span key={loc} className="locality-chip">
                  <span>{loc}</span>
                  <button
                    type="button"
                    aria-label={`Remove ${loc}`}
                    onClick={() => removeLocality(loc)}
                  >
                    <X size={13} />
                  </button>
                </span>
              ))}
            </div>
          )}
        </div>

        <div className="ob-field">
          <label htmlFor="dp-min" className="ob-label">Minimum Monthly Budget</label>
          <div className="budget-input-wrap">
            <span className="budget-prefix">₹</span>
            <input
              id="dp-min"
              type="number"
              min="0"
              step="500"
              className={`ob-input ${errors.minimumBudget ? 'has-error' : ''}`}
              value={form.minimumBudget}
              onChange={(e) => {
                setForm((prev) => ({ ...prev, minimumBudget: e.target.value }));
                if (errors.minimumBudget) setErrors((prev) => ({ ...prev, minimumBudget: '' }));
              }}
              placeholder="10000"
            />
          </div>
          {form.minimumBudget !== '' && <span className="budget-hint">{formatINR(form.minimumBudget)} / month</span>}
          {errors.minimumBudget && <span className="ob-error">{errors.minimumBudget}</span>}
        </div>

        <div className="ob-field">
          <label htmlFor="dp-max" className="ob-label">Maximum Monthly Budget</label>
          <div className="budget-input-wrap">
            <span className="budget-prefix">₹</span>
            <input
              id="dp-max"
              type="number"
              min="0"
              step="500"
              className={`ob-input ${errors.maximumBudget ? 'has-error' : ''}`}
              value={form.maximumBudget}
              onChange={(e) => {
                setForm((prev) => ({ ...prev, maximumBudget: e.target.value }));
                if (errors.maximumBudget) setErrors((prev) => ({ ...prev, maximumBudget: '' }));
              }}
              placeholder="20000"
            />
          </div>
          {form.maximumBudget !== '' && <span className="budget-hint">{formatINR(form.maximumBudget)} / month</span>}
          {errors.maximumBudget && <span className="ob-error">{errors.maximumBudget}</span>}
        </div>

        <div className="ob-field ob-field--full">
          <label htmlFor="dp-movein" className="ob-label">Preferred Move-in Date</label>
          <input
            id="dp-movein"
            type="date"
            min={todayStr}
            disabled={form.flexibleMoveIn}
            className={`ob-input ${form.flexibleMoveIn ? 'is-readonly' : ''} ${errors.moveInDate ? 'has-error' : ''}`}
            value={form.flexibleMoveIn ? '' : form.moveInDate}
            onChange={(e) => {
              setForm((prev) => ({ ...prev, moveInDate: e.target.value }));
              if (errors.moveInDate) setErrors((prev) => ({ ...prev, moveInDate: '' }));
            }}
          />
          <label className="ob-checkbox-label">
            <input
              type="checkbox"
              checked={form.flexibleMoveIn}
              onChange={(e) => setForm((prev) => ({ ...prev, flexibleMoveIn: e.target.checked }))}
            />
            <span>I&apos;m flexible with my move-in date</span>
          </label>
          {errors.moveInDate && <span className="ob-error">{errors.moveInDate}</span>}
        </div>

        <div className="ob-field ob-field--full">
          <p className="pref-group__label">Room Sharing Preference</p>
          <div className="chip-group">
            {ROOM_SHARING_OPTIONS.map((opt) => (
              <button
                key={opt.value}
                type="button"
                aria-pressed={form.roomSharingPreference === opt.value}
                className={`chip-btn ${form.roomSharingPreference === opt.value ? 'is-selected' : ''}`}
                onClick={() =>
                  setForm((prev) => ({
                    ...prev,
                    roomSharingPreference: prev.roomSharingPreference === opt.value ? null : opt.value,
                  }))
                }
              >
                {opt.label}
              </button>
            ))}
          </div>
        </div>

        <div className="ob-field ob-field--full">
          <p className="pref-group__label">Furnishing Preference</p>
          <div className="chip-group">
            {FURNISHING_OPTIONS.map((opt) => (
              <button
                key={opt.value}
                type="button"
                aria-pressed={form.furnishingPreference === opt.value}
                className={`chip-btn ${form.furnishingPreference === opt.value ? 'is-selected' : ''}`}
                onClick={() =>
                  setForm((prev) => ({
                    ...prev,
                    furnishingPreference: prev.furnishingPreference === opt.value ? null : opt.value,
                  }))
                }
              >
                {opt.label}
              </button>
            ))}
          </div>
        </div>
      </div>

      {showFlatmateVisibility && !isEmbedded && (
        <DiscoveryVisibilitySection
          visibilityChoice={visibilityChoice}
          onVisibilityChange={(val) => {
            onVisibilityChoiceChange?.(val);
            if (visibilityError) setVisibilityError('');
          }}
          intent={flatmateIntent}
          onIntentChange={onFlatmateIntentChange}
          error={visibilityError}
          previewCity={form.preferredCity.trim()}
          localities={form.preferredLocalities}
          displayName={displayName}
          occupation={occupation}
          previewBudgetLabel={
            form.minimumBudget && form.maximumBudget
              ? `${formatINR(form.minimumBudget)}–${formatINR(form.maximumBudget)} / mo`
              : form.maximumBudget
              ? `Up to ${formatINR(form.maximumBudget)} / mo`
              : ''
          }
        />
      )}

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
