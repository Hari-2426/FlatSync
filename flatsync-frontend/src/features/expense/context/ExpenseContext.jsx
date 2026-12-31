import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { useHousehold } from '../../household/hooks/useHousehold';
import { websocketService } from '../../messaging/services/websocketService';
import { expenseService } from '../services/expenseService';
import { balanceService } from '../../balance/services/balanceService';
import { settlementService } from '../../settlement/services/settlementService';

const ExpenseContext = createContext(null);

export function ExpenseProvider({ children }) {
  const { isAuthenticated } = useAuth();
  const { household } = useHousehold();

  const [summary, setSummary] = useState(null);
  const [expenses, setExpenses] = useState([]);
  const [nextCursor, setNextCursor] = useState(null);
  const [hasMore, setHasMore] = useState(false);
  const [balances, setBalances] = useState(null);
  const [settlements, setSettlements] = useState([]);
  const [loading, setLoading] = useState(false);
  const [refreshTick, setRefreshTick] = useState(0);
  const [toast, setToast] = useState(null);
  const [filters, setFilters] = useState({
    search: '',
    month: '',
    category: '',
    memberUserId: '',
    fromDate: '',
    toDate: '',
    mineOnly: false,
    includeReversed: false,
  });

  const filtersRef = useRef(filters);
  filtersRef.current = filters;
  const toastTimerRef = useRef(null);

  const showToast = useCallback((message, variant = 'info') => {
    setToast({ message, variant });
    clearTimeout(toastTimerRef.current);
    toastTimerRef.current = setTimeout(() => setToast(null), 4000);
  }, []);

  const refreshExpenses = useCallback(async (overrideFilters = null, { append = false, cursor = null } = {}) => {
    if (!isAuthenticated || !household?.id) {
      setExpenses([]);
      setSummary(null);
      setNextCursor(null);
      setHasMore(false);
      return;
    }
    const f = overrideFilters || filtersRef.current;
    if (!append) setLoading(true);
    try {
      const res = await expenseService.list({
        search: f.search || undefined,
        month: f.month || undefined,
        category: f.category || undefined,
        memberUserId: f.memberUserId || undefined,
        fromDate: f.fromDate || undefined,
        toDate: f.toDate || undefined,
        mineOnly: f.mineOnly ? 'true' : undefined,
        includeReversed: f.includeReversed ? 'true' : undefined,
        cursor: cursor || undefined,
        limit: 25,
      });
      setSummary(res || null);
      setExpenses((prev) => (append ? [...prev, ...(res?.items || [])] : (res?.items || [])));
      setNextCursor(res?.nextCursor || null);
      setHasMore(Boolean(res?.hasMore));
    } catch {
      // Non-fatal
    } finally {
      setLoading(false);
    }
  }, [isAuthenticated, household?.id]);

  const refreshBalances = useCallback(async () => {
    if (!isAuthenticated || !household?.id) {
      setBalances(null);
      return;
    }
    try {
      const b = await balanceService.getMe();
      setBalances(b || null);
    } catch {
      // Non-fatal
    }
  }, [isAuthenticated, household?.id]);

  const refreshSettlements = useCallback(async (status = 'ALL') => {
    if (!isAuthenticated || !household?.id) {
      setSettlements([]);
      return;
    }
    try {
      const list = await settlementService.list(status);
      setSettlements(Array.isArray(list) ? list : []);
    } catch {
      // Non-fatal
    }
  }, [isAuthenticated, household?.id]);

  const refreshAll = useCallback(async () => {
    await Promise.all([refreshExpenses(), refreshBalances(), refreshSettlements()]);
    setRefreshTick((n) => n + 1);
  }, [refreshExpenses, refreshBalances, refreshSettlements]);

  // Listen to private real-time balance/expense sync events on existing single STOMP connection
  useEffect(() => {
    if (!isAuthenticated || !household?.id) return undefined;
    const unsub = websocketService.addListener('/user/queue/expense-updates', (ev) => {
      if (!ev?.householdId || ev.householdId === household.id) {
        refreshAll();
      }
    });
    const unsubStatus = websocketService.addStatusListener((st) => {
      if (st === 'restored') refreshAll();
    });
    return () => {
      unsub();
      unsubStatus();
    };
  }, [isAuthenticated, household?.id, refreshAll]);

  useEffect(() => () => clearTimeout(toastTimerRef.current), []);

  const value = useMemo(() => ({
    summary,
    expenses,
    nextCursor,
    hasMore,
    balances,
    settlements,
    loading,
    refreshTick,
    filters,
    setFilters,
    showToast,
    refreshExpenses,
    refreshBalances,
    refreshSettlements,
    refreshAll,
  }), [
    summary,
    expenses,
    nextCursor,
    hasMore,
    balances,
    settlements,
    loading,
    refreshTick,
    filters,
    showToast,
    refreshExpenses,
    refreshBalances,
    refreshSettlements,
    refreshAll,
  ]);

  return (
    <ExpenseContext.Provider value={value}>
      {children}
      {toast && (
        <div className={`ex-toast ${toast.variant === 'error' ? 'is-error' : ''}`} role="status">
          {toast.message}
        </div>
      )}
    </ExpenseContext.Provider>
  );
}

export function useExpenseContext() {
  const ctx = useContext(ExpenseContext);
  if (!ctx) throw new Error('useExpenseContext must be used inside ExpenseProvider');
  return ctx;
}
