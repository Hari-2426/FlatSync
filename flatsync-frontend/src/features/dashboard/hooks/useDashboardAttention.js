import { useCallback, useEffect, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { dashboardService } from '../services/dashboardService';

export function useDashboardAttention({ initialData, refreshTick, userId }) {
  const { isAuthenticated } = useAuth();
  const [data, setData] = useState(initialData || null);
  const [expanded, setExpanded] = useState(false);
  const [loading, setLoading] = useState(!initialData);
  const [error, setError] = useState('');

  const abortRef = useRef(null);
  const seqRef = useRef(0);
  const expandedRef = useRef(expanded);
  expandedRef.current = expanded;
  const lastInitialRef = useRef(null);
  const lastUserRef = useRef(userId);

  useEffect(() => {
    if (!isAuthenticated || lastUserRef.current !== userId) {
      abortRef.current?.abort();
      seqRef.current += 1;
      lastUserRef.current = userId;
      lastInitialRef.current = null;
      setData(null);
      setExpanded(false);
      setError('');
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

  const fetchAttention = useCallback(async ({ expandOverride = null } = {}) => {
    if (!isAuthenticated) return;
    const useExpand = expandOverride !== null ? expandOverride : expandedRef.current;
    abortRef.current?.abort();
    const ac = new AbortController();
    abortRef.current = ac;
    const seq = ++seqRef.current;
    setLoading(true);
    try {
      const res = await dashboardService.getAttention({
        page: 0,
        size: useExpand ? 50 : 5,
        expand: useExpand,
        signal: ac.signal,
      });
      if (seq !== seqRef.current) return;
      setData(res || null);
      setError('');
    } catch (err) {
      if (err?.name === 'AbortError' || seq !== seqRef.current) return;
      setError(err?.message || 'Unable to load pending actions.');
    } finally {
      if (seq === seqRef.current) setLoading(false);
    }
  }, [isAuthenticated]);

  useEffect(() => {
    if (refreshTick > 0) {
      fetchAttention();
    }
  }, [refreshTick, fetchAttention]);

  const toggleExpand = useCallback(() => {
    const next = !expandedRef.current;
    setExpanded(next);
    fetchAttention({ expandOverride: next });
  }, [fetchAttention]);

  const removeItemOptimistically = useCallback((id) => {
    setData((prev) => {
      if (!prev) return prev;
      const items = (prev.items || []).filter((i) => i.id !== id);
      const totalCount = Math.max(0, (prev.totalCount || 0) - 1);
      return {
        ...prev,
        items,
        totalCount,
        remainingCount: Math.max(0, totalCount - items.length),
        hasMore: totalCount > items.length,
      };
    });
  }, []);

  useEffect(() => () => abortRef.current?.abort(), []);

  return {
    data,
    items: data?.items || [],
    totalCount: data?.totalCount ?? 0,
    hasMore: Boolean(data?.hasMore),
    expanded,
    loading,
    error,
    toggleExpand,
    refetch: fetchAttention,
    removeItemOptimistically,
  };
}
