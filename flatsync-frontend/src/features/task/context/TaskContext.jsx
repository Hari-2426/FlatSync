import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { useHousehold } from '../../household/hooks/useHousehold';
import { websocketService } from '../../messaging/services/websocketService';
import { taskService } from '../services/taskService';
import { taskRotationService } from '../../taskrotation/services/taskRotationService';
import { taskSwapService } from '../../taskswap/services/taskSwapService';

const TaskContext = createContext(null);

export function TaskProvider({ children }) {
  const { isAuthenticated } = useAuth();
  const { household } = useHousehold();

  const [tasks, setTasks] = useState([]);
  const [summary, setSummary] = useState(null);
  const [schedules, setSchedules] = useState([]);
  const [swaps, setSwaps] = useState([]);
  const [loading, setLoading] = useState(false);
  const [refreshTick, setRefreshTick] = useState(0);
  const [toast, setToast] = useState(null);
  const [activeFilters, setActiveFilters] = useState({
    scope: 'MINE',
    status: '',
    category: '',
    priority: '',
    assigneeUserId: '',
    overdueOnly: false,
    search: '',
    sort: 'DUE_ASC',
  });

  const toastTimerRef = useRef(null);
  const filtersRef = useRef(activeFilters);
  filtersRef.current = activeFilters;

  const showToast = useCallback((message, { variant = 'info', undoLabel = null, onUndo = null } = {}) => {
    setToast({ message, variant, undoLabel, onUndo });
    clearTimeout(toastTimerRef.current);
    toastTimerRef.current = setTimeout(() => setToast(null), onUndo ? 5500 : 3800);
  }, []);

  const dismissToast = useCallback(() => {
    clearTimeout(toastTimerRef.current);
    setToast(null);
  }, []);

  const refreshTasks = useCallback(async (overrideFilters = null) => {
    if (!isAuthenticated || !household?.id) {
      setTasks([]);
      setSummary(null);
      return;
    }
    const f = overrideFilters || filtersRef.current;
    setLoading(true);
    try {
      const res = await taskService.list({
        scope: f.scope,
        status: f.status || undefined,
        category: f.category || undefined,
        priority: f.priority || undefined,
        assigneeUserId: f.assigneeUserId || undefined,
        overdueOnly: f.overdueOnly ? 'true' : undefined,
        search: f.search || undefined,
        sort: f.sort || 'DUE_ASC',
      });
      setTasks(Array.isArray(res?.items) ? res.items : []);
      setSummary(res?.summary || null);
    } catch {
      // Non-fatal
    } finally {
      setLoading(false);
    }
  }, [isAuthenticated, household?.id]);

  const refreshSchedules = useCallback(async () => {
    if (!isAuthenticated || !household?.id) {
      setSchedules([]);
      return;
    }
    try {
      const list = await taskRotationService.list();
      setSchedules(Array.isArray(list) ? list : []);
    } catch {
      // Non-fatal
    }
  }, [isAuthenticated, household?.id]);

  const refreshSwaps = useCallback(async () => {
    if (!isAuthenticated || !household?.id) {
      setSwaps([]);
      return;
    }
    try {
      const list = await taskSwapService.list();
      setSwaps(Array.isArray(list) ? list : []);
    } catch {
      // Non-fatal
    }
  }, [isAuthenticated, household?.id]);

  const refreshAll = useCallback(async () => {
    await Promise.all([refreshTasks(), refreshSchedules(), refreshSwaps()]);
    setRefreshTick((n) => n + 1);
  }, [refreshTasks, refreshSchedules, refreshSwaps]);

  // Listen to private real-time task state sync events on the EXISTING STOMP connection
  // (independent of muted notification preferences!)
  useEffect(() => {
    if (!isAuthenticated || !household?.id) return undefined;
    const unsub = websocketService.addListener('/user/queue/task-updates', (ev) => {
      if (!ev?.householdId || ev.householdId === household.id) {
        refreshAll();
      }
    });
    return () => unsub();
  }, [isAuthenticated, household?.id, refreshAll]);

  useEffect(() => () => clearTimeout(toastTimerRef.current), []);

  const value = useMemo(() => ({
    tasks,
    summary,
    schedules,
    swaps,
    loading,
    refreshTick,
    activeFilters,
    setActiveFilters,
    toast,
    showToast,
    dismissToast,
    refreshTasks,
    refreshSchedules,
    refreshSwaps,
    refreshAll,
  }), [
    tasks,
    summary,
    schedules,
    swaps,
    loading,
    refreshTick,
    activeFilters,
    toast,
    showToast,
    dismissToast,
    refreshTasks,
    refreshSchedules,
    refreshSwaps,
    refreshAll,
  ]);

  return (
    <TaskContext.Provider value={value}>
      {children}
      {toast && (
        <div className={`tk-toast ${toast.variant === 'error' ? 'is-error' : ''}`} role="status">
          <span>{toast.message}</span>
          {toast.onUndo && (
            <button
              type="button"
              className="tk-toast__undo"
              onClick={() => {
                const fn = toast.onUndo;
                dismissToast();
                fn();
              }}
            >
              {toast.undoLabel || 'Undo'}
            </button>
          )}
        </div>
      )}
    </TaskContext.Provider>
  );
}

export function useTaskContext() {
  const ctx = useContext(TaskContext);
  if (!ctx) {
    throw new Error('useTaskContext must be used inside TaskProvider');
  }
  return ctx;
}
