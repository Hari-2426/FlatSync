import { useState } from 'react';
import { CheckCircle2 } from 'lucide-react';
import {
  GENDER_OPTIONS,
  INDIAN_CITIES,
  OCCUPATION_OPTIONS,
} from '../../preferences/constants/profileOptions';
import { AvatarUploader } from '../../profile/components/AvatarUploader';
import { validatePersonalInfo } from '../../profile/validators/profileValidators';

export function PersonalInfoStep({
  initialData,
  onSave,
  onCancel,
  submitLabel = 'Save and Continue',
  isEmbedded = false,
  onAvatarChange,
}) {
  const [form, setForm] = useState({
    fullName: initialData?.fullName || '',
    mobileNumber: (initialData?.mobileNumber || '').replace(/^\+91/, ''),
    dateOfBirth: initialData?.dateOfBirth || '',
    gender: initialData?.gender || '',
    occupation: initialData?.occupation || '',
    currentCity: initialData?.currentCity || '',
    bio: initialData?.bio || '',
  });
  const [avatarUrl, setAvatarUrl] = useState(initialData?.profileImageUrl || null);
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const todayStr = new Date().toISOString().split('T')[0];

  const handleChange = (key, value) => {
    setForm((prev) => ({ ...prev, [key]: value }));
    if (errors[key]) setErrors((prev) => ({ ...prev, [key]: '' }));
    if (formError) setFormError('');
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    const validationErrors = validatePersonalInfo(form);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setErrors({});
    setFormError('');
    setIsSubmitting(true);

    try {
      await onSave({
        fullName: form.fullName.trim(),
        mobileNumber: form.mobileNumber.trim() ? `+91${form.mobileNumber.replace(/[\s\-()]/g, '')}` : null,
        dateOfBirth: form.dateOfBirth || null,
        gender: form.gender || null,
        occupation: form.occupation,
        currentCity: form.currentCity.trim(),
        bio: form.bio.trim() || null,
      });
    } catch (err) {
      if (err.errors && Object.keys(err.errors).length > 0) {
        setErrors(err.errors);
      } else {
        setFormError(err.message || 'Could not save personal information.');
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} noValidate>
      {!isEmbedded && (
        <header className="ob-step-header">
          <p className="ob-eyebrow">STEP 1 · PERSONAL INFORMATION</p>
          <h1 className="ob-heading">
            Let&apos;s get to <em>know you.</em>
          </h1>
          <p className="ob-desc">
            Tell us a little about yourself so we can personalize your FlatSync experience.
          </p>
        </header>
      )}

      <AvatarUploader
        fullName={form.fullName}
        profileImageUrl={avatarUrl}
        onChangeUrl={(nextUrl) => {
          setAvatarUrl(nextUrl);
          onAvatarChange?.(nextUrl);
        }}
      />

      {formError && <div className="auth-alert auth-alert--error">{formError}</div>}

      <div className="ob-form-grid">
        <div className="ob-field">
          <label htmlFor="pi-name" className="ob-label">
            Full Name <span className="ob-req">*</span>
          </label>
          <input
            id="pi-name"
            type="text"
            maxLength={80}
            className={`ob-input ${errors.fullName ? 'has-error' : ''}`}
            value={form.fullName}
            onChange={(e) => handleChange('fullName', e.target.value)}
            placeholder="Your full name"
          />
          {errors.fullName && <span className="ob-error">{errors.fullName}</span>}
        </div>

        <div className="ob-field">
          <label htmlFor="pi-email" className="ob-label">
            Email Address
            {initialData?.emailVerified && (
              <span className="ob-verified-pill">
                <CheckCircle2 size={12} /> Verified
              </span>
            )}
          </label>
          <input
            id="pi-email"
            type="email"
            className="ob-input is-readonly"
            value={initialData?.email || ''}
            readOnly
            disabled
          />
        </div>

        <div className="ob-field">
          <label htmlFor="pi-mobile" className="ob-label">
            Mobile Number <span className="ob-optional">(Optional)</span>
          </label>
          <div className="ob-mobile-wrap">
            <span className="ob-mobile-prefix">+91</span>
            <input
              id="pi-mobile"
              type="tel"
              inputMode="numeric"
              className={`ob-input ${errors.mobileNumber ? 'has-error' : ''}`}
              value={form.mobileNumber}
              onChange={(e) => handleChange('mobileNumber', e.target.value.replace(/[^\d\s]/g, '').slice(0, 12))}
              placeholder="98765 43210"
            />
          </div>
          {errors.mobileNumber && <span className="ob-error">{errors.mobileNumber}</span>}
        </div>

        <div className="ob-field">
          <label htmlFor="pi-dob" className="ob-label">
            Date of Birth <span className="ob-optional">(Optional · private)</span>
          </label>
          <input
            id="pi-dob"
            type="date"
            max={todayStr}
            className={`ob-input ${errors.dateOfBirth ? 'has-error' : ''}`}
            value={form.dateOfBirth}
            onChange={(e) => handleChange('dateOfBirth', e.target.value)}
          />
          {errors.dateOfBirth && <span className="ob-error">{errors.dateOfBirth}</span>}
        </div>

        <div className="ob-field">
          <label htmlFor="pi-gender" className="ob-label">
            Gender <span className="ob-optional">(Optional)</span>
          </label>
          <select
            id="pi-gender"
            className="ob-select"
            value={form.gender}
            onChange={(e) => handleChange('gender', e.target.value)}
          >
            <option value="">Select gender</option>
            {GENDER_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>{opt.label}</option>
            ))}
          </select>
        </div>

        <div className="ob-field">
          <label htmlFor="pi-occupation" className="ob-label">
            Occupation <span className="ob-req">*</span>
          </label>
          <select
            id="pi-occupation"
            className={`ob-select ${errors.occupation ? 'has-error' : ''}`}
            value={form.occupation}
            onChange={(e) => handleChange('occupation', e.target.value)}
          >
            <option value="">Select occupation</option>
            {OCCUPATION_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>{opt.label}</option>
            ))}
          </select>
          {errors.occupation && <span className="ob-error">{errors.occupation}</span>}
        </div>

        <div className="ob-field ob-field--full">
          <label htmlFor="pi-city" className="ob-label">
            Current City <span className="ob-req">*</span>
          </label>
          <input
            id="pi-city"
            list="flatsync-cities"
            type="text"
            className={`ob-input ${errors.currentCity ? 'has-error' : ''}`}
            value={form.currentCity}
            onChange={(e) => handleChange('currentCity', e.target.value)}
            placeholder="Start typing or pick a city (e.g. Hyderabad)"
          />
          <datalist id="flatsync-cities">
            {INDIAN_CITIES.map((city) => (
              <option key={city} value={city} />
            ))}
          </datalist>
          {errors.currentCity && <span className="ob-error">{errors.currentCity}</span>}
        </div>

        <div className="ob-field ob-field--full">
          <label htmlFor="pi-bio" className="ob-label">
            Short Bio <span className="ob-optional">(Optional)</span>
          </label>
          <textarea
            id="pi-bio"
            maxLength={300}
            className={`ob-textarea ${errors.bio ? 'has-error' : ''}`}
            value={form.bio}
            onChange={(e) => handleChange('bio', e.target.value)}
            placeholder="Share a quick intro about your routine, interests, or what makes a great flat."
          />
          <div className="ob-char-count">{form.bio.length} / 300</div>
          {errors.bio && <span className="ob-error">{errors.bio}</span>}
        </div>
      </div>

      <div className="ob-actions">
        <div>
          {onCancel && (
            <button type="button" className="fs-btn fs-btn--outline" onClick={onCancel}>
              Cancel
            </button>
          )}
        </div>
        <div className="ob-actions__right">
          <button type="submit" className="fs-btn fs-btn--navy" disabled={isSubmitting}>
            {isSubmitting ? 'Saving…' : submitLabel}
          </button>
        </div>
      </div>
    </form>
  );
}
