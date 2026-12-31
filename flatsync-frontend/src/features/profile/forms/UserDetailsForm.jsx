import { useEffect, useMemo, useState } from 'react';
import { CheckCircle2 } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { GENDER_OPTIONS, OCCUPATION_OPTIONS } from '../../preferences/constants/profileOptions';
import { validatePersonalInfo } from '../validators/profileValidators';

function buildDraft(initial) {
  return {
    fullName: initial?.fullName || '',
    mobileNumber: initial?.mobileNumber || '',
    dateOfBirth: initial?.dateOfBirth || '',
    gender: initial?.gender || '',
    occupation: initial?.occupation || '',
    currentCity: initial?.currentCity || '',
    bio: initial?.bio || '',
  };
}

export function UserDetailsForm({ initialData, onSave, onRequestCancel, onDirtyChange }) {
  const baseline = useMemo(() => buildDraft(initialData), [initialData]);
  const [form, setForm] = useState(baseline);
  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const isDirty = useMemo(
    () => Object.keys(baseline).some((k) => form[k] !== baseline[k]),
    [form, baseline]
  );

  useEffect(() => {
    onDirtyChange?.(isDirty);
    return () => onDirtyChange?.(false);
  }, [isDirty, onDirtyChange]);

  const setField = (key, value) => {
    setForm((prev) => ({ ...prev, [key]: value }));
    if (errors[key]) {
      setErrors((prev) => {
        const next = { ...prev };
        delete next[key];
        return next;
      });
    }
    if (apiError) setApiError('');
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!isDirty || isSaving) return;

    const validationErrors = validatePersonalInfo(form);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setIsSaving(true);
    setApiError('');
    try {
      await onSave({
        fullName: form.fullName.trim(),
        mobileNumber: form.mobileNumber.trim() || null,
        dateOfBirth: form.dateOfBirth || null,
        gender: form.gender || null,
        occupation: form.occupation,
        currentCity: form.currentCity.trim(),
        bio: form.bio.trim() || null,
      });
    } catch (err) {
      setApiError(err.message || 'Could not save personal information. Please try again.');
    } finally {
      setIsSaving(false);
    }
  };

  const todayStr = new Date().toISOString().split('T')[0];

  return (
    <form className="pf-form" onSubmit={handleSubmit} noValidate>
      {apiError && <div className="pf-notice-banner pf-notice-banner--error" role="alert">{apiError}</div>}

      <div className="pf-form-grid">
        <div className="pf-form-field">
          <label htmlFor="pf-fullname" className="pf-label">
            Full name <span className="pf-label__req">*</span>
          </label>
          <input
            id="pf-fullname"
            type="text"
            maxLength={80}
            className={`pf-input ${errors.fullName ? 'is-error' : ''}`}
            value={form.fullName}
            onChange={(e) => setField('fullName', e.target.value)}
          />
          {errors.fullName && <span className="pf-field-error">{errors.fullName}</span>}
        </div>

        <div className="pf-form-field">
          <label htmlFor="pf-email" className="pf-label">
            Email address
            {initialData?.emailVerified && (
              <span className="pf-verified-badge">
                <CheckCircle2 size={11} /> Verified
              </span>
            )}
          </label>
          <input
            id="pf-email"
            type="email"
            className="pf-input"
            value={initialData?.email || ''}
            readOnly
          />
        </div>

        <div className="pf-form-field">
          <label htmlFor="pf-phone" className="pf-label">
            Phone number <span className="pf-label__opt">(Optional)</span>
          </label>
          <input
            id="pf-phone"
            type="tel"
            placeholder="+91 98765 43210"
            className={`pf-input ${errors.mobileNumber ? 'is-error' : ''}`}
            value={form.mobileNumber}
            onChange={(e) => setField('mobileNumber', e.target.value)}
          />
          {errors.mobileNumber && <span className="pf-field-error">{errors.mobileNumber}</span>}
        </div>

        <div className="pf-form-field">
          <label htmlFor="pf-dob" className="pf-label">
            Date of birth <span className="pf-label__opt">(Optional)</span>
          </label>
          <input
            id="pf-dob"
            type="date"
            max={todayStr}
            className={`pf-input ${errors.dateOfBirth ? 'is-error' : ''}`}
            value={form.dateOfBirth}
            onChange={(e) => setField('dateOfBirth', e.target.value)}
          />
          {errors.dateOfBirth && <span className="pf-field-error">{errors.dateOfBirth}</span>}
        </div>

        <div className="pf-form-field">
          <label htmlFor="pf-gender" className="pf-label">
            Gender <span className="pf-label__opt">(Optional)</span>
          </label>
          <select
            id="pf-gender"
            className="pf-select"
            value={form.gender}
            onChange={(e) => setField('gender', e.target.value)}
          >
            <option value="">Prefer not to specify</option>
            {GENDER_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>{opt.label}</option>
            ))}
          </select>
        </div>

        <div className="pf-form-field">
          <label htmlFor="pf-occupation" className="pf-label">
            Occupation <span className="pf-label__req">*</span>
          </label>
          <select
            id="pf-occupation"
            className={`pf-select ${errors.occupation ? 'is-error' : ''}`}
            value={form.occupation}
            onChange={(e) => setField('occupation', e.target.value)}
          >
            <option value="">Select occupation</option>
            {OCCUPATION_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>{opt.label}</option>
            ))}
          </select>
          {errors.occupation && <span className="pf-field-error">{errors.occupation}</span>}
        </div>

        <div className="pf-form-field pf-form-field--full">
          <label htmlFor="pf-bio" className="pf-label">
            About me <span className="pf-label__opt">(Optional)</span>
          </label>
          <textarea
            id="pf-bio"
            maxLength={300}
            placeholder="Share a short note about your routine, work, or living style."
            className={`pf-textarea ${errors.bio ? 'is-error' : ''}`}
            value={form.bio}
            onChange={(e) => setField('bio', e.target.value)}
          />
          <div className="pf-field-hint">
            <span>{errors.bio ? <span className="pf-field-error">{errors.bio}</span> : 'Visible when matching with flatmates.'}</span>
            <span>{form.bio.length}/300</span>
          </div>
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
  );
}
