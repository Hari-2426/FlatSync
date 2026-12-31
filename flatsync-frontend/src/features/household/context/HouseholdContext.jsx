import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { householdService } from '../services/householdService';
import { householdInvitationService } from '../services/householdInvitationService';
import { householdJoinRequestService } from '../services/householdJoinRequestService';
import { householdMemberService } from '../services/householdMemberService';

const HouseholdContext = createContext(null);

export function HouseholdProvider({ children }) {
  const { isAuthenticated, user } = useAuth();
  const [household, setHousehold] = useState(null);
  const [pendingInvitations, setPendingInvitations] = useState([]);
  const [myJoinRequests, setMyJoinRequests] = useState([]);
  const [pendingTransfer, setPendingTransfer] = useState(null);
  const [loading, setLoading] = useState(false);
  const [loaded, setLoaded] = useState(false);
  const [toast, setToast] = useState(null);

  const loadedUserRef = useRef(null);
  const toastTimerRef = useRef(null);

  const showToast = useCallback((message, variant = 'info') => {
    setToast({ message, variant });
    clearTimeout(toastTimerRef.current);
    toastTimerRef.current = setTimeout(() => setToast(null), 3800);
  }, []);

  const refreshHousehold = useCallback(async () => {
    if (!isAuthenticated) return null;
    setLoading(true);
    try {
      const [hh, invs, reqs, xfer] = await Promise.all([
        householdService.getMine().catch(() => null),
        householdInvitationService.listMyPending().catch(() => []),
        householdJoinRequestService.listMyPending().catch(() => []),
        householdMemberService.getPendingTransfer().catch(() => null),
      ]);
      setHousehold(hh || null);
      setPendingInvitations(Array.isArray(invs) ? invs : []);
      setMyJoinRequests(Array.isArray(reqs) ? reqs : []);
      setPendingTransfer(xfer || null);
      setLoaded(true);
      return hh || null;
    } finally {
      setLoading(false);
    }
  }, [isAuthenticated]);

  useEffect(() => {
    if (!isAuthenticated) {
      loadedUserRef.current = null;
      setHousehold(null);
      setPendingInvitations([]);
      setMyJoinRequests([]);
      setPendingTransfer(null);
      setLoaded(false);
      return;
    }
    const uid = user?.id || 'auth';
    if (loadedUserRef.current !== uid) {
      loadedUserRef.current = uid;
      refreshHousehold();
    }
  }, [isAuthenticated, user?.id, refreshHousehold]);

  useEffect(() => () => clearTimeout(toastTimerRef.current), []);

  const isAdmin = household?.myRole === 'ADMIN';
  const hasVacancy = Boolean(household && household.availableSpaces > 0);

  const value = useMemo(() => ({
    household,
    setHousehold,
    pendingInvitations,
    myJoinRequests,
    pendingTransfer,
    loading,
    loaded,
    isAdmin,
    hasVacancy,
    toast,
    showToast,
    refreshHousehold,
  }), [
    household,
    pendingInvitations,
    myJoinRequests,
    pendingTransfer,
    loading,
    loaded,
    isAdmin,
    hasVacancy,
    toast,
    showToast,
    refreshHousehold,
  ]);

  return (
    <HouseholdContext.Provider value={value}>
      {children}
      {toast && (
        <div className={`hh-toast ${toast.variant === 'error' ? 'is-error' : ''}`} role="status">
          {toast.message}
        </div>
      )}
    </HouseholdContext.Provider>
  );
}

export function useHouseholdContext() {
  const ctx = useContext(HouseholdContext);
  if (!ctx) {
    throw new Error('useHouseholdContext must be used inside HouseholdProvider');
  }
  return ctx;
}
