import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import {
  adminRequest,
  clearAdminAccessToken,
  restoreAdminSession,
  setAdminAccessToken,
  setAdminSessionExpiredHandler,
} from '../services/adminApiClient';

const AdminAuthContext = createContext(null);

export function AdminAuthProvider({ children }) {
  const [admin, setAdmin] = useState(null);
  const [mustChangePassword, setMustChangePassword] = useState(false);
  const [isInitializing, setIsInitializing] = useState(true);
  const [toast, setToast] = useState(null);
  const initRanRef = useRef(false);
  const toastTimerRef = useRef(null);

  const showToast = useCallback((message, variant = 'info') => {
    setToast({ message, variant });
    clearTimeout(toastTimerRef.current);
    toastTimerRef.current = setTimeout(() => setToast(null), 4000);
  }, []);

  const clearAuth = useCallback(() => {
    clearAdminAccessToken();
    setAdmin(null);
    setMustChangePassword(false);
  }, []);

  useEffect(() => {
    setAdminSessionExpiredHandler(clearAuth);
    return () => setAdminSessionExpiredHandler(null);
  }, [clearAuth]);

  useEffect(() => {
    if (initRanRef.current) return;
    initRanRef.current = true;
    restoreAdminSession()
      .then((data) => {
        if (data?.admin) {
          setAdmin(data.admin);
          setMustChangePassword(Boolean(data.mustChangePassword || data.admin.mustChangePassword));
        }
      })
      .finally(() => setIsInitializing(false));
  }, []);

  const completeOtpLogin = useCallback((sessionData) => {
    if (sessionData?.accessToken) {
      setAdminAccessToken(sessionData.accessToken);
    }
    setAdmin(sessionData?.admin || null);
    setMustChangePassword(Boolean(sessionData?.mustChangePassword || sessionData?.admin?.mustChangePassword));
  }, []);

  const refreshMe = useCallback(async () => {
    const me = await adminRequest('/admin/auth/me');
    setAdmin(me || null);
    setMustChangePassword(Boolean(me?.mustChangePassword));
    return me;
  }, []);

  const logout = useCallback(async () => {
    try {
      await adminRequest('/admin/auth/logout', { method: 'POST', auth: false });
    } catch {
      // Clear local state regardless
    } finally {
      clearAuth();
    }
  }, [clearAuth]);

  const value = useMemo(() => ({
    admin,
    role: admin?.role || null,
    isSuperAdmin: admin?.role === 'SUPER_ADMIN',
    isAuthenticated: Boolean(admin),
    mustChangePassword,
    isInitializing,
    completeOtpLogin,
    refreshMe,
    logout,
    clearAuth,
    showToast,
  }), [admin, mustChangePassword, isInitializing, completeOtpLogin, refreshMe, logout, clearAuth, showToast]);

  return (
    <AdminAuthContext.Provider value={value}>
      {children}
      {toast && (
        <div className={`ad-toast ${toast.variant === 'error' ? 'is-error' : ''}`} role="status">
          {toast.message}
        </div>
      )}
    </AdminAuthContext.Provider>
  );
}

export function useAdminAuth() {
  const ctx = useContext(AdminAuthContext);
  if (!ctx) throw new Error('useAdminAuth must be used inside AdminAuthProvider');
  return ctx;
}
