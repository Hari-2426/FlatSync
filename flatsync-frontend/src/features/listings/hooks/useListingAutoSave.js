import { useCallback, useEffect, useRef, useState } from 'react';

/**
 * Debounced, serialized auto-save queue with race-free latest-ref persistence.
 * Status values: idle | saving | saved-now | error
 */
export function useListingAutoSave({ persistSection, delayMs = 900 }) {
  const [saveStatus, setSaveStatus] = useState('idle');
  const [conflictError, setConflictError] = useState('');
  const [isDirty, setIsDirty] = useState(false);

  const timerRef = useRef(null);
  const queueRef = useRef(Promise.resolve());
  const dirtySectionsRef = useRef(new Set());
  const persistRef = useRef(persistSection);
  persistRef.current = persistSection;

  const flushPendingSaves = useCallback(() => {
    clearTimeout(timerRef.current);
    const sections = Array.from(dirtySectionsRef.current);
    if (sections.length === 0) return queueRef.current;

    queueRef.current = queueRef.current
      .catch(() => {})
      .then(async () => {
        setSaveStatus('saving');
        setConflictError('');
        try {
          for (const sec of sections) {
            // eslint-disable-next-line no-await-in-loop
            await persistRef.current(sec);
            dirtySectionsRef.current.delete(sec);
          }
          setIsDirty(dirtySectionsRef.current.size > 0);
          setSaveStatus('saved-now');
        } catch (err) {
          if (err?.status === 409) {
            setConflictError(err.message || 'This draft was updated in another tab. Reload to sync.');
          }
          setSaveStatus('error');
          throw err;
        }
      });

    return queueRef.current;
  }, []);

  const scheduleSave = useCallback(
    (section) => {
      dirtySectionsRef.current.add(section);
      setIsDirty(true);
      setSaveStatus('saving');
      clearTimeout(timerRef.current);
      timerRef.current = setTimeout(() => {
        flushPendingSaves().catch(() => {});
      }, delayMs);
    },
    [delayMs, flushPendingSaves]
  );

  const resetAutoSave = useCallback(() => {
    clearTimeout(timerRef.current);
    dirtySectionsRef.current.clear();
    setIsDirty(false);
    setSaveStatus('idle');
    setConflictError('');
  }, []);

  useEffect(() => () => clearTimeout(timerRef.current), []);

  // Warn before closing tab with unsaved changes
  useEffect(() => {
    if (!isDirty) return undefined;
    const onBeforeUnload = (e) => {
      e.preventDefault();
      e.returnValue = '';
    };
    window.addEventListener('beforeunload', onBeforeUnload);
    return () => window.removeEventListener('beforeunload', onBeforeUnload);
  }, [isDirty]);

  return {
    saveStatus,
    conflictError,
    isDirty,
    scheduleSave,
    flushPendingSaves,
    resetAutoSave,
  };
}
