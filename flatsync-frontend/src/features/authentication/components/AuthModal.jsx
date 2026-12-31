import { useCallback, useEffect, useRef, useState } from 'react';
import { X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { useAuth } from '../hooks/useAuth';
import { AuthVisualPanel } from './AuthVisualPanel';
import { LoginForm } from '../pages/LoginForm';
import { SignUpForm } from '../pages/SignUpForm';
import { OtpVerificationForm } from '../pages/OtpVerificationForm';
import { ForgotPasswordForm } from '../pages/ForgotPasswordForm';
import { ResetPasswordForm } from '../pages/ResetPasswordForm';
import '../styles/auth.css';

export function AuthModal() {
  const { isAuthModalOpen, authView, closeAuthModal } = useAuth();
  const [isRendered, setIsRendered] = useState(isAuthModalOpen);
  const [isClosing, setIsClosing] = useState(false);
  const shellRef = useRef(null);
  const closeTimerRef = useRef(null);

  // Manage smooth open/close exit animation
  useEffect(() => {
    if (isAuthModalOpen) {
      if (closeTimerRef.current) clearTimeout(closeTimerRef.current);
      setIsRendered(true);
      setIsClosing(false);
    } else if (isRendered) {
      setIsClosing(true);
      closeTimerRef.current = setTimeout(() => {
        setIsRendered(false);
        setIsClosing(false);
      }, 190);
    }
    return () => {
      if (closeTimerRef.current) clearTimeout(closeTimerRef.current);
    };
  }, [isAuthModalOpen, isRendered]);

  const handleClose = useCallback(() => {
    closeAuthModal();
  }, [closeAuthModal]);

  useScrollLock(isRendered);

  useEffect(() => {
    if (!isRendered) return undefined;

    const previousFocus = document.activeElement;

    const handleKeyDown = (event) => {
      if (event.key === 'Escape') handleClose();
    };

    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('keydown', handleKeyDown);
      if (previousFocus instanceof HTMLElement) {
        previousFocus.focus();
      }
    };
  }, [isRendered, handleClose]);

  if (!isRendered) return null;

  const renderView = () => {
    switch (authView) {
      case 'signup':
        return <SignUpForm key="signup" />;
      case 'verify-otp':
        return <OtpVerificationForm key="verify-otp" />;
      case 'forgot-password':
        return <ForgotPasswordForm key="forgot-password" />;
      case 'reset-password':
        return <ResetPasswordForm key="reset-password" />;
      case 'login':
      default:
        return <LoginForm key="login" />;
    }
  };

  return (
    <div
      className={`auth-backdrop ${isClosing ? 'is-closing' : ''}`}
      role="dialog"
      aria-modal="true"
      aria-labelledby="auth-modal-title"
      onClick={(event) => {
        if (event.target === event.currentTarget) handleClose();
      }}
    >
      <div ref={shellRef} className="auth-shell" tabIndex={-1}>
        <AuthVisualPanel activeView={authView} />

        <div className="auth-panel">
          <button
            type="button"
            className="auth-close"
            onClick={handleClose}
            aria-label="Close authentication dialog"
          >
            <X size={18} strokeWidth={1.9} />
          </button>

          {renderView()}
        </div>
      </div>
    </div>
  );
}
