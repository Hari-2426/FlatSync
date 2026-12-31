import { useEffect, useMemo, useState } from 'react';
import { Button } from '../../../components/ui/Button';
import { LIFESTYLE_FIELDS } from '../../preferences/constants/profileOptions';
import { ProfileSection } from '../components/ProfileSection';
import { ProfileField } from '../components/ProfileField';

function findLabel(options, value) {
  return options.find((o) => o.value === value)?.label || value;
}

function buildDraft(initial) {
  const draft = {};
  for (const field of LIFESTYLE_FIELDS) {
    draft[field.key] = initial?.[field.key] || null;
  }
  return draft;
}

export function LifestylePreferencesSection({
  lifestyle,
  isEditing,
  onStartEdit,
  onRequestCancel,
  onDirtyChange,
  onSave,
}) {
  const baseline = useMemo(() => buildDraft(lifestyle), [lifestyle]);
  const [form, setForm] = useState(baseline);
  const [apiError, setApiError] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    setForm(baseline);
    setApiError('');
  }, [baseline, isEditing]);

  const isDirty = useMemo(
    () => LIFESTYLE_FIELDS.some((f) => form[f.key] !== baseline[f.key]),
    [form, baseline]
  );

  useEffect(() => {
    if (isEditing) onDirtyChange?.(isDirty);
    return () => onDirtyChange?.(false);
  }, [isEditing, isDirty, onDirtyChange]);

  const toggleChoice = (key, value) => {
    setForm((prev) => ({
      ...prev,
      [key]: prev[key] === value ? null : value,
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!isDirty || isSaving) return;
    setIsSaving(true);
    setApiError('');
    try {
      await onSave(form);
    } catch (err) {
      setApiError(err.message || 'Could not save lifestyle preferences.');
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <div className="pf-category-stack">
      <ProfileSection
        id="pf-section-lifestyle"
        title="Lifestyle preferences"
        description="Everyday habits that help us suggest compatible flatmates. All fields are optional."
        isEditing={isEditing}
        onEdit={() => onStartEdit('lifestyle')}
      >
        {isEditing ? (
          <form className="pf-form" onSubmit={handleSubmit}>
            {apiError && <div className="pf-notice-banner pf-notice-banner--error" role="alert">{apiError}</div>}

            {LIFESTYLE_FIELDS.map((field) => (
              <div key={field.key} className="pf-form-field">
                <span className="pf-label">{field.label}</span>
                <div className="pf-choice-group" role="group" aria-label={field.label}>
                  {field.options.map((opt) => {
                    const active = form[field.key] === opt.value;
                    return (
                      <button
                        key={opt.value}
                        type="button"
                        aria-pressed={active}
                        className={`pf-choice-btn ${active ? 'is-selected' : ''}`}
                        onClick={() => toggleChoice(field.key, opt.value)}
                      >
                        {opt.label}
                      </button>
                    );
                  })}
                </div>
              </div>
            ))}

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
            {LIFESTYLE_FIELDS.map((field) => {
              const val = lifestyle?.[field.key];
              return (
                <ProfileField
                  key={field.key}
                  label={field.label}
                  value={val ? findLabel(field.options, val) : null}
                />
              );
            })}
          </div>
        )}
      </ProfileSection>
    </div>
  );
}
