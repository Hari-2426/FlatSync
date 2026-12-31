import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { savedPropertyService } from '../services/savedPropertyService';

const SavedPropertiesContext = createContext(null);

/**
 * Shared PostgreSQL-backed saved listings state synchronized across
 * Dashboard, Find a Flat, Property Details, and Saved Properties pages.
 * Uses optimistic toggle updates with automatic rollback on failure.
 */
export function SavedPropertiesProvider({ children }) {
  const { isAuthenticated, user } = useAuth();
  const [savedIds, setSavedIds] = useState(() => new Set());
  const [savedCount, setSavedCount] = useState(0);
  const [toastError, setToastError] = useState('');
  const [isLoaded, setIsLoaded] = useState(false);
  const loadedForRef = useRef(null);
  const errorTimerRef = useRef(null);

  const showError = useCallback((msg) => {
    setToastError(msg);
    clearTimeout(errorTimerRef.current);
    errorTimerRef.current = setTimeout(() => setToastError(''), 4000);
  }, []);

  const refreshSaved = useCallback(async () => {
    if (!isAuthenticated) {
      setSavedIds(new Set());
      setSavedCount(0);
      setIsLoaded(false);
      return;
    }
    try {
      const ids = await savedPropertyService.getIds();
      const set = new Set(ids);
      setSavedIds(set);
      setSavedCount(set.size);
    } catch {
      // Non-fatal on background sync
    } finally {
      setIsLoaded(true);
    }
  }, [isAuthenticated]);

  useEffect(() => {
    if (!isAuthenticated) {
      loadedForRef.current = null;
      setSavedIds(new Set());
      setSavedCount(0);
      setIsLoaded(false);
      return;
    }
    const uid = user?.id || 'authenticated';
    if (loadedForRef.current === uid) return;
    loadedForRef.current = uid;
    refreshSaved();
  }, [isAuthenticated, user?.id, refreshSaved]);

  useEffect(() => () => clearTimeout(errorTimerRef.current), []);

  const isSaved = useCallback((listingId) => savedIds.has(listingId), [savedIds]);

  const toggleSave = useCallback(
    async (listingId) => {
      if (!listingId || !isAuthenticated) return false;

      const wasSaved = savedIds.has(listingId);
      const nextSaved = !wasSaved;

      // Optimistic update
      setSavedIds((prev) => {
        const next = new Set(prev);
        if (nextSaved) next.add(listingId);
        else next.delete(listingId);
        return next;
      });
      setSavedCount((prev) => Math.max(0, prev + (nextSaved ? 1 : -1)));

      try {
        const res = nextSaved
          ? await savedPropertyService.save(listingId)
          : await savedPropertyService.unsave(listingId);
        if (typeof res?.totalSaved === 'number') {
          setSavedCount(res.totalSaved);
        }
        return res?.saved ?? nextSaved;
      } catch (err) {
        // Roll back optimistic state on error
        setSavedIds((prev) => {
          const next = new Set(prev);
          if (wasSaved) next.add(listingId);
          else next.delete(listingId);
          return next;
        });
        setSavedCount((prev) => Math.max(0, prev + (wasSaved ? 1 : -1)));
        showError(err?.message || 'Could not update saved flat. Please try again.');
        return wasSaved;
      }
    },
    [savedIds, isAuthenticated, showError]
  );

  const value = useMemo(
    () => ({
      savedIds,
      savedCount,
      isLoaded,
      toastError,
      isSaved,
      toggleSave,
      refreshSaved,
      dismissError: () => setToastError(''),
    }),
    [savedIds, savedCount, isLoaded, toastError, isSaved, toggleSave, refreshSaved]
  );

  return (
    <SavedPropertiesContext.Provider value={value}>
      {children}
      {toastError && (
        <div
          role="alert"
          style={{
            position: 'fixed',
            bottom: 22,
            right: 22,
            zIndex: 90,
            backgroundColor: '#17191C',
            color: '#FFFFFF',
            padding: '11px 16px',
            borderRadius: 10,
            fontSize: 13.5,
            fontWeight: 600,
            boxShadow: '0 8px 24px rgba(15, 23, 42, 0.16)',
            maxWidth: 360,
          }}
        >
          {toastError}
        </div>
      )}
    </SavedPropertiesContext.Provider>
  );
}

export function useSavedProperties() {
  const ctx = useContext(SavedPropertiesContext);
  if (!ctx) {
    throw new Error('useSavedProperties must be used inside SavedPropertiesProvider');
  }
  return ctx;
}
