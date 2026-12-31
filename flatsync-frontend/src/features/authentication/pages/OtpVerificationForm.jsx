import { useEffect, useRef, useState } from 'react';
import { AlertCircle, ArrowLeft, Clock, Info, RefreshCw } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { authService } from '../services/authService';
import { formatCountdown } from '../utils/authUtils';
import { validateOtp } from '../validators/authValidators';
import { OtpInput } from '../components/OtpInput';
import { DemoOtpBanner } from '../components/DemoOtpBanner';
import { AuthSuccessState } from '../components/AuthSuccessState';

export function OtpVerificationForm() {
  const {
    otpContext,
    updateOtpState,
    switchAuthView,
    completeResetOtp,
  } = useAuth();

  const { purpose, email, expiresAt, demoOtp, notice } = otpContext;

  const [otp, setOtp] = useState('');
  const [error, setError] = useState('');
  const [shakeKey, setShakeKey] = useState(0);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isResending, setIsResending] = useState(false);
  const [verifiedDone, setVerifiedDone] = useState(false);
  const [resendSeconds, setResendSeconds] = useState(otpContext.resendCooldown ?? 60);
  const [validitySeconds, setValiditySeconds] = useState(() =>
    expiresAt ? Math.max(0, Math.ceil((expiresAt - Date.now()) / 1000)) : 300
  );

  const submittingRef = useRef(false);
  const redirectTimerRef = useRef(null);

  // Tick resend countdown (60s) & OTP validity countdown (5m)
  useEffect(() => {
    const interval = setInterval(() => {
      setResendSeconds((prev) => (prev > 0 ? prev - 1 : 0));
      if (expiresAt) {
        setValiditySeconds(Math.max(0, Math.ceil((expiresAt - Date.now()) / 1000)));
      }
    }, 1000);
    return () => clearInterval(interval);
  }, [expiresAt]);

  useEffect(() => () => {
    if (redirectTimerRef.current) clearTimeout(redirectTimerRef.current);
  }, []);

  const isExpired = validitySeconds <= 0;

  const handleVerify = async (event) => {
    event.preventDefault();
    if (submittingRef.current) return;

    setError('');
    const validationErr = validateOtp(otp);
    if (validationErr) {
      setError(validationErr);
      setShakeKey((k) => k + 1);
      return;
    }

    if (isExpired) {
      setError('This verification code has expired. Please request a new one.');
      setShakeKey((k) => k + 1);
      return;
    }

    submittingRef.current = true;
    setIsSubmitting(true);

    try {
      const response = await authService.verifyOtp({ email, otp, purpose });
      setVerifiedDone(true);

      redirectTimerRef.current = setTimeout(() => {
        if (purpose === 'signup') {
          switchAuthView('login', {
            email: response.email,
            notice: 'Email verified successfully. Please sign in with your password.',
          });
        } else {
          completeResetOtp({ email: response.email, token: response.resetToken });
        }
      }, 1350);
    } catch (err) {
      setError(err.message || 'Verification failed. Please try again.');
      setShakeKey((k) => k + 1);
    } finally {
      submittingRef.current = false;
      setIsSubmitting(false);
    }
  };

  const handleResend = async () => {
    if (resendSeconds > 0 || isResending) return;
    setError('');
    setIsResending(true);

    try {
      const response = await authService.resendOtp({ email, purpose });
      setOtp('');
      setResendSeconds(response.resendCooldown ?? 60);
      setValiditySeconds(Math.max(0, Math.ceil((response.expiresAt - Date.now()) / 1000)));
      updateOtpState({
        expiresAt: response.expiresAt,
        demoOtp: response.demoOtp,
      });
    } catch (err) {
      setError(err.message || 'Could not resend code. Please try again.');
    } finally {
      setIsResending(false);
    }
  };

  const handleChangeEmail = () => {
    if (purpose === 'signup') {
      switchAuthView('signup', { email });
    } else {
      switchAuthView('forgot-password', { email });
    }
  };

  if (verifiedDone) {
    return (
      <div className="auth-view">
        <AuthSuccessState
          title={purpose === 'signup' ? 'Email verified' : 'Code confirmed'}
          description={
            purpose === 'signup'
              ? 'Taking you to Login with your email address ready…'
              : 'Opening the reset password screen…'
          }
        />
      </div>
    );
  }

  return (
    <div className="auth-view">
      <button type="button" className="auth-back-link" onClick={handleChangeEmail}>
        <ArrowLeft size={15} />
        <span>Change email address</span>
      </button>

      <header className="auth-header">
        <p className="auth-eyebrow">
          {purpose === 'signup' ? 'EMAIL VERIFICATION' : 'RESET VERIFICATION'}
        </p>
        <h2 id="auth-modal-title" className="auth-title">
          Enter the <em>6-digit code.</em>
        </h2>
        <p className="auth-subtitle">
          Sent to <strong>{email}</strong>
        </p>
      </header>

      {notice && (
        <div className="auth-alert auth-alert--info" role="status">
          <Info size={16} />
          <span>{notice}</span>
        </div>
      )}

      <DemoOtpBanner
        code={demoOtp}
        onAutoFill={(code) => {
          setOtp(code);
          setError('');
        }}
      />

      {error && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={16} />
          <span>{error}</span>
        </div>
      )}

      <form className="auth-form" onSubmit={handleVerify} noValidate>
        <OtpInput
          value={otp}
          onChange={(next) => {
            setOtp(next);
            if (error) setError('');
          }}
          hasError={Boolean(error)}
          shakeKey={shakeKey}
          disabled={isSubmitting}
        />

        <div className="otp-meta">
          <span className={`otp-validity ${isExpired ? 'is-expired' : ''}`}>
            <Clock size={14} />
            <span>
              {isExpired
                ? 'Code expired'
                : `Valid for ${formatCountdown(validitySeconds)}`}
            </span>
          </span>

          <button
            type="button"
            className="otp-resend"
            disabled={resendSeconds > 0 || isResending}
            onClick={handleResend}
          >
            <RefreshCw size={13} />
            <span>
              {isResending
                ? 'Sending…'
                : resendSeconds > 0
                  ? `Resend in ${resendSeconds}s`
                  : 'Resend OTP'}
            </span>
          </button>
        </div>

        <button
          type="submit"
          className="fs-btn fs-btn--navy auth-submit"
          disabled={isSubmitting || isExpired}
        >
          {isSubmitting ? (
            <>
              <span className="auth-spinner" aria-hidden="true" />
              <span>Verifying…</span>
            </>
          ) : (
            <span>Verify Code</span>
          )}
        </button>
      </form>

      <p className="auth-footer">
        Remembered your password?{' '}
        <button
          type="button"
          className="auth-link"
          onClick={() => switchAuthView('login', { email })}
        >
          Back to Login
        </button>
      </p>
    </div>
  );
}
