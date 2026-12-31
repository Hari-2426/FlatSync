import { useRef, useState } from 'react';
import { AlertCircle, ArrowLeft, Mail } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { authService } from '../services/authService';
import { validateEmail } from '../validators/authValidators';
import { AuthInput } from '../components/AuthInput';

export function ForgotPasswordForm() {
  const { prefilledEmail, switchAuthView, startOtpVerification } = useAuth();

  const [email, setEmail] = useState(prefilledEmail || '');
  const [error, setError] = useState('');
  const [formError, setFormError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const submittingRef = useRef(false);

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (submittingRef.current) return;

    setFormError('');
    const emailErr = validateEmail(email);
    if (emailErr) {
      setError(emailErr);
      return;
    }

    setError('');
    submittingRef.current = true;
    setIsSubmitting(true);

    try {
      const response = await authService.forgotPassword({ email });
      startOtpVerification({
        purpose: 'reset',
        email: response.email,
        expiresAt: response.expiresAt,
        resendCooldown: response.resendCooldown,
        demoOtp: response.demoOtp,
        notice: response.message,
      });
    } catch (err) {
      setFormError(err.message || 'Unable to process request. Please try again.');
    } finally {
      submittingRef.current = false;
      setIsSubmitting(false);
    }
  };

  return (
    <div className="auth-view">
      <button
        type="button"
        className="auth-back-link"
        onClick={() => switchAuthView('login', { email })}
      >
        <ArrowLeft size={15} />
        <span>Back to Login</span>
      </button>

      <header className="auth-header">
        <p className="auth-eyebrow">FORGOT PASSWORD</p>
        <h2 id="auth-modal-title" className="auth-title">
          Reset your <em>password.</em>
        </h2>
        <p className="auth-subtitle">
          Enter your registered email and we&apos;ll send a 6-digit verification code.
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
          id="auth-forgot-email"
          label="Registered Email Address"
          type="email"
          icon={Mail}
          placeholder="you@example.com"
          autoComplete="email"
          value={email}
          disabled={isSubmitting}
          autoFocus
          error={error}
          onChange={(e) => {
            setEmail(e.target.value);
            if (error) setError('');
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
              <span>Sending code…</span>
            </>
          ) : (
            <span>Send Reset Code</span>
          )}
        </button>
      </form>
    </div>
  );
}
