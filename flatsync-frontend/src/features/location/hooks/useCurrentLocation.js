import { useCallback } from 'react';
import { useLocationContext } from '../context/LocationContext';
import { locationService } from '../services/locationService';

/**
 * Explicitly resolves the user's current city via browser geolocation ONLY on click.
 * Coordinates are sent once to the backend reverse-geocode endpoint and never stored or logged.
 */
export function useCurrentLocation() {
  const {
    isDetectingLocation,
    setIsDetectingLocation,
    setLocationError,
    clearLocationError,
    selectCity,
    selectionSeqRef,
  } = useLocationContext();

  const detectCurrentLocation = useCallback(
    async ({ onResolved } = {}) => {
      clearLocationError();
      if (typeof navigator === 'undefined' || !navigator.geolocation) {
        setLocationError('Location detection is not supported in this browser. Please search for a city.');
        return null;
      }

      setIsDetectingLocation(true);
      const startSeq = selectionSeqRef.current;

      return new Promise((resolve) => {
        navigator.geolocation.getCurrentPosition(
          async (position) => {
            try {
              const { latitude, longitude } = position.coords;
              const resolved = await locationService.reverseGeocode(latitude, longitude);
              // Race guard: do not overwrite if user manually picked a city while detecting
              if (selectionSeqRef.current !== startSeq) {
                resolve(null);
                return;
              }
              if (resolved?.city) {
                await selectCity(resolved.city, {
                  state: resolved.state || '',
                  source: 'CURRENT_LOCATION',
                  persist: true,
                });
                onResolved?.(resolved);
                resolve(resolved);
              } else {
                setLocationError('Could not identify your city. Please search manually.');
                resolve(null);
              }
            } catch (err) {
              if (selectionSeqRef.current === startSeq) {
                setLocationError(
                  err?.message || 'Unable to detect your city right now. Please search manually.'
                );
              }
              resolve(null);
            } finally {
              setIsDetectingLocation(false);
            }
          },
          (geoErr) => {
            setIsDetectingLocation(false);
            if (geoErr?.code === 1) {
              setLocationError('Location permission denied. You can search for any city manually.');
            } else if (geoErr?.code === 3) {
              setLocationError('Location request timed out. Please try again or search manually.');
            } else {
              setLocationError('Location unavailable right now. Please search for a city instead.');
            }
            resolve(null);
          },
          { enableHighAccuracy: false, timeout: 10000, maximumAge: 300000 }
        );
      });
    },
    [clearLocationError, selectCity, selectionSeqRef, setIsDetectingLocation, setLocationError]
  );

  return {
    isDetectingLocation,
    detectCurrentLocation,
  };
}
