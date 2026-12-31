import { useEffect } from 'react';
import { useLogout } from '../../../hooks/useLogout';

/**
 * Coordinates unsaved-changes awareness across:
 * 1. Native browser refresh / tab close (`beforeunload`)
 * 2. Global LogoutConfirmationModal warning (`setHasUnsavedChanges`)
 */
export function useUnsavedChanges(isDirty) {
  const { setHasUnsavedChanges } = useLogout();

  useEffect(() => {
    setHasUnsavedChanges(Boolean(isDirty));
    return () => setHasUnsavedChanges(false);
  }, [isDirty, setHasUnsavedChanges]);

  useEffect(() => {
    if (!isDirty) return undefined;
    const handleBeforeUnload = (event) => {
      event.preventDefault();
      event.returnValue = '';
    };
    window.addEventListener('beforeunload', handleBeforeUnload);
    return () => window.removeEventListener('beforeunload', handleBeforeUnload);
  }, [isDirty]);
}
