import { useEffect, useState } from 'react';
import { Eye, EyeOff } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { PasswordStrengthMeter } from '../../authentication/components/PasswordStrengthMeter';
import {
  validateConfirmPassword,
  validatePassword,
} from '../../authentication/validators/authValidators';

export function ChangePasswordForm({ onSubmitPassword, onCancel, onDirtyChange }) {
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showCurrent, setShowCurrent] = useState(false);
  const [showNew, setShowNew] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);
  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const isDirty = Boolean(currentPassword || newPassword || confirmPassword);

  useEffect(() => {
    onDirtyChange?.(isDirty);
    return () => onDirtyChange?.(false);
  }, [isDirty, onDirtyChange]);

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSaving) return;

    const nextErrors = {};
    if (!currentPassword) nextErrors.currentPassword = 'Enter your current password.';
    const newErr = validatePassword(newPassword, { requireStrong: true });
    if (newErr) nextErrors.newPassword = newErr;
    else if (currentPassword && newPassword === currentPassword) {
      nextErrors.newPassword = 'New password must be different from your current password.';
    }
    const confirmErr = validateConfirmPassword(newPassword, confirmPassword);
    if (confirmErr) nextErrors.confirmPassword = confirmErr;

    if (Object.keys(nextErrors).length > 0) {
      setErrors(nextErrors);
      return;
    }

    setIsSaving(true);
    setApiError('');
    try {
      await onSubmitPassword({ currentPassword, newPassword });
    } catch (err) {
      setApiError(err.message || 'Could not update your password. Please try again.');
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <form className="pf-form" onSubmit={handleSubmit} noValidate>
      {apiError && (
        <div className="pf-notice-banner pf-notice-banner--error" role="alert">
          {apiError}
        </div>
      )}

      <div className="pf-form-grid">
        <div className="pf-form-field pf-form-field--full">
          <label htmlFor="pf-current-pw" className="pf-label">
            Current password <span className="pf-label__req">*</span>
          </label>
          <div className="pf-pw-wrap">
            <input
              id="pf-current-pw"
              type={showCurrent ? 'text' : 'password'}
              autoComplete="current-password"
              className={`pf-input ${errors.currentPassword ? 'is-error' : ''}`}
              value={currentPassword}
              onChange={(e) => {
                setCurrentPassword(e.target.value);
                if (errors.currentPassword) setErrors((p) => ({ ...p, currentPassword: '' }));
                if (apiError) setApiError('');
              }}
            />
            <button
              type="button"
              className="pf-pw-toggle"
              aria-label={showCurrent ? 'Hide current password' : 'Show current password'}
              onClick={() => setShowCurrent((v) => !v)}
            >
              {showCurrent ? <EyeOff size={16} /> : <Eye size={16} />}
            </button>
          </div>
          {errors.currentPassword && <span className="pf-field-error">{errors.currentPassword}</span>}
        </div>

        <div className="pf-form-field">
          <label htmlFor="pf-new-pw" className="pf-label">
            New password <span className="pf-label__req">*</span>
          </label>
          <div className="pf-pw-wrap">
            <input
              id="pf-new-pw"
              type={showNew ? 'text' : 'password'}
              autoComplete="new-password"
              className={`pf-input ${errors.newPassword ? 'is-error' : ''}`}
              value={newPassword}
              onChange={(e) => {
                setNewPassword(e.target.value);
                if (errors.newPassword) setErrors((p) => ({ ...p, newPassword: '' }));
                if (apiError) setApiError('');
              }}
            />
            <button
              type="button"
              className="pf-pw-toggle"
              aria-label={showNew ? 'Hide new password' : 'Show new password'}
              onClick={() => setShowNew((v) => !v)}
            >
              {showNew ? <EyeOff size={16} /> : <Eye size={16} />}
            </button>
          </div>
          <PasswordStrengthMeter password={newPassword} />
          {errors.newPassword && <span className="pf-field-error">{errors.newPassword}</span>}
        </div>

        <div className="pf-form-field">
          <label htmlFor="pf-confirm-pw" className="pf-label">
            Confirm new password <span className="pf-label__req">*</span>
          </label>
          <div className="pf-pw-wrap">
            <input
              id="pf-confirm-pw"
              type={showConfirm ? 'text' : 'password'}
              autoComplete="new-password"
              className={`pf-input ${errors.confirmPassword ? 'is-error' : ''}`}
              value={confirmPassword}
              onChange={(e) => {
                setConfirmPassword(e.target.value);
                if (errors.confirmPassword) setErrors((p) => ({ ...p, confirmPassword: '' }));
              }}
            />
            <button
              type="button"
              className="pf-pw-toggle"
              aria-label={showConfirm ? 'Hide confirm password' : 'Show confirm password'}
              onClick={() => setShowConfirm((v) => !v)}
            >
              {showConfirm ? <EyeOff size={16} /> : <Eye size={16} />}
            </button>
          </div>
          {errors.confirmPassword && <span className="pf-field-error">{errors.confirmPassword}</span>}
        </div>
      </div>

      <p className="pf-card__desc">
        Changing your password revokes active sessions and refresh tokens. You will be asked to sign in again.
      </p>

      <div className="pf-form-actions">
        <Button variant="secondary" disabled={isSaving} onClick={() => onCancel?.(isDirty)}>
          Cancel
        </Button>
        <Button type="submit" variant="primary" disabled={!isDirty || isSaving}>
          {isSaving ? 'Updating…' : 'Update password'}
        </Button>
      </div>
    </form>
  );
}
