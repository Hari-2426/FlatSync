import { useEffect, useRef, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { authService } from '../services/authService';
import { validateResetPasswordForm } from '../validators/authValidators';
import { AuthPasswordInput } from '../components/AuthPasswordInput';
import { PasswordStrengthMeter } from '../components/PasswordStrengthMeter';
import { AuthSuccessState } from '../components/AuthSuccessState';

export function ResetPasswordForm() {
  const { resetToken, prefilledEmail, switchAuthView } = useAuth();

  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [resetDone, setResetDone] = useState(false);

  const submittingRef = useRef(false);
  const redirectTimerRef = useRef(null);

  useEffect(() => () => {
    if (redirectTimerRef.current) clearTimeout(redirectTimerRef.current);
  }, []);

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (submittingRef.current) return;

    setFormError('');
    const nextErrors = validateResetPasswordForm({ password, confirmPassword });
    if (Object.keys(nextErrors).length > 0) {
      setErrors(nextErrors);
      return;
    }

    setErrors({});
    submittingRef.current = true;
    setIsSubmitting(true);

    try {
      const response = await authService.resetPassword({
        resetToken,
        newPassword: password,
      });
      setResetDone(true);

      redirectTimerRef.current = setTimeout(() => {
        switchAuthView('login', {
          email: response.email || prefilledEmail,
          notice: 'Your password has been updated. Please sign in.',
        });
      }, 1500);
    } catch (err) {
      if (err.errors && Object.keys(err.errors).length > 0) {
        setErrors({
          password: err.errors.newPassword || err.errors.password || '',
          confirmPassword: err.errors.confirmPassword || '',
        });
      } else {
        setFormError(err.message || 'Could not reset password. Please try again.');
      }
    } finally {
      submittingRef.current = false;
      setIsSubmitting(false);
    }
  };

  if (resetDone) {
    return (
      <div className="auth-view">
        <AuthSuccessState
          title="Password updated"
          description="Redirecting you to Login so you can sign in with your new password…"
        />
      </div>
    );
  }

  return (
    <div className="auth-view">
      <header className="auth-header">
        <p className="auth-eyebrow">NEW PASSWORD</p>
        <h2 id="auth-modal-title" className="auth-title">
          Choose a new <em>password.</em>
        </h2>
        <p className="auth-subtitle">
          Updating credentials for <strong>{prefilledEmail}</strong>
        </p>
      </header>

      {formError && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={16} />
          <span>{formError}</span>
        </div>
      )}

      <form className="auth-form" onSubmit={handleSubmit} noValidate>
        <div>
          <AuthPasswordInput
            id="auth-reset-password"
            label="New Password"
            placeholder="Create a strong password"
            autoComplete="new-password"
            value={password}
            disabled={isSubmitting}
            error={errors.password}
            onChange={(e) => {
              setPassword(e.target.value);
              if (errors.password) setErrors((prev) => ({ ...prev, password: '' }));
            }}
          />
          <PasswordStrengthMeter password={password} />
        </div>

        <AuthPasswordInput
          id="auth-reset-confirm"
          label="Confirm New Password"
          placeholder="Re-enter your new password"
          autoComplete="new-password"
          value={confirmPassword}
          disabled={isSubmitting}
          error={errors.confirmPassword}
          onChange={(e) => {
            setConfirmPassword(e.target.value);
            if (errors.confirmPassword) {
              setErrors((prev) => ({ ...prev, confirmPassword: '' }));
            }
          }}
        />

        <button
          type="submit"
          className="fs-btn fs-btn--navy auth-submit"
          disabled={isSubmitting}
        >
          {isSubmitting ? (
            <>
              <span className="auth-spinner" aria-hidden="true" />
              <span>Updating password…</span>
            </>
          ) : (
            <span>Reset Password</span>
          )}
        </button>
      </form>
    </div>
  );
}
