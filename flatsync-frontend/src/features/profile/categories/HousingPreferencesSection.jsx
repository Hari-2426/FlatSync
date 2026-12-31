import { useEffect, useMemo, useState } from 'react';
import { Plus, X } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import {
  formatINR,
  FURNISHING_OPTIONS,
  INDIAN_CITIES,
  ROOM_SHARING_OPTIONS,
} from '../../preferences/constants/profileOptions';
import { ProfileSection } from '../components/ProfileSection';
import { ProfileField } from '../components/ProfileField';
import { validateDiscoveryPreferencesForEdit } from '../validators/profileValidators';

function findLabel(options, value) {
  return options.find((o) => o.value === value)?.label || value;
}

function buildDraft(initial) {
  return {
    preferredCity: initial?.preferredCity || '',
    preferredLocalities: Array.isArray(initial?.preferredLocalities) ? [...initial.preferredLocalities] : [],
    minimumBudget: initial?.minimumBudget ?? '',
    maximumBudget: initial?.maximumBudget ?? '',
    moveInDate: initial?.moveInDate || '',
    flexibleMoveIn: Boolean(initial?.flexibleMoveIn),
    roomSharingPreference: initial?.roomSharingPreference || '',
    furnishingPreference: initial?.furnishingPreference || '',
  };
}

