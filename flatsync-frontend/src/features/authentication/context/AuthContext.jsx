import { createContext, useCallback, useEffect, useMemo, useState } from 'react';
import { setSessionExpiredHandler } from '../../../services/apiClient';
import { authService } from '../services/authService';

export const AuthContext = createContext(null);

const INITIAL_OTP_CONTEXT = {
  purpose: 'signup', // 'signup' | 'reset'
  email: '',
  expiresAt: null,
  resendCooldown: 60,
  demoOtp: null,
  notice: '',
};

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [isInitializing, setIsInitializing] = useState(true);
  const [isAuthModalOpen, setIsAuthModalOpen] = useState(false);
  const [authView, setAuthView] = useState('login');
  const [prefilledEmail, setPrefilledEmail] = useState('');
  const [draftFullName, setDraftFullName] = useState('');
  const [otpContext, setOtpContext] = useState(INITIAL_OTP_CONTEXT);
  const [resetToken, setResetToken] = useState('');
  const [activePlaceholder, setActivePlaceholder] = useState(null);
  const [toastMessage, setToastMessage] = useState('');

  // Restore session silently on page reload using the HttpOnly refresh cookie.
  // authService.restoreSession() deduplicates React 18 StrictMode double-mounts
  // so only ONE POST /api/v1/auth/refresh is sent per page load.
  useEffect(() => {
    let active = true;

    setSessionExpiredHandler(() => {
      if (active) {
        setUser(null);
        setActivePlaceholder(null);
      }
    });

    authService
      .restoreSession()
      .then((restoredUser) => {
        if (active && restoredUser) {
          setUser(restoredUser);
        }
      })
      .catch(() => {
        // Unauthenticated — leave user null
      })
      .finally(() => {
        if (active) {
          setIsInitializing(false);
        }
      });

    return () => {
      active = false;
      setSessionExpiredHandler(null);
    };
  }, []);

  const openAuthModal = useCallback((view = 'login', options = {}) => {
    setAuthView(view);
    if (options.email !== undefined) {
      setPrefilledEmail(options.email);
    }
    setIsAuthModalOpen(true);
  }, []);

  const closeAuthModal = useCallback(() => {
    setIsAuthModalOpen(false);
    setOtpContext((prev) => ({ ...prev, demoOtp: null, notice: '' }));
  }, []);

  const switchAuthView = useCallback((view, options = {}) => {
    if (options.email !== undefined) {
      setPrefilledEmail(options.email);
    }
    if (options.notice !== undefined) {
      setToastMessage(options.notice);
    } else {
      setToastMessage('');
    }
    setAuthView(view);
  }, []);

  const startOtpVerification = useCallback(
    ({ purpose, email, expiresAt, resendCooldown, demoOtp, notice = '', fullName = '' }) => {
      if (fullName) setDraftFullName(fullName);
      setPrefilledEmail(email);
      setOtpContext({
        purpose,
        email,
        expiresAt,
        resendCooldown: resendCooldown ?? 60,
        demoOtp: authService.isMockMode ? (demoOtp ?? null) : null,
        notice,
      });
      setToastMessage('');
      setAuthView('verify-otp');
      setIsAuthModalOpen(true);
    },
    []
  );

  const updateOtpState = useCallback((partial) => {
    setOtpContext((prev) => ({
      ...prev,
      ...partial,
      demoOtp: authService.isMockMode ? (partial.demoOtp ?? prev.demoOtp) : null,
    }));
  }, []);

  const completeResetOtp = useCallback(({ email, token }) => {
    setPrefilledEmail(email);
    setResetToken(token);
    setOtpContext(INITIAL_OTP_CONTEXT);
    setAuthView('reset-password');
  }, []);

  const loginSuccess = useCallback((loggedInUser) => {
    setUser(loggedInUser);
    setIsAuthModalOpen(false);
    setOtpContext(INITIAL_OTP_CONTEXT);
    setResetToken('');
    setDraftFullName('');
    setToastMessage('');
  }, []);

  const markOnboardingCompleted = useCallback(() => {
    setUser((prev) => (prev ? { ...prev, onboardingCompleted: true } : prev));
  }, []);

  const updateUserSummary = useCallback((partial) => {
    setUser((prev) => (prev ? { ...prev, ...partial } : prev));
  }, []);

  const clearSessionLocal = useCallback(() => {
    setUser(null);
    setActivePlaceholder(null);
    setResetToken('');
  }, []);

  const logout = useCallback(async () => {
    await authService.logout();
    setUser(null);
    setActivePlaceholder(null);
    setPrefilledEmail('');
    setResetToken('');
  }, []);

  const openPlaceholder = useCallback((section) => {
    setActivePlaceholder(section);
  }, []);

  const closePlaceholder = useCallback(() => {
    setActivePlaceholder(null);
  }, []);

  const value = useMemo(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      isInitializing,
      isMockMode: authService.isMockMode,
      isAuthModalOpen,
      authView,
      prefilledEmail,
      draftFullName,
      otpContext,
      resetToken,
      activePlaceholder,
      toastMessage,
      setToastMessage,
      openAuthModal,
      closeAuthModal,
      switchAuthView,
      startOtpVerification,
      updateOtpState,
      completeResetOtp,
      loginSuccess,
      markOnboardingCompleted,
      updateUserSummary,
      logout,
      clearSessionLocal,
      openPlaceholder,
      closePlaceholder,
    }),
    [
      user,
      isInitializing,
      isAuthModalOpen,
      authView,
      prefilledEmail,
      draftFullName,
      otpContext,
      resetToken,
      activePlaceholder,
      toastMessage,
      openAuthModal,
      closeAuthModal,
      switchAuthView,
      startOtpVerification,
      updateOtpState,
      completeResetOtp,
      loginSuccess,
      markOnboardingCompleted,
      updateUserSummary,
      logout,
      clearSessionLocal,
      openPlaceholder,
      closePlaceholder,
    ]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
