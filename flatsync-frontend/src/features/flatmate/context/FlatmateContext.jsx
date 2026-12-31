import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { flatmateService } from '../services/flatmateService';
import { savedFlatmateService } from '../services/savedFlatmateService';
import { connectionService } from '../services/connectionService';

const FlatmateContext = createContext(null);

function bannerDismissKey(userId) {
  return `flatsync_fm_banner_dismissed_${userId || 'anon'}`;
}

/**
 * Single authoritative frontend state for Flatmate discovery & visibility across:
 * - Find a Flatmate (/find-flatmate, /saved, /requests, /connections, /:profileId)
 * - My Profile (/profile?tab=privacy)
 * - Settings (/settings)
 *
 * Guarantees:
 * - Never renders "Hidden" before initial fetch resolves (isLoading === true)
 * - Single-flight guard prevents simultaneous conflicting visibility writes
 * - Rolls back optimistic state if the backend rejects a change
 * - Clears all user-specific state on logout and reloads cleanly per user
 */
export function FlatmateProvider({ children }) {
  const { isAuthenticated, user } = useAuth();
  const [myProfile, setMyProfile] = useState(null);
  const [isLoading, setIsLoading] = useState(false);
  const [isUpdating, setIsUpdating] = useState(false);
  const [savedIds, setSavedIds] = useState(() => new Set());
  const [counts, setCounts] = useState({ receivedPending: 0, sentPending: 0 });
  const [lastDiscoverSearch, setLastDiscoverSearch] = useState('');
  const [toast, setToast] = useState(null);
  const [visibilityModalOpen, setVisibilityModalOpen] = useState(false);
  const [previewModalOpen, setPreviewModalOpen] = useState(false);
  const [bannerDismissed, setBannerDismissed] = useState(false);

  const loadedForRef = useRef(null);
  const requestSeqRef = useRef(0);
  const updatingRef = useRef(false);
  const toastTimerRef = useRef(null);

  const showToast = useCallback((message, tone = 'info') => {
    setToast({ message, tone });
    clearTimeout(toastTimerRef.current);
    toastTimerRef.current = setTimeout(() => setToast(null), 3600);
  }, []);

  const refreshMyProfile = useCallback(async ({ silent = false } = {}) => {
    if (!isAuthenticated) return null;
    const seq = ++requestSeqRef.current;
    if (!silent) setIsLoading(true);
    try {
      const data = await flatmateService.getMyProfile();
      if (seq === requestSeqRef.current) {
        setMyProfile(data);
      }
      return data;
    } catch {
      return null;
    } finally {
      if (seq === requestSeqRef.current) {
        setIsLoading(false);
      }
    }
  }, [isAuthenticated]);

  const refreshSavedIds = useCallback(async () => {
    if (!isAuthenticated) return;
    try {
      const ids = await savedFlatmateService.listIds();
      setSavedIds(new Set(ids || []));
    } catch {
      // Non-fatal
    }
  }, [isAuthenticated]);

  const refreshCounts = useCallback(async () => {
    if (!isAuthenticated) return;
    try {
      const data = await connectionService.getCounts();
      setCounts(data || { receivedPending: 0, sentPending: 0 });
    } catch {
      // Non-fatal
    }
  }, [isAuthenticated]);

  useEffect(() => {
    if (!isAuthenticated) {
      loadedForRef.current = null;
      requestSeqRef.current += 1;
      updatingRef.current = false;
      setMyProfile(null);
      setIsLoading(false);
      setIsUpdating(false);
      setSavedIds(new Set());
      setCounts({ receivedPending: 0, sentPending: 0 });
      setLastDiscoverSearch('');
      setVisibilityModalOpen(false);
      setPreviewModalOpen(false);
      setBannerDismissed(false);
      return;
    }

    const uid = user?.id || 'authenticated';
    if (loadedForRef.current === uid) return;
    loadedForRef.current = uid;

    try {
      setBannerDismissed(sessionStorage.getItem(bannerDismissKey(uid)) === '1');
    } catch {
      setBannerDismissed(false);
    }

    refreshMyProfile();
    refreshSavedIds();
    refreshCounts();
  }, [isAuthenticated, user?.id, refreshMyProfile, refreshSavedIds, refreshCounts]);

  useEffect(() => () => clearTimeout(toastTimerRef.current), []);

  const dismissBanner = useCallback(() => {
    setBannerDismissed(true);
    try {
      if (user?.id) sessionStorage.setItem(bannerDismissKey(user.id), '1');
    } catch {
      // Ignore storage errors
    }
  }, [user?.id]);

  const buildUpdatePayloadFromCurrent = useCallback((profile, overrides = {}) => {
    const base = profile || {};
    return {
      intent: base.intent || 'NEEDS_ROOM',
      visibility: base.visibility || 'HIDDEN',
      linkedListingId: base.linkedListingId || null,
      overrideBio: base.overrideBio || null,
      overrideCity: base.overrideCity || null,
      overrideLocalities: Array.isArray(base.overrideLocalities) ? base.overrideLocalities : [],
      overrideMinBudget: base.overrideMinBudget ?? null,
      overrideMaxBudget: base.overrideMaxBudget ?? null,
      overrideMoveInDate: base.overrideFlexibleMove ? null : base.overrideMoveInDate || null,
      overrideFlexibleMove: Boolean(base.overrideFlexibleMove),
      overrideRoomPref: base.overrideRoomPref || null,
      showFoodPreference: base.showFoodPreference !== false,
      showSmoking: base.showSmoking !== false,
      showDrinking: base.showDrinking !== false,
      showCleanliness: base.showCleanliness !== false,
      showSleepSchedule: base.showSleepSchedule !== false,
      showPetPreference: base.showPetPreference !== false,
      showGuestFrequency: base.showGuestFrequency !== false,
      showWorkingMode: base.showWorkingMode !== false,
      showPersonality: base.showPersonality !== false,
      ...overrides,
    };
  }, []);

  const updateVisibility = useCallback(async (nextVisibility) => {
    if (!isAuthenticated || updatingRef.current) return { ok: false, skipped: true };
    const previous = myProfile;
    updatingRef.current = true;
    setIsUpdating(true);
    setMyProfile((prev) => (prev ? { ...prev, visibility: nextVisibility } : prev));
    try {
      const updated = await flatmateService.updateVisibility(nextVisibility);
      requestSeqRef.current += 1;
      setMyProfile(updated);
      showToast(
        nextVisibility === 'VISIBLE'
          ? 'Your profile is now visible to potential flatmates.'
          : 'Your profile is now hidden from discovery.'
      );
      return { ok: true, data: updated };
    } catch (err) {
      setMyProfile(previous);
      showToast(err?.message || 'Could not update visibility.', 'error');
      return { ok: false, error: err };
    } finally {
      updatingRef.current = false;
      setIsUpdating(false);
    }
  }, [isAuthenticated, myProfile, showToast]);

  const updateDiscoveryIntent = useCallback(async (nextIntent) => {
    if (!isAuthenticated || updatingRef.current) return { ok: false, skipped: true };
    const previous = myProfile;
    updatingRef.current = true;
    setIsUpdating(true);
    setMyProfile((prev) => (prev ? { ...prev, intent: nextIntent } : prev));
    try {
      const payload = buildUpdatePayloadFromCurrent(previous, {
        intent: nextIntent,
        linkedListingId: nextIntent === 'HAS_FLAT' ? previous?.linkedListingId || null : null,
      });
      const updated = await flatmateService.updateMyProfile(payload);
      requestSeqRef.current += 1;
      setMyProfile(updated);
      showToast('Flatmate intention updated.');
      return { ok: true, data: updated };
    } catch (err) {
      setMyProfile(previous);
      showToast(err?.message || 'Could not update flatmate intention.', 'error');
      return { ok: false, error: err };
    } finally {
      updatingRef.current = false;
      setIsUpdating(false);
    }
  }, [isAuthenticated, myProfile, buildUpdatePayloadFromCurrent, showToast]);

  const updateSharingPreferences = useCallback(async (flagUpdates) => {
    if (!isAuthenticated || updatingRef.current) return { ok: false, skipped: true };
    const previous = myProfile;
    updatingRef.current = true;
    setIsUpdating(true);
    setMyProfile((prev) => (prev ? { ...prev, ...flagUpdates } : prev));
    try {
      const payload = buildUpdatePayloadFromCurrent(previous, flagUpdates);
      const updated = await flatmateService.updateMyProfile(payload);
      requestSeqRef.current += 1;
      setMyProfile(updated);
      showToast('Shared information preferences saved.');
      return { ok: true, data: updated };
    } catch (err) {
      setMyProfile(previous);
      showToast(err?.message || 'Could not save sharing preferences.', 'error');
      return { ok: false, error: err };
    } finally {
      updatingRef.current = false;
      setIsUpdating(false);
    }
  }, [isAuthenticated, myProfile, buildUpdatePayloadFromCurrent, showToast]);

  const isSaved = useCallback((profileId) => savedIds.has(profileId), [savedIds]);

  const toggleSave = useCallback(
    async (profileId) => {
      if (!profileId || !isAuthenticated) return false;
      const wasSaved = savedIds.has(profileId);
      const nextSaved = !wasSaved;

      setSavedIds((prev) => {
        const next = new Set(prev);
        if (nextSaved) next.add(profileId);
        else next.delete(profileId);
        return next;
      });

      try {
        const res = nextSaved
          ? await savedFlatmateService.save(profileId)
          : await savedFlatmateService.unsave(profileId);
        return res?.saved ?? nextSaved;
      } catch (err) {
        setSavedIds((prev) => {
          const next = new Set(prev);
          if (wasSaved) next.add(profileId);
          else next.delete(profileId);
          return next;
        });
        showToast(err?.message || 'Could not update saved profile.', 'error');
        return wasSaved;
      }
    },
    [savedIds, isAuthenticated, showToast]
  );

  const openVisibilityModal = useCallback(() => setVisibilityModalOpen(true), []);
  const closeVisibilityModal = useCallback(() => setVisibilityModalOpen(false), []);
  const openPreviewModal = useCallback(() => setPreviewModalOpen(true), []);
  const closePreviewModal = useCallback(() => setPreviewModalOpen(false), []);

  const visibility = myProfile?.visibility || 'HIDDEN';
  const isVisible = visibility === 'VISIBLE';
  const isConfigured = Boolean(myProfile?.configured);

  const value = useMemo(
    () => ({
      myProfile,
      discoveryProfile: myProfile,
      setMyProfile,
      visibility,
      isVisible,
      isConfigured,
      isLoading,
      isUpdating,
      refreshMyProfile,
      refreshDiscoveryProfile: refreshMyProfile,
      updateVisibility,
      updateDiscoveryIntent,
      updateSharingPreferences,
      visibilityModalOpen,
      openVisibilityModal,
      closeVisibilityModal,
      previewModalOpen,
      openPreviewModal,
      closePreviewModal,
      bannerDismissed,
      dismissBanner,
      savedIds,
      isSaved,
      toggleSave,
      refreshSavedIds,
      counts,
      refreshCounts,
      lastDiscoverSearch,
      setLastDiscoverSearch,
      showToast,
    }),
    [
      myProfile,
      visibility,
      isVisible,
      isConfigured,
      isLoading,
      isUpdating,
      refreshMyProfile,
      updateVisibility,
      updateDiscoveryIntent,
      updateSharingPreferences,
      visibilityModalOpen,
      openVisibilityModal,
      closeVisibilityModal,
      previewModalOpen,
      openPreviewModal,
      closePreviewModal,
      bannerDismissed,
      dismissBanner,
      savedIds,
      isSaved,
      toggleSave,
      refreshSavedIds,
      counts,
      refreshCounts,
      lastDiscoverSearch,
      showToast,
    ]
  );

  return (
    <FlatmateContext.Provider value={value}>
      {children}
      {toast && (
        <div
          role={toast.tone === 'error' ? 'alert' : 'status'}
          className={`fm-toast ${toast.tone === 'error' ? 'is-error' : ''}`}
        >
          {toast.message}
        </div>
      )}
    </FlatmateContext.Provider>
  );
}

export function useFlatmateContext() {
  const ctx = useContext(FlatmateContext);
  if (!ctx) {
    throw new Error('useFlatmateContext must be used inside FlatmateProvider');
  }
  return ctx;
}
