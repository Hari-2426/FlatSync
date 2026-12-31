import { useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { useLocation, useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { Check, Globe, X } from 'lucide-react';
import { MOTION_EASE } from '../../../animations/motionConfig';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { useLocationSelection } from '../hooks/useLocationSelection';
import { useCurrentLocation } from '../hooks/useCurrentLocation';
import { locationService } from '../services/locationService';
import { LocationSearchInput } from './LocationSearchInput';
import { LocationSuggestions } from './LocationSuggestions';
import { CurrentLocationButton } from './CurrentLocationButton';
import { RecentLocations } from './RecentLocations';
import { PopularCities } from './PopularCities';

export function LocationDropdown({ isOpen, onClose, triggerRef }) {
  const {
    selectedCity,
    locationMode,
    recentLocations,
    popularCities,
    locationError,
    clearLocationError,
    selectCity,
    selectAllCities,
    removeRecent,
    clearRecent,
  } = useLocationSelection();

  const { isDetectingLocation, detectCurrentLocation } = useCurrentLocation();
  const navigate = useNavigate();
  const { pathname, search } = useLocation();

  const [query, setQuery] = useState('');
  const [suggestions, setSuggestions] = useState([]);
  const [isSearching, setIsSearching] = useState(false);
  const [highlightIdx, setHighlightIdx] = useState(-1);
  const [isMobile, setIsMobile] = useState(() =>
    typeof window !== 'undefined' ? window.innerWidth <= 900 : false
  );

  const panelRef = useRef(null);
  const inputRef = useRef(null);
  const searchAbortRef = useRef(null);
  const timerRef = useRef(null);

  useScrollLock(isOpen && isMobile);

  useEffect(() => {
    const onResize = () => setIsMobile(window.innerWidth <= 900);
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  // Reset search input & clear transient errors when opened/closed
  useEffect(() => {
    if (!isOpen) {
      setQuery('');
      setSuggestions([]);
      setHighlightIdx(-1);
      setIsSearching(false);
      return undefined;
    }
    clearLocationError();
    const id = requestAnimationFrame(() => inputRef.current?.focus());
    return () => cancelAnimationFrame(id);
  }, [isOpen, clearLocationError]);

  // Outside click & Escape handling
  useEffect(() => {
    if (!isOpen) return undefined;
    const onMouseDown = (e) => {
      if (isMobile) return;
      if (
        panelRef.current &&
        !panelRef.current.contains(e.target) &&
        !(triggerRef?.current && triggerRef.current.contains(e.target))
      ) {
        onClose();
      }
    };
    const onKey = (e) => {
      if (e.key === 'Escape') {
        e.stopPropagation();
        onClose();
        triggerRef?.current?.focus?.();
      }
    };
    document.addEventListener('mousedown', onMouseDown);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('mousedown', onMouseDown);
      document.removeEventListener('keydown', onKey);
    };
  }, [isOpen, isMobile, onClose, triggerRef]);

  // Debounced city/locality autocomplete from authoritative Indian cities table
  useEffect(() => {
    if (!isOpen) return undefined;
    clearTimeout(timerRef.current);
    searchAbortRef.current?.abort();

    const trimmed = query.trim();
    if (!trimmed) {
      setSuggestions([]);
      setIsSearching(false);
      setHighlightIdx(-1);
      return undefined;
    }

    setIsSearching(true);
    const controller = new AbortController();
    searchAbortRef.current = controller;

    timerRef.current = setTimeout(() => {
      locationService
        .searchLocations(trimmed, { includeProperties: false, limit: 8, signal: controller.signal })
        .then((res) => {
          if (controller.signal.aborted) return;
          setSuggestions(res || []);
          setHighlightIdx(-1);
        })
        .catch(() => {
          if (!controller.signal.aborted) setSuggestions([]);
        })
        .finally(() => {
          if (!controller.signal.aborted) setIsSearching(false);
        });
    }, 220);

    return () => {
      clearTimeout(timerRef.current);
      controller.abort();
    };
  }, [query, isOpen]);

  // If user is currently on /find-flat or /find-flatmate, sync the URL cleanly
  // (replacing city & removing conflicting locality/search)
  const syncDiscoveryUrl = (mode, city, locality = null) => {
    if (pathname !== '/find-flat' && pathname !== '/find-flatmate') return;
    const sp = new URLSearchParams(search);
    sp.delete('search');
    sp.delete('localities');
    if (mode === 'ALL_CITIES') {
      sp.delete('city');
      sp.set('locationMode', 'ALL_CITIES');
    } else {
      sp.delete('locationMode');
      sp.set('city', city);
      if (locality) sp.append('localities', locality);
    }
    navigate(`${pathname}?${sp.toString()}`, { replace: false });
  };

  const handleSelectSuggestion = async (s) => {
    if (!s?.city) return;
    const loc = s.type === 'LOCALITY' ? s.locality || null : null;
    syncDiscoveryUrl('CITY', s.city, loc);
    onClose();
    await selectCity(s.city, { state: s.state || '', locality: loc, source: 'MANUAL', persist: true });
  };

  const handleSelectCitySimple = async (item) => {
    if (!item?.city) return;
    syncDiscoveryUrl('CITY', item.city, item.locality || null);
    onClose();
    await selectCity(item.city, {
      state: item.state || '',
      locality: item.locality || null,
      source: 'MANUAL',
      persist: true,
    });
  };

  const handleAllCities = async () => {
    syncDiscoveryUrl('ALL_CITIES');
    onClose();
    await selectAllCities({ source: 'MANUAL', persist: true });
  };

  const handleUseCurrent = async () => {
    const resolved = await detectCurrentLocation();
    if (resolved?.city) {
      syncDiscoveryUrl('CITY', resolved.city);
      onClose();
    }
  };

  const handleInputKeyDown = (e) => {
    if (e.key === 'ArrowDown' && suggestions.length > 0) {
      e.preventDefault();
      setHighlightIdx((prev) => (prev + 1) % suggestions.length);
    } else if (e.key === 'ArrowUp' && suggestions.length > 0) {
      e.preventDefault();
      setHighlightIdx((prev) => (prev <= 0 ? suggestions.length - 1 : prev - 1));
    } else if (e.key === 'Enter') {
      e.preventDefault();
      if (highlightIdx >= 0 && suggestions[highlightIdx]) {
        handleSelectSuggestion(suggestions[highlightIdx]);
      } else if (suggestions.length > 0 && suggestions[0].type === 'CITY') {
        handleSelectSuggestion(suggestions[0]);
      } else if (query.trim()) {
        handleSelectCitySimple({ city: query.trim() });
      }
    }
  };

  const body = (
    <div className="loc-dropdown__inner">
      {isMobile && (
        <div className="loc-sheet__head">
          <div className="loc-sheet__handle" aria-hidden="true" />
          <div className="loc-sheet__title-row">
            <h2 className="loc-sheet__title">Choose location</h2>
            <button type="button" className="fs-icon-btn" aria-label="Close location selector" onClick={onClose}>
              <X size={19} />
            </button>
          </div>
        </div>
      )}

      <div className="loc-dropdown__search">
        <LocationSearchInput
          ref={inputRef}
          inputId="navbar-location-search"
          value={query}
          onChange={setQuery}
          onClear={() => setQuery('')}
          onKeyDown={handleInputKeyDown}
        />
      </div>

      <div className="loc-dropdown__scroll">
        {query.trim() ? (
          <LocationSuggestions
            suggestions={suggestions}
            highlightedIndex={highlightIdx}
            isLoading={isSearching}
            query={query}
            onSelect={handleSelectSuggestion}
          />
        ) : (
          <>
            <CurrentLocationButton
              isDetecting={isDetectingLocation}
              error={locationError}
              onClick={handleUseCurrent}
            />

            <div className="loc-divider" />

            <RecentLocations
              items={recentLocations}
              onSelect={handleSelectCitySimple}
              onRemove={removeRecent}
              onClearAll={clearRecent}
            />

            <PopularCities
              cities={popularCities}
              selectedCity={selectedCity}
              locationMode={locationMode}
              onSelect={handleSelectCitySimple}
            />
          </>
        )}
      </div>

      <div className="loc-dropdown__footer">
        <button
          type="button"
          className={`loc-all-cities-btn ${locationMode === 'ALL_CITIES' ? 'is-active' : ''}`}
          onClick={handleAllCities}
        >
          <span className="loc-all-cities-btn__left">
            <Globe size={15} strokeWidth={1.9} />
            <span>Browse all cities</span>
          </span>
          {locationMode === 'ALL_CITIES' && <Check size={15} strokeWidth={2.3} className="loc-check" />}
        </button>
      </div>
    </div>
  );

  if (isMobile) {
    if (typeof document === 'undefined') return null;
    return createPortal(
      <AnimatePresence>
        {isOpen && (
          <div className="loc-sheet-root" role="dialog" aria-modal="true" aria-label="Choose location">
            <motion.div
              className="loc-sheet-backdrop"
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              transition={{ duration: 0.2 }}
              onClick={onClose}
            />
            <motion.div
              ref={panelRef}
              className="loc-sheet-panel"
              initial={{ y: '100%' }}
              animate={{ y: 0 }}
              exit={{ y: '100%' }}
              transition={{ duration: 0.26, ease: MOTION_EASE }}
            >
              {body}
            </motion.div>
          </div>
        )}
      </AnimatePresence>,
      document.body
    );
  }

  return (
    <AnimatePresence>
      {isOpen && (
        <motion.div
          ref={panelRef}
          className="loc-dropdown"
          role="dialog"
          aria-label="Choose location"
          initial={{ opacity: 0, y: 8, scale: 0.985 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          exit={{ opacity: 0, y: 6, scale: 0.985 }}
          transition={{ duration: 0.19, ease: MOTION_EASE }}
        >
          {body}
        </motion.div>
      )}
    </AnimatePresence>
  );
}
