import { useCallback, useEffect, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { dashboardService } from '../services/dashboardService';

export function useDashboardFinancials({ initialData, refreshTick, userId }) {
  const { isAuthenticated } = useAuth();
  const [months, setMonths] = useState(6);
  const [scope, setScope] = useState('PERSONAL');
  const [data, setData] = useState(initialData || null);
  const [loading, setLoading] = useState(!initialData);
  const [switching, setSwitching] = useState(false);
  const [error, setError] = useState('');

  const abortRef = useRef(null);
  const seqRef = useRef(0);
  const monthsRef = useRef(months);
  const scopeRef = useRef(scope);
  monthsRef.current = months;
  scopeRef.current = scope;
  const lastInitialRef = useRef(null);
  const lastUserRef = useRef(userId);

  useEffect(() => {
    if (!isAuthenticated || lastUserRef.current !== userId) {
      abortRef.current?.abort();
      seqRef.current += 1;
      lastUserRef.current = userId;
      lastInitialRef.current = null;
      setData(null);
      setError('');
      setMonths(6);
      setScope('PERSONAL');
      setSwitching(false);
      setLoading(Boolean(isAuthenticated));
    }
  }, [isAuthenticated, userId]);

  useEffect(() => {
    if (isAuthenticated && initialData && lastInitialRef.current !== initialData) {
      lastInitialRef.current = initialData;
      setData(initialData);
      setLoading(false);
      setError('');
    }
  }, [isAuthenticated, initialData]);

  const fetchFinancial = useCallback(async ({ nextMonths = null, nextScope = null, isSwitch = false } = {}) => {
    if (!isAuthenticated) return;
    const m = nextMonths !== null ? nextMonths : monthsRef.current;
    const s = nextScope !== null ? nextScope : scopeRef.current;
    abortRef.current?.abort();
    const ac = new AbortController();
    abortRef.current = ac;
    const seq = ++seqRef.current;
    if (isSwitch) setSwitching(true);
    else setLoading(true);
    try {
      const res = await dashboardService.getFinancial({
        months: m,
        scope: s,
        signal: ac.signal,
      });
      if (seq !== seqRef.current) return;
      setData(res || null);
      setError('');
    } catch (err) {
      if (err?.name === 'AbortError' || seq !== seqRef.current) return;
      setError(err?.message || 'Unable to load financial overview.');
    } finally {
      if (seq === seqRef.current) {
        setLoading(false);
        setSwitching(false);
      }
    }
  }, [isAuthenticated]);

  useEffect(() => {
    if (refreshTick > 0) {
      fetchFinancial({ isSwitch: false });
    }
  }, [refreshTick, fetchFinancial]);

  const changeMonths = useCallback((nextMonths) => {
    if (nextMonths === monthsRef.current) return;
    monthsRef.current = nextMonths;
    setMonths(nextMonths);
    fetchFinancial({ nextMonths, nextScope: scopeRef.current, isSwitch: true });
  }, [fetchFinancial]);

  const changeScope = useCallback((nextScope) => {
    if (nextScope === scopeRef.current) return;
    scopeRef.current = nextScope;
    setScope(nextScope);
    fetchFinancial({ nextMonths: monthsRef.current, nextScope, isSwitch: true });
  }, [fetchFinancial]);

  useEffect(() => () => abortRef.current?.abort(), []);

  return {
    data,
    months,
    scope,
    loading,
    switching,
    error,
    changeMonths,
    changeScope,
    refetch: fetchFinancial,
  };
}
