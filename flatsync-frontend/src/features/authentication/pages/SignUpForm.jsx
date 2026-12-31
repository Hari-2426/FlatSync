import { useRef, useState } from 'react';
import { AlertCircle, Mail, User } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { authService } from '../services/authService';
import { validateSignUpForm } from '../validators/authValidators';
import { AuthInput } from '../components/AuthInput';
import { AuthPasswordInput } from '../components/AuthPasswordInput';
import { PasswordStrengthMeter } from '../components/PasswordStrengthMeter';

export function SignUpForm() {
  const {
    prefilledEmail,
    draftFullName,
    switchAuthView,
    startOtpVerification,
  } = useAuth();

  const [fullName, setFullName] = useState(draftFullName || '');
  const [email, setEmail] = useState(prefilledEmail || '');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const submittingRef = useRef(false);

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (submittingRef.current) return;

    setFormError('');
    const nextErrors = validateSignUpForm({
      fullName,
      email,
      password,
      confirmPassword,
    });

    if (Object.keys(nextErrors).length > 0) {
      setErrors(nextErrors);
      return;
    }

    setErrors({});
    submittingRef.current = true;
    setIsSubmitting(true);

    try {
      const response = await authService.register({ fullName, email, password });
      startOtpVerification({
        purpose: 'signup',
        fullName: fullName.trim(),
        email: response.email,
        expiresAt: response.expiresAt,
        resendCooldown: response.resendCooldown,
        demoOtp: response.demoOtp,
      });
    } catch (error) {
      if (error.errors && Object.keys(error.errors).length > 0) {
        setErrors(error.errors);
      } else if (error.code === 'EMAIL_EXISTS' || error.code === 'EMAIL_ALREADY_EXISTS') {
        setErrors({ email: error.message });
      } else {
        setFormError(error.message || 'Unable to create your account. Please try again.');
      }
    } finally {
      submittingRef.current = false;
      setIsSubmitting(false);
    }
  };

  return (
    <div className="auth-view">
      <header className="auth-header">
        <p className="auth-eyebrow">GET STARTED</p>
        <h2 id="auth-modal-title" className="auth-title">
          Create your <em>account.</em>
        </h2>
        <p className="auth-subtitle">
          Join FlatSync to find flats, match flatmates, and manage shared living.
        </p>
      </header>

      {formError && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={16} />
          <span>{formError}</span>
        </div>
      )}

      <form className="auth-form" onSubmit={handleSubmit} noValidate>
        <AuthInput
          id="auth-signup-name"
          label="Full Name"
          type="text"
          icon={User}
          placeholder="e.g. Ananya Sharma"
          autoComplete="name"
          value={fullName}
          disabled={isSubmitting}
          autoFocus
          error={errors.fullName}
          onChange={(e) => {
            setFullName(e.target.value);
            if (errors.fullName) setErrors((prev) => ({ ...prev, fullName: '' }));
          }}
        />

        <AuthInput
          id="auth-signup-email"
          label="Email Address"
          type="email"
          icon={Mail}
          placeholder="you@example.com"
          autoComplete="email"
          value={email}
          disabled={isSubmitting}
          error={errors.email}
          onChange={(e) => {
            setEmail(e.target.value);
            if (errors.email) setErrors((prev) => ({ ...prev, email: '' }));
          }}
        />

        <div>
          <AuthPasswordInput
            id="auth-signup-password"
            label="Password"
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
          id="auth-signup-confirm"
          label="Confirm Password"
          placeholder="Re-enter your password"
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
          className="fs-btn fs-btn--brown auth-submit"
          disabled={isSubmitting}
        >
          {isSubmitting ? (
            <>
              <span className="auth-spinner" aria-hidden="true" />
              <span>Creating account…</span>
            </>
          ) : (
            <span>Create Account</span>
          )}
        </button>
      </form>

      <p className="auth-footer">
        Already have an account?{' '}
        <button
          type="button"
          className="auth-link"
          onClick={() => switchAuthView('login', { email })}
        >
          Login
        </button>
      </p>
    </div>
  );
}
