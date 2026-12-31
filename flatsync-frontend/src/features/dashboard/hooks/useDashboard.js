import { useCallback, useEffect, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { websocketService } from '../../messaging/services/websocketService';
import { dashboardService } from '../services/dashboardService';

/**
 * Coordinates initial single-request dashboard bootstrap plus targeted
 * section refreshes driven by the existing shared STOMP WebSocket connection.
 */
export function useDashboard() {
  const { isAuthenticated, user } = useAuth();

  const [summary, setSummary] = useState(null);
  const [summaryLoading, setSummaryLoading] = useState(true);
  const [summaryError, setSummaryError] = useState('');

  const [initialAttention, setInitialAttention] = useState(null);
  const [initialFinancial, setInitialFinancial] = useState(null);
  const [initialPlanner, setInitialPlanner] = useState(null);
  const [bootstrapLoading, setBootstrapLoading] = useState(true);

  const [attentionTick, setAttentionTick] = useState(0);
  const [financialTick, setFinancialTick] = useState(0);
  const [plannerTick, setPlannerTick] = useState(0);

  const loadedUserRef = useRef(null);
  const summarySeqRef = useRef(0);
  const summaryAbortRef = useRef(null);
  const debounceTimersRef = useRef({});

  const resetAll = useCallback(() => {
    summaryAbortRef.current?.abort();
    Object.values(debounceTimersRef.current).forEach(clearTimeout);
    debounceTimersRef.current = {};
    loadedUserRef.current = null;
    setSummary(null);
    setInitialAttention(null);
    setInitialFinancial(null);
    setInitialPlanner(null);
    setSummaryError('');
    setSummaryLoading(false);
    setBootstrapLoading(false);
  }, []);

  const refreshSummary = useCallback(async () => {
    if (!isAuthenticated) return;
    summaryAbortRef.current?.abort();
    const ac = new AbortController();
    summaryAbortRef.current = ac;
    const seq = ++summarySeqRef.current;
    try {
      const data = await dashboardService.getSummary({ signal: ac.signal });
      if (seq !== summarySeqRef.current) return;
      setSummary(data || null);
      setSummaryError('');
    } catch (err) {
      if (err?.name === 'AbortError' || seq !== summarySeqRef.current) return;
      setSummaryError(err?.message || 'Unable to load daily summary.');
    } finally {
      if (seq === summarySeqRef.current) setSummaryLoading(false);
    }
  }, [isAuthenticated]);

  const scheduleRefresh = useCallback((channel, fn, delay = 260) => {
    clearTimeout(debounceTimersRef.current[channel]);
    debounceTimersRef.current[channel] = setTimeout(() => {
      fn();
    }, delay);
  }, []);

  const triggerAttentionRefresh = useCallback(() => {
    setAttentionTick((n) => n + 1);
  }, []);

  const triggerFinancialRefresh = useCallback(() => {
    setFinancialTick((n) => n + 1);
  }, []);

  const triggerPlannerRefresh = useCallback(() => {
    setPlannerTick((n) => n + 1);
  }, []);

  const loadInitial = useCallback(async () => {
    if (!isAuthenticated) return;
    setBootstrapLoading(true);
    setSummaryLoading(true);
    setSummaryError('');
    try {
      const data = await dashboardService.getDashboard({ months: 6, scope: 'PERSONAL' });
      setSummary(data?.summary || null);
      setInitialAttention(data?.attention || null);
      setInitialFinancial(data?.financial || null);
      setInitialPlanner(data?.planner || null);
    } catch (err) {
      setSummaryError(err?.message || 'Unable to load dashboard right now.');
    } finally {
      setSummaryLoading(false);
      setBootstrapLoading(false);
    }
  }, [isAuthenticated]);

  // Initial load once per authenticated user (prevents duplicate StrictMode waterfalls)
  useEffect(() => {
    if (!isAuthenticated || !user?.id) {
      resetAll();
      return undefined;
    }
    if (loadedUserRef.current !== user.id) {
      resetAll();
      loadedUserRef.current = user.id;
      loadInitial();
    }
    return undefined;
  }, [isAuthenticated, user?.id, loadInitial, resetAll]);

  // Subscribe to existing shared STOMP connection with targeted debounced invalidation
  useEffect(() => {
    if (!isAuthenticated || !user?.id) return undefined;

    const unsubExpense = websocketService.addListener('/user/queue/expense-updates', () => {
      scheduleRefresh('financial', () => {
        triggerFinancialRefresh();
        triggerAttentionRefresh();
        refreshSummary();
      });
    });

    const unsubTask = websocketService.addListener('/user/queue/task-updates', () => {
      scheduleRefresh('task', () => {
        triggerPlannerRefresh();
        triggerAttentionRefresh();
        refreshSummary();
      });
    });

    const unsubConv = websocketService.addListener('/user/queue/conversations', () => {
      scheduleRefresh('conv', () => {
        triggerAttentionRefresh();
        refreshSummary();
      });
    });

    const unsubNotif = websocketService.addListener('/user/queue/notifications', (payload) => {
      const type = String(payload?.type || payload?.notificationType || '');
      scheduleRefresh('notif', () => {
        triggerAttentionRefresh();
        refreshSummary();
        if (/HOUSEHOLD|ADMIN_TRANSFER|MEMBER/i.test(type)) {
          triggerFinancialRefresh();
          triggerPlannerRefresh();
        } else if (/EXPENSE|SETTLEMENT/i.test(type)) {
          triggerFinancialRefresh();
        } else if (/TASK|SWAP/i.test(type)) {
          triggerPlannerRefresh();
        }
      });
    });

    const unsubStatus = websocketService.addStatusListener((st) => {
      if (st === 'restored') {
        scheduleRefresh('restore', () => {
          triggerAttentionRefresh();
          triggerFinancialRefresh();
          triggerPlannerRefresh();
          refreshSummary();
        }, 180);
      }
    });

    return () => {
      unsubExpense();
      unsubTask();
      unsubConv();
      unsubNotif();
      unsubStatus();
      Object.values(debounceTimersRef.current).forEach(clearTimeout);
    };
  }, [
    isAuthenticated,
    user?.id,
    scheduleRefresh,
    refreshSummary,
    triggerAttentionRefresh,
    triggerFinancialRefresh,
    triggerPlannerRefresh,
  ]);

  return {
    summary,
    summaryLoading,
    summaryError,
    bootstrapLoading,
    initialAttention,
    initialFinancial,
    initialPlanner,
    attentionTick,
    financialTick,
    plannerTick,
    refreshSummary,
    triggerAttentionRefresh,
    triggerFinancialRefresh,
    triggerPlannerRefresh,
    retryBootstrap: loadInitial,
  };
}