export function HousingPreferencesSection({
  discovery,
  isEditing,
  onStartEdit,
  onRequestCancel,
  onDirtyChange,
  onSave,
}) {
  const baseline = useMemo(() => buildDraft(discovery), [discovery]);
  const [form, setForm] = useState(baseline);
  const [localityInput, setLocalityInput] = useState('');
  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    setForm(baseline);
    setLocalityInput('');
    setErrors({});
    setApiError('');
  }, [baseline, isEditing]);

  const isDirty = useMemo(
    () => JSON.stringify(form) !== JSON.stringify(baseline),
    [form, baseline]
  );

  useEffect(() => {
    if (isEditing) onDirtyChange?.(isDirty);
    return () => onDirtyChange?.(false);
  }, [isEditing, isDirty, onDirtyChange]);

  const addLocality = () => {
    const cleaned = localityInput.trim().replace(/\s{2,}/g, ' ');
    if (!cleaned) return;
    const exists = form.preferredLocalities.some(
      (loc) => loc.toLowerCase() === cleaned.toLowerCase()
    );
    if (exists) {
      setErrors((p) => ({ ...p, preferredLocalities: 'This locality is already added.' }));
      return;
    }
    setForm((prev) => ({
      ...prev,
      preferredLocalities: [...prev.preferredLocalities, cleaned],
    }));
    setLocalityInput('');
    if (errors.preferredLocalities) {
      setErrors((p) => ({ ...p, preferredLocalities: '' }));
    }
  };

  const removeLocality = (target) => {
    setForm((prev) => ({
      ...prev,
      preferredLocalities: prev.preferredLocalities.filter((l) => l !== target),
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!isDirty || isSaving) return;

    const validationErrors = validateDiscoveryPreferencesForEdit(form, baseline.moveInDate || null);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setIsSaving(true);
    setApiError('');
    try {
      await onSave({
        preferredCity: form.preferredCity.trim() || null,
        preferredLocalities: form.preferredLocalities,
        minimumBudget: form.minimumBudget === '' ? null : Number(form.minimumBudget),
        maximumBudget: form.maximumBudget === '' ? null : Number(form.maximumBudget),
        flexibleMoveIn: form.flexibleMoveIn,
        moveInDate: form.flexibleMoveIn ? null : form.moveInDate || null,
        roomSharingPreference: form.roomSharingPreference || null,
        furnishingPreference: form.furnishingPreference || null,
      });
    } catch (err) {
      setApiError(err.message || 'Could not save housing preferences.');
    } finally {
      setIsSaving(false);
    }
  };

  const budgetDisplay =
    discovery?.minimumBudget || discovery?.maximumBudget
      ? `${formatINR(discovery.minimumBudget || 0)} – ${formatINR(discovery.maximumBudget || 0)}`
      : null;

  return (
    <div className="pf-category-stack">
      <ProfileSection
        id="pf-section-housing"
        title="Housing preferences"
        description="City, localities, budget range, and move-in details used for flat discovery."
        isEditing={isEditing}
        onEdit={() => onStartEdit('housing')}
      >
        {isEditing ? (
          <form className="pf-form" onSubmit={handleSubmit} noValidate>
            {apiError && <div className="pf-notice-banner pf-notice-banner--error" role="alert">{apiError}</div>}

            <div className="pf-form-grid">
              <div className="pf-form-field">
                <label htmlFor="pf-pref-city" className="pf-label">Preferred city</label>
                <input
                  id="pf-pref-city"
                  type="text"
                  list="pf-pref-cities"
                  className="pf-input"
                  value={form.preferredCity}
                  onChange={(e) => setForm((p) => ({ ...p, preferredCity: e.target.value }))}
                />
                <datalist id="pf-pref-cities">
                  {INDIAN_CITIES.map((c) => <option key={c} value={c} />)}
                </datalist>
              </div>

              <div className="pf-form-field">
                <label htmlFor="pf-room" className="pf-label">Room sharing</label>
                <select
                  id="pf-room"
                  className="pf-select"
                  value={form.roomSharingPreference}
                  onChange={(e) => setForm((p) => ({ ...p, roomSharingPreference: e.target.value }))}
                >
                  <option value="">Any / Not specified</option>
                  {ROOM_SHARING_OPTIONS.map((opt) => (
                    <option key={opt.value} value={opt.value}>{opt.label}</option>
                  ))}
                </select>
              </div>

              <div className="pf-form-field">
                <label htmlFor="pf-min-budget" className="pf-label">Minimum monthly budget (₹)</label>
                <input
                  id="pf-min-budget"
                  type="number"
                  min={0}
                  step={500}
                  className={`pf-input ${errors.minimumBudget ? 'is-error' : ''}`}
                  value={form.minimumBudget}
                  onChange={(e) => {
                    setForm((p) => ({ ...p, minimumBudget: e.target.value }));
                    if (errors.minimumBudget) setErrors((p) => ({ ...p, minimumBudget: '' }));
                  }}
                />
                {errors.minimumBudget && <span className="pf-field-error">{errors.minimumBudget}</span>}
              </div>

              <div className="pf-form-field">
                <label htmlFor="pf-max-budget" className="pf-label">Maximum monthly budget (₹)</label>
                <input
                  id="pf-max-budget"
                  type="number"
                  min={0}
                  step={500}
                  className={`pf-input ${errors.maximumBudget ? 'is-error' : ''}`}
                  value={form.maximumBudget}
                  onChange={(e) => {
                    setForm((p) => ({ ...p, maximumBudget: e.target.value }));
                    if (errors.maximumBudget) setErrors((p) => ({ ...p, maximumBudget: '' }));
                  }}
                />
                {errors.maximumBudget && <span className="pf-field-error">{errors.maximumBudget}</span>}
              </div>

              <div className="pf-form-field">
                <label htmlFor="pf-furnishing" className="pf-label">Furnishing</label>
                <select
                  id="pf-furnishing"
                  className="pf-select"
                  value={form.furnishingPreference}
                  onChange={(e) => setForm((p) => ({ ...p, furnishingPreference: e.target.value }))}
                >
                  <option value="">Any / Not specified</option>
                  {FURNISHING_OPTIONS.map((opt) => (
                    <option key={opt.value} value={opt.value}>{opt.label}</option>
                  ))}
                </select>
              </div>

              <div className="pf-form-field">
                <label htmlFor="pf-move-in" className="pf-label">Preferred move-in date</label>
                <input
                  id="pf-move-in"
                  type="date"
                  disabled={form.flexibleMoveIn}
                  className={`pf-input ${errors.moveInDate ? 'is-error' : ''}`}
                  value={form.flexibleMoveIn ? '' : form.moveInDate}
                  onChange={(e) => {
                    setForm((p) => ({ ...p, moveInDate: e.target.value }));
                    if (errors.moveInDate) setErrors((p) => ({ ...p, moveInDate: '' }));
                  }}
                />
                <label style={{ display: 'inline-flex', alignItems: 'center', gap: 7, fontSize: 13, color: '#626870', cursor: 'pointer' }}>
                  <input
                    type="checkbox"
                    checked={form.flexibleMoveIn}
                    onChange={(e) => setForm((p) => ({ ...p, flexibleMoveIn: e.target.checked }))}
                  />
                  <span>Flexible move-in date</span>
                </label>
                {errors.moveInDate && <span className="pf-field-error">{errors.moveInDate}</span>}
              </div>

              <div className="pf-form-field pf-form-field--full">
                <label htmlFor="pf-localities" className="pf-label">Preferred localities</label>
                <div className="pf-locality-input-row">
                  <input
                    id="pf-localities"
                    type="text"
                    placeholder="Type a neighbourhood and press Enter"
                    className="pf-input"
                    value={localityInput}
                    onChange={(e) => setLocalityInput(e.target.value)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter') {
                        e.preventDefault();
                        addLocality();
                      }
                    }}
                  />
                  <Button variant="secondary" onClick={addLocality}>
                    <Plus size={15} /> Add
                  </Button>
                </div>
                {errors.preferredLocalities && (
                  <span className="pf-field-error">{errors.preferredLocalities}</span>
                )}
                {form.preferredLocalities.length > 0 && (
                  <div className="pf-chip-list" style={{ marginTop: 8 }}>
                    {form.preferredLocalities.map((loc) => (
                      <span key={loc} className="pf-locality-chip">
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
            </div>

            <div className="pf-form-actions">
              <Button variant="secondary" disabled={isSaving} onClick={() => onRequestCancel(isDirty)}>
                Cancel
              </Button>
              <Button type="submit" variant="primary" disabled={!isDirty || isSaving}>
                {isSaving ? 'Saving…' : 'Save changes'}
              </Button>
            </div>
          </form>
        ) : (
          <div className="pf-fields-grid">
            <ProfileField label="Preferred city" value={discovery?.preferredCity} />
            <ProfileField label="Monthly budget" value={budgetDisplay} />
            <ProfileField
              label="Move-in date"
              value={discovery?.flexibleMoveIn ? 'Flexible' : discovery?.moveInDate}
            />
            <ProfileField
              label="Room sharing"
              value={
                discovery?.roomSharingPreference
                  ? findLabel(ROOM_SHARING_OPTIONS, discovery.roomSharingPreference)
                  : null
              }
            />
            <ProfileField
              label="Furnishing"
              value={
                discovery?.furnishingPreference
                  ? findLabel(FURNISHING_OPTIONS, discovery.furnishingPreference)
                  : null
              }
            />
            <div className="pf-field pf-field--full">
              <p className="pf-field__label">Preferred localities</p>
              {discovery?.preferredLocalities?.length > 0 ? (
                <div className="pf-chip-list">
                  {discovery.preferredLocalities.map((loc) => (
                    <span key={loc} className="pf-chip">{loc}</span>
                  ))}
                </div>
              ) : (
                <p className="pf-field__value pf-field__value--empty">Not added</p>
              )}
            </div>
          </div>
        )}
      </ProfileSection>
    </div>
  );
}
