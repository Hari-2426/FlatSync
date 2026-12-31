import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AlertCircle, CheckCircle2, Mail } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { authService } from '../services/authService';
import { onboardingService } from '../../onboarding/services/onboardingService';
import { getDefaultAuthenticatedRoute } from '../../../utils/getDefaultAuthenticatedRoute';
import { validateLoginForm } from '../validators/authValidators';
import { AuthInput } from '../components/AuthInput';
import { AuthPasswordInput } from '../components/AuthPasswordInput';

export function LoginForm() {
  const navigate = useNavigate();
  const {
    prefilledEmail,
    toastMessage,
    isMockMode,
    setToastMessage,
    switchAuthView,
    startOtpVerification,
    loginSuccess,
  } = useAuth();

  const [email, setEmail] = useState(prefilledEmail || '');
  const [password, setPassword] = useState('');
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const submittingRef = useRef(false);

  useEffect(() => {
    if (prefilledEmail) {
      setEmail(prefilledEmail);
    }
  }, [prefilledEmail]);

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (submittingRef.current) return;

    setFormError('');
    setToastMessage('');

    const nextErrors = validateLoginForm({ email, password });
    if (Object.keys(nextErrors).length > 0) {
      setErrors(nextErrors);
      return;
    }

    setErrors({});
    submittingRef.current = true;
    setIsSubmitting(true);

    try {
      const response = await authService.login({ email, password });
      let targetRoute = getDefaultAuthenticatedRoute({ onboardingCompleted: true });
      let onboardingCompleted = false;
      let selectedPurposes = [];

      if (!isMockMode) {
        try {
          const status = await onboardingService.getStatus();
          onboardingCompleted = Boolean(status.onboardingCompleted);
          selectedPurposes = status.selectedPurposes || [];
          targetRoute = getDefaultAuthenticatedRoute({
            onboardingCompleted,
            purposes: selectedPurposes,
          });
        } catch {
          targetRoute = '/onboarding';
        }
      }

      loginSuccess({ ...response.user, onboardingCompleted, purposes: selectedPurposes });
      if (!isMockMode) {
        navigate(targetRoute, { replace: true });
      }
    } catch (error) {
      if (error.errors && Object.keys(error.errors).length > 0) {
        setErrors(error.errors);
      } else if (error.code === 'EMAIL_NOT_VERIFIED' && error.otpMeta) {
        startOtpVerification({
          purpose: 'signup',
          ...error.otpMeta,
          notice: 'Verify your email to finish activating your account.',
        });
      } else if (error.code === 'EMAIL_NOT_VERIFIED') {
        startOtpVerification({
          purpose: 'signup',
          email: email.trim(),
          expiresAt: Date.now() + 5 * 60 * 1000,
          resendCooldown: 0,
          demoOtp: null,
          notice: 'Please verify your email address. Click Resend OTP if you need a new code.',
        });
      } else {
        setFormError(error.message || 'Unable to sign in. Please try again.');
      }
    } finally {
      submittingRef.current = false;
      setIsSubmitting(false);
    }
  };

  const handleFillDemo = () => {
    setEmail('demo@flatsync.in');
    setPassword('FlatSync@2026');
    setErrors({});
    setFormError('');
  };

  return (
    <div className="auth-view">
      <header className="auth-header">
        <p className="auth-eyebrow">LOG IN</p>
        <h2 id="auth-modal-title" className="auth-title">
          Welcome <em>back.</em>
        </h2>
        <p className="auth-subtitle">
          Sign in to access your saved flats, matches, and household tools.
        </p>
      </header>

      {toastMessage && (
        <div className="auth-alert auth-alert--success" role="status">
          <CheckCircle2 size={16} />
          <span>{toastMessage}</span>
        </div>
      )}

      {formError && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={16} />
          <span>{formError}</span>
        </div>
      )}

      <form className="auth-form" onSubmit={handleSubmit} noValidate>
        <AuthInput
          id="auth-login-email"
          label="Email Address"
          type="email"
          icon={Mail}
          placeholder="you@example.com"
          autoComplete="email"
          value={email}
          disabled={isSubmitting}
          autoFocus={!prefilledEmail}
          error={errors.email}
          onChange={(e) => {
            setEmail(e.target.value);
            if (errors.email) setErrors((prev) => ({ ...prev, email: '' }));
          }}
        />

        <AuthPasswordInput
          id="auth-login-password"
          label="Password"
          placeholder="Enter your password"
          autoComplete="current-password"
          value={password}
          disabled={isSubmitting}
          error={errors.password}
          labelAction={
            <button
              type="button"
              className="auth-link auth-link--subtle"
              onClick={() => switchAuthView('forgot-password', { email })}
            >
              Forgot password?
            </button>
          }
          onChange={(e) => {
            setPassword(e.target.value);
            if (errors.password) setErrors((prev) => ({ ...prev, password: '' }));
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
              <span>Signing in…</span>
            </>
          ) : (
            <span>Login</span>
          )}
        </button>
      </form>

      {isMockMode && (
        <div className="auth-demo-hint">
          <span>
            Demo account: <code>demo@flatsync.in</code> / <code>FlatSync@2026</code>
          </span>
          <button type="button" className="auth-link" onClick={handleFillDemo}>
            Fill
          </button>
        </div>
      )}

      <p className="auth-footer">
        New to FlatSync?{' '}
        <button
          type="button"
          className="auth-link"
          onClick={() => switchAuthView('signup', { email })}
        >
          Create an account
        </button>
      </p>
    </div>
  );
}
