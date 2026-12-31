import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { useAppProfile } from '../../../context/AppProfileContext';
import { locationService } from '../services/locationService';
import { cleanLocationText, normalizeCityInput } from '../utils/locationNormalizer';

export const LocationContext = createContext(null);

const INITIAL_STATE = {
  selectedCity: '',
  selectedState: '',
  selectedLocalities: [],
  locationMode: 'ALL_CITIES', // 'CITY' | 'ALL_CITIES'
  locationSource: 'DEFAULT', // 'URL' | 'MANUAL' | 'CURRENT_LOCATION' | 'DISCOVERY_PREFERENCE' | 'PROFILE' | 'DEFAULT'
};

function readUrlLocationOverride() {
  try {
    const sp = new URLSearchParams(window.location.search);
    const mode = sp.get('locationMode');
    const rawCity = sp.get('city');
    const locs = sp.getAll('localities').map(cleanLocationText).filter(Boolean);
    if (mode === 'ALL_CITIES') {
      return {
        hasOverride: true,
        locationMode: 'ALL_CITIES',
        selectedCity: '',
        selectedState: '',
        selectedLocalities: [],
      };
    }
    if (rawCity && cleanLocationText(rawCity)) {
      return {
        hasOverride: true,
        locationMode: 'CITY',
        selectedCity: normalizeCityInput(rawCity),
        selectedState: '',
        selectedLocalities: locs,
      };
    }
  } catch {
    // Ignore URL parse errors
  }
  return { hasOverride: false };
}

/**
 * Single authoritative location state for authenticated FlatSync modules.
 *
 * Strict 5-tier default priority (applied ONLY during initialization):
 *   1. Explicit URL location parameters (never auto-persisted to DB)
 *   2. Last manually selected search location (including explicit ALL_CITIES)
 *   3. Discovery preferences preferredCity
 *   4. Profile personalInfo.currentCity
 *   5. ALL_CITIES
 */
