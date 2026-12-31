import { useCallback, useEffect, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { dashboardService } from '../services/dashboardService';
import { addDaysIso } from '../utils/dashboardFormatters';

function pickDefaultDate(planner) {
  if (!planner?.days?.length) return null;
  const todayMatch = planner.days.find((d) => d.today);
  return todayMatch ? todayMatch.date : planner.days[0].date;
}

export function useWeeklyPlanner({ initialData, refreshTick, userId }) {
  const { isAuthenticated } = useAuth();
  const [data, setData] = useState(initialData || null);
  const [selectedDate, setSelectedDate] = useState(null);
  const [weekStart, setWeekStart] = useState(initialData?.weekStart || null);
  const [loading, setLoading] = useState(!initialData);
  const [error, setError] = useState('');

  const abortRef = useRef(null);
  const seqRef = useRef(0);
  const weekStartRef = useRef(weekStart);
  const selectedDateRef = useRef(selectedDate);
  weekStartRef.current = weekStart;
  selectedDateRef.current = selectedDate;
  const lastInitialRef = useRef(null);
  const lastUserRef = useRef(userId);

  useEffect(() => {
    if (!isAuthenticated || lastUserRef.current !== userId) {
      abortRef.current?.abort();
      seqRef.current += 1;
      lastUserRef.current = userId;
      lastInitialRef.current = null;
      setData(null);
      setSelectedDate(null);
      setWeekStart(null);
      setError('');
      setLoading(Boolean(isAuthenticated));
    }
  }, [isAuthenticated, userId]);

  useEffect(() => {
    if (isAuthenticated && initialData && lastInitialRef.current !== initialData) {
      lastInitialRef.current = initialData;
      setData(initialData);
      setWeekStart(initialData.weekStart || null);
      setSelectedDate(pickDefaultDate(initialData));
      setLoading(false);
      setError('');
    }
  }, [isAuthenticated, initialData]);

  const fetchWeek = useCallback(async (targetWeekStart = null, { keepSelection = false } = {}) => {
    if (!isAuthenticated) return;
    abortRef.current?.abort();
    const ac = new AbortController();
    abortRef.current = ac;
    const seq = ++seqRef.current;
    setLoading(true);
    try {
      const res = await dashboardService.getPlanner({
        weekStart: targetWeekStart || undefined,
        signal: ac.signal,
      });
      if (seq !== seqRef.current) return;
      setData(res || null);
      const nextWs = res?.weekStart || targetWeekStart || null;
      weekStartRef.current = nextWs;
      setWeekStart(nextWs);
      if (!keepSelection) {
        const picked = pickDefaultDate(res);
        selectedDateRef.current = picked;
        setSelectedDate(picked);
      } else if (res?.days?.length && !res.days.some((d) => d.date === selectedDateRef.current)) {
        const picked = pickDefaultDate(res);
        selectedDateRef.current = picked;
        setSelectedDate(picked);
      }
      setError('');
    } catch (err) {
      if (err?.name === 'AbortError' || seq !== seqRef.current) return;
      setError(err?.message || 'Unable to load weekly planner.');
    } finally {
      if (seq === seqRef.current) setLoading(false);
    }
  }, [isAuthenticated]);

  useEffect(() => {
    if (refreshTick > 0) {
      fetchWeek(weekStartRef.current, { keepSelection: true });
    }
  }, [refreshTick, fetchWeek]);

  const goPrevWeek = useCallback(() => {
    const base = weekStartRef.current || data?.weekStart;
    if (!base) return;
    fetchWeek(addDaysIso(base, -7));
  }, [data?.weekStart, fetchWeek]);

  const goNextWeek = useCallback(() => {
    const base = weekStartRef.current || data?.weekStart;
    if (!base) return;
    fetchWeek(addDaysIso(base, 7));
  }, [data?.weekStart, fetchWeek]);

  const goToday = useCallback(() => {
    fetchWeek(null);
  }, [fetchWeek]);

  const selectedDay = (data?.days || []).find((d) => d.date === selectedDate)
    || (data?.days || [])[0]
    || null;

  useEffect(() => () => abortRef.current?.abort(), []);

  return {
    data,
    days: data?.days || [],
    selectedDay,
    selectedDate: selectedDay?.date || selectedDate,
    setSelectedDate,
    loading,
    error,
    goPrevWeek,
    goNextWeek,
    goToday,
    refetch: () => fetchWeek(weekStartRef.current, { keepSelection: true }),
  };
}
