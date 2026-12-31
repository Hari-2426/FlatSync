import { createContext, useCallback, useContext, useMemo, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../features/authentication/hooks/useAuth';
import { useAppProfile } from './AppProfileContext';
import { LogoutConfirmationModal } from '../components/modals/LogoutConfirmationModal';

const LogoutModalContext = createContext(null);

/**
 * Global logout confirmation provider mounted inside AppLayout.
 * Guarantees every "Log out" button anywhere in the authenticated app opens
 * ONE unified confirmation modal, shows an unsaved-changes warning if a profile
 * editor is dirty, prevents duplicate logout requests, and cleanly clears auth
 * + cached profile/avatar state on success.
 */
export function LogoutModalProvider({ children }) {
  const navigate = useNavigate();
  const { logout } = useAuth();
  const { clearProfileState } = useAppProfile();

  const [isOpen, setIsOpen] = useState(false);
  const [isLoggingOut, setIsLoggingOut] = useState(false);
  const [error, setError] = useState('');
  const [hasUnsavedChanges, setHasUnsavedChanges] = useState(false);
  const inFlightRef = useRef(false);

  const openLogoutModal = useCallback(() => {
    setError('');
    setIsOpen(true);
  }, []);

  const closeLogoutModal = useCallback(() => {
    if (inFlightRef.current) return;
    setIsOpen(false);
    setError('');
  }, []);

  const confirmLogout = useCallback(async () => {
    if (inFlightRef.current) return;
    inFlightRef.current = true;
    setIsLoggingOut(true);
    setError('');

    try {
      await logout();
      clearProfileState?.();
      setHasUnsavedChanges(false);
      setIsOpen(false);
      navigate('/', { replace: true });
    } catch (err) {
      setError(err?.message || 'Could not log out right now. Please try again.');
    } finally {
      inFlightRef.current = false;
      setIsLoggingOut(false);
    }
  }, [logout, clearProfileState, navigate]);

  const value = useMemo(
    () => ({
      openLogoutModal,
      closeLogoutModal,
      setHasUnsavedChanges,
      hasUnsavedChanges,
      isLogoutModalOpen: isOpen,
    }),
    [openLogoutModal, closeLogoutModal, hasUnsavedChanges, isOpen]
  );

  return (
    <LogoutModalContext.Provider value={value}>
      {children}
      <LogoutConfirmationModal
        isOpen={isOpen}
        hasUnsavedChanges={hasUnsavedChanges}
        isLoggingOut={isLoggingOut}
        error={error}
        onCancel={closeLogoutModal}
        onConfirm={confirmLogout}
      />
    </LogoutModalContext.Provider>
  );
}

export function useLogout() {
  const ctx = useContext(LogoutModalContext);
  if (!ctx) {
    throw new Error('useLogout must be used inside LogoutModalProvider');
  }
  return ctx;
}