export function LocationProvider({ children }) {
  const { isAuthenticated, user } = useAuth();
  const { profile, isLoading: profileLoading } = useAppProfile();

  const [locState, setLocState] = useState(INITIAL_STATE);
  const [recentLocations, setRecentLocations] = useState([]);
  const [popularCities, setPopularCities] = useState([]);
  const [isInitialized, setIsInitialized] = useState(false);
  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const [isDetectingLocation, setIsDetectingLocation] = useState(false);
  const [locationError, setLocationError] = useState('');

  const [dbSelectedLoaded, setDbSelectedLoaded] = useState(false);
  const dbSelectedRef = useRef(undefined); // undefined = not fetched yet, null = none saved

  const loadedForUserIdRef = useRef(null);
  const initializedRef = useRef(false);
  const userHasOverriddenRef = useRef(false);
  const selectionSeqRef = useRef(0);
  const initFetchInFlightRef = useRef(false);

  // Reset all state on logout or user switch; StrictMode-safe initial fetch
  useEffect(() => {
    if (!isAuthenticated) {
      loadedForUserIdRef.current = null;
      initFetchInFlightRef.current = false;
      initializedRef.current = false;
      userHasOverriddenRef.current = false;
      selectionSeqRef.current += 1;
      dbSelectedRef.current = undefined;
      setDbSelectedLoaded(false);
      setLocState(INITIAL_STATE);
      setRecentLocations([]);
      setPopularCities([]);
      setIsInitialized(false);
      setIsDropdownOpen(false);
      setIsDetectingLocation(false);
      setLocationError('');
      return;
    }

    const uid = user?.id || 'authenticated';
    if (loadedForUserIdRef.current === uid || initFetchInFlightRef.current) return;

    loadedForUserIdRef.current = uid;
    initFetchInFlightRef.current = true;
    initializedRef.current = false;
    userHasOverriddenRef.current = false;
    selectionSeqRef.current += 1;
    dbSelectedRef.current = undefined;
    setDbSelectedLoaded(false);
    setIsInitialized(false);
    setLocationError('');

    const myUid = uid;
    Promise.allSettled([
      locationService.getSelectedLocation(),
      locationService.getRecentLocations(),
      locationService.getPopularCities(),
    ]).then(([selRes, recRes, popRes]) => {
      initFetchInFlightRef.current = false;
      // Ignore stale response if user logged out or switched accounts
      if (loadedForUserIdRef.current !== myUid) return;

      if (recRes.status === 'fulfilled') setRecentLocations(recRes.value || []);
      if (popRes.status === 'fulfilled') setPopularCities(popRes.value || []);
      dbSelectedRef.current = selRes.status === 'fulfilled' ? selRes.value || null : null;
      setDbSelectedLoaded(true);
    });
  }, [isAuthenticated, user?.id]);

  // Apply 5-tier priority ONCE after auth, db selected location, and profile finish initializing
  useEffect(() => {
    if (!isAuthenticated || initializedRef.current) return;

    // Priority 1: Explicit URL override resolves immediately on first load
    const urlOverride = readUrlLocationOverride();
    if (urlOverride.hasOverride) {
      initializedRef.current = true;
      userHasOverriddenRef.current = true;
      setLocState({
        selectedCity: urlOverride.selectedCity,
        selectedState: urlOverride.selectedState,
        selectedLocalities: urlOverride.selectedLocalities,
        locationMode: urlOverride.locationMode,
        locationSource: 'URL',
      });
      setIsInitialized(true);
      return;
    }

    if (!dbSelectedLoaded || profileLoading) return;
    if (userHasOverriddenRef.current) {
      initializedRef.current = true;
      setIsInitialized(true);
      return;
    }

    initializedRef.current = true;

    // Priority 2: Persisted manual selection (including explicit ALL_CITIES!)
    const persisted = dbSelectedRef.current;
    if (persisted?.locationMode === 'ALL_CITIES') {
      setLocState({
        selectedCity: '',
        selectedState: '',
        selectedLocalities: [],
        locationMode: 'ALL_CITIES',
        locationSource: persisted.locationSource || 'MANUAL',
      });
      setIsInitialized(true);
      return;
    }
    if (persisted?.locationMode === 'CITY' && persisted?.city) {
      setLocState({
        selectedCity: persisted.city,
        selectedState: persisted.state || '',
        selectedLocalities: persisted.locality ? [persisted.locality] : [],
        locationMode: 'CITY',
        locationSource: persisted.locationSource || 'MANUAL',
      });
      setIsInitialized(true);
      return;
    }

    // Priority 3: Discovery preference preferredCity
    const prefCity = cleanLocationText(profile?.discoveryPreferences?.preferredCity || '');
    if (prefCity) {
      setLocState({
        selectedCity: normalizeCityInput(prefCity),
        selectedState: '',
        selectedLocalities: [],
        locationMode: 'CITY',
        locationSource: 'DISCOVERY_PREFERENCE',
      });
      setIsInitialized(true);
      return;
    }

    // Priority 4: Profile currentCity
    const profileCity = cleanLocationText(profile?.personalInfo?.currentCity || '');
    if (profileCity) {
      setLocState({
        selectedCity: normalizeCityInput(profileCity),
        selectedState: '',
        selectedLocalities: [],
        locationMode: 'CITY',
        locationSource: 'PROFILE',
      });
      setIsInitialized(true);
      return;
    }

    // Priority 5: Default to ALL_CITIES
    setLocState({
      selectedCity: '',
      selectedState: '',
      selectedLocalities: [],
      locationMode: 'ALL_CITIES',
      locationSource: 'DEFAULT',
    });
    setIsInitialized(true);
  }, [isAuthenticated, dbSelectedLoaded, profileLoading, profile]);

  const refreshRecent = useCallback(async () => {
    if (!isAuthenticated) return;
    try {
      const list = await locationService.getRecentLocations();
      setRecentLocations(list || []);
    } catch {
      // Non-blocking
    }
  }, [isAuthenticated]);

  const selectCity = useCallback(
    async (city, { state = '', locality = null, localities = null, source = 'MANUAL', persist = true } = {}) => {
      const canonical = normalizeCityInput(city);
      if (!canonical) return;

      selectionSeqRef.current += 1;
      const mySeq = selectionSeqRef.current;
      userHasOverriddenRef.current = true;
      initializedRef.current = true;
      setIsInitialized(true);
      setLocationError('');

      const nextLocalities = Array.isArray(localities)
        ? localities.map(cleanLocationText).filter(Boolean)
        : locality
        ? [cleanLocationText(locality)]
        : [];

      setLocState({
        selectedCity: canonical,
        selectedState: cleanLocationText(state),
        selectedLocalities: nextLocalities,
        locationMode: 'CITY',
        locationSource: source,
      });

      if (persist && isAuthenticated) {
        try {
          const saved = await locationService.updateSelectedLocation({
            locationMode: 'CITY',
            city: canonical,
            state: cleanLocationText(state) || null,
            locality: nextLocalities.length === 1 ? nextLocalities[0] : null,
            locationSource: source,
          });
          if (selectionSeqRef.current === mySeq && saved?.city) {
            setLocState((prev) => ({
              ...prev,
              selectedCity: saved.city,
              selectedState: saved.state || prev.selectedState,
            }));
          }
          refreshRecent();
        } catch {
          // Keep optimistic UI state; don't revert user's explicit selection
        }
      }
    },
    [isAuthenticated, refreshRecent]
  );

  const selectAllCities = useCallback(
    async ({ source = 'MANUAL', persist = true } = {}) => {
      selectionSeqRef.current += 1;
      userHasOverriddenRef.current = true;
      initializedRef.current = true;
      setIsInitialized(true);
      setLocationError('');

      setLocState({
        selectedCity: '',
        selectedState: '',
        selectedLocalities: [],
        locationMode: 'ALL_CITIES',
        locationSource: source,
      });

      if (persist && isAuthenticated) {
        try {
          await locationService.updateSelectedLocation({
            locationMode: 'ALL_CITIES',
            locationSource: source,
          });
        } catch {
          // Keep explicit UI state
        }
      }
    },
    [isAuthenticated]
  );

  /**
   * Synchronize temporary URL location without persisting it as user's permanent manual selection.
   */
  const applyUrlLocation = useCallback(({ city = '', state = '', localities = [], locationMode = null } = {}) => {
    selectionSeqRef.current += 1;
    userHasOverriddenRef.current = true;
    initializedRef.current = true;
    setIsInitialized(true);

    if (locationMode === 'ALL_CITIES' || !cleanLocationText(city)) {
      setLocState({
        selectedCity: '',
        selectedState: '',
        selectedLocalities: [],
        locationMode: 'ALL_CITIES',
        locationSource: 'URL',
      });
      return;
    }

    setLocState({
      selectedCity: normalizeCityInput(city),
      selectedState: cleanLocationText(state),
      selectedLocalities: Array.isArray(localities) ? localities.map(cleanLocationText).filter(Boolean) : [],
      locationMode: 'CITY',
      locationSource: 'URL',
    });
  }, []);

  const useMyPreferencesLocation = useCallback(async () => {
    const prefCity = cleanLocationText(profile?.discoveryPreferences?.preferredCity || '');
    const profCity = cleanLocationText(profile?.personalInfo?.currentCity || '');
    const target = prefCity || profCity;
    if (!target) {
      await selectAllCities({ source: 'DISCOVERY_PREFERENCE', persist: true });
      return null;
    }
    const localities = prefCity ? profile?.discoveryPreferences?.preferredLocalities || [] : [];
    await selectCity(target, {
      localities,
      source: prefCity ? 'DISCOVERY_PREFERENCE' : 'PROFILE',
      persist: true,
    });
    return target;
  }, [profile, selectAllCities, selectCity]);

  const removeRecent = useCallback(async (id) => {
    setRecentLocations((prev) => prev.filter((item) => item.id !== id));
    try {
      await locationService.removeRecentLocation(id);
    } catch {
      refreshRecent();
    }
  }, [refreshRecent]);

  const clearRecent = useCallback(async () => {
    setRecentLocations([]);
    try {
      await locationService.clearRecentLocations();
    } catch {
      refreshRecent();
    }
  }, [refreshRecent]);

  const clearLocationError = useCallback(() => setLocationError(''), []);

  const value = useMemo(
    () => ({
      ...locState,
      recentLocations,
      popularCities,
      isInitialized,
      isDropdownOpen,
      setIsDropdownOpen,
      isDetectingLocation,
      setIsDetectingLocation,
      locationError,
      setLocationError,
      clearLocationError,
      selectCity,
      selectAllCities,
      applyUrlLocation,
      useMyPreferencesLocation,
      removeRecent,
      clearRecent,
      refreshRecent,
      selectionSeqRef,
    }),
    [
      locState,
      recentLocations,
      popularCities,
      isInitialized,
      isDropdownOpen,
      isDetectingLocation,
      locationError,
      clearLocationError,
      selectCity,
      selectAllCities,
      applyUrlLocation,
      useMyPreferencesLocation,
      removeRecent,
      clearRecent,
      refreshRecent,
    ]
  );

  return <LocationContext.Provider value={value}>{children}</LocationContext.Provider>;
}

export function useLocationContext() {
  const ctx = useContext(LocationContext);
  if (!ctx) {
    throw new Error('useLocationContext must be used inside LocationProvider');
  }
  return ctx;
}
