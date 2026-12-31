import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { Heart, Sparkles } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { useAppProfile } from '../../../context/AppProfileContext';
import { useSavedProperties } from '../../saved/hooks/useSavedProperties';
import { useLocationSelection } from '../../location/hooks/useLocationSelection';
import { locationService } from '../../location/services/locationService';
import { cleanLocationText, normalizeCityInput } from '../../location/utils/locationNormalizer';
import { discoveryService } from '../services/discoveryService';
import {
  buildFilterChips,
  clearNonLocationFilters,
  countAdvancedFilters,
  EMPTY_FILTERS,
  parseFiltersFromSearchParams,
  removeChipFromFilters,
  serializeFiltersToSearchParams,
} from '../utils/propertyFilterUtils';
import { formatResultsHeading } from '../utils/propertyFormatters';
import { PropertySearchBar } from '../components/PropertySearchBar';
import { QuickFilters } from '../components/QuickFilters';
import { PropertyCategoryTabs } from '../components/PropertyCategoryTabs';
import { ActiveFilterChips } from '../components/ActiveFilterChips';
import { AdvancedFilterModal } from '../components/AdvancedFilterModal';
import { PropertyGrid } from '../components/PropertyGrid';
import { EmptyResults } from '../components/EmptyResults';
import '../styles/discovery.css';

const PAGE_SIZE = 12;
const SCROLL_STORAGE_KEY = 'flatsync_find_flat_scroll';

export function FindFlatPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const location = useLocation();
  const navigate = useNavigate();
  const { profile } = useAppProfile();
  const { savedCount } = useSavedProperties();
  const {
    selectedCity,
    selectedLocalities,
    locationMode,
    isInitialized: isLocationInitialized,
    selectCity,
    selectAllCities,
    applyUrlLocation,
  } = useLocationSelection();

  const filters = useMemo(() => parseFiltersFromSearchParams(searchParams), [searchParams]);
  const [searchInput, setSearchInput] = useState(filters.search);
  const [filterModalOpen, setFilterModalOpen] = useState(false);

  const [items, setItems] = useState([]);
  const [page, setPage] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [hasNext, setHasNext] = useState(false);
  const [availableCities, setAvailableCities] = useState([]);
  const [emptyReason, setEmptyReason] = useState('NONE');
  const [isLoading, setIsLoading] = useState(true);
  const [isLoadingMore, setIsLoadingMore] = useState(false);
  const [error, setError] = useState('');

  const abortRef = useRef(null);
  const resolveAbortRef = useRef(null);
  const searchTimerRef = useRef(null);
  const scrollRestoredRef = useRef(false);
  const urlBootstrappedRef = useRef(false);

  const hasExplicitUrlLocation = useMemo(
    () => searchParams.has('city') || searchParams.get('locationMode') === 'ALL_CITIES',
    [searchParams]
  );

  // Sync LocationContext <-> URL on initial load and Back/Forward navigation
  useEffect(() => {
    if (!isLocationInitialized) return;

    if (!urlBootstrappedRef.current) {
      urlBootstrappedRef.current = true;
      if (!hasExplicitUrlLocation) {
        const next = { ...filters };
        if (locationMode === 'CITY' && selectedCity) {
          next.city = selectedCity;
          next.locationMode = '';
          next.localities = selectedLocalities || [];
        } else {
          next.city = '';
          next.localities = [];
          next.locationMode = 'ALL_CITIES';
        }
        setSearchParams(serializeFiltersToSearchParams(next), { replace: true });
        return;
      }
    }

    // Back/Forward or shared URL: keep navbar/context aligned without persisting URL override to DB
    if (hasExplicitUrlLocation) {
      const urlMode = filters.locationMode === 'ALL_CITIES' ? 'ALL_CITIES' : filters.city ? 'CITY' : 'ALL_CITIES';
      const urlLocsKey = (filters.localities || []).join('|');
      const ctxLocsKey = (selectedLocalities || []).join('|');
      const differs =
        urlMode !== locationMode ||
        (urlMode === 'CITY' && (filters.city.toLowerCase() !== (selectedCity || '').toLowerCase() || urlLocsKey !== ctxLocsKey));
      if (differs) {
        applyUrlLocation({
          city: filters.city,
          localities: filters.localities,
          locationMode: urlMode,
        });
      }
    }
  }, [
    isLocationInitialized,
    hasExplicitUrlLocation,
    filters.city,
    filters.locationMode,
    filters.localities,
    locationMode,
    selectedCity,
    selectedLocalities,
    filters,
    setSearchParams,
    applyUrlLocation,
  ]);

  // Keep search input synced on Back/Forward navigation
  useEffect(() => {
    setSearchInput(filters.search);
  }, [filters.search]);

  const commitFilters = useCallback(
    (nextFilters, { replace = true } = {}) => {
      const sp = serializeFiltersToSearchParams(nextFilters);
      setSearchParams(sp, { replace });
    },
    [setSearchParams]
  );

  // Resolve exact recognized city names (handles zero-listing cities like Kurnool & aliases like Bangalore -> Bengaluru)
  const resolveAndCommitSearch = useCallback(
    async (rawVal, { replace = false, allowPartialFallback = true } = {}) => {
      const trimmed = cleanLocationText(rawVal);
      resolveAbortRef.current?.abort();

      if (!trimmed) {
        commitFilters({ ...filters, search: '' }, { replace });
        return;
      }

      const controller = new AbortController();
      resolveAbortRef.current = controller;

      try {
        const normalizedAttempt = normalizeCityInput(trimmed).toLowerCase();
        const suggestions = await locationService.searchLocations(trimmed, {
          includeProperties: false,
          limit: 5,
          signal: controller.signal,
        });
        if (controller.signal.aborted) return;

        const exactCityMatch = (suggestions || []).find(
          (s) =>
            s.type === 'CITY' &&
            s.city &&
            (s.city.toLowerCase() === trimmed.toLowerCase() ||
              s.city.toLowerCase() === normalizedAttempt)
        );

        if (exactCityMatch) {
          setSearchInput('');
          await selectCity(exactCityMatch.city, {
            state: exactCityMatch.state || '',
            source: 'MANUAL',
            persist: true,
          });
          commitFilters(
            {
              ...filters,
              search: '',
              city: exactCityMatch.city,
              locationMode: '',
              localities: [],
            },
            { replace: false }
          );
          return;
        }
      } catch {
        if (controller.signal.aborted) return;
      }

      if (allowPartialFallback) {
        commitFilters({ ...filters, search: trimmed }, { replace });
      }
    },
    [commitFilters, filters, selectCity]
  );

  // Debounce free-text search into URL without creating history spam
  const handleSearchChange = (val) => {
    setSearchInput(val);
    clearTimeout(searchTimerRef.current);
    searchTimerRef.current = setTimeout(() => {
      resolveAndCommitSearch(val, { replace: true, allowPartialFallback: true });
    }, 350);
  };

  useEffect(
    () => () => {
      clearTimeout(searchTimerRef.current);
      resolveAbortRef.current?.abort();
    },
    []
  );

  // Wait until initial location priority resolves before issuing the search request
  const readyToFetch = isLocationInitialized && (hasExplicitUrlLocation || urlBootstrappedRef.current);
  const filtersKey = searchParams.toString();

  const fetchPage = useCallback(
    async (targetPage = 0, { append = false } = {}) => {
      if (!readyToFetch) return;

      abortRef.current?.abort();
      const controller = new AbortController();
      abortRef.current = controller;

      if (append) setIsLoadingMore(true);
      else setIsLoading(true);
      setError('');

      try {
        const parsed = parseFiltersFromSearchParams(new URLSearchParams(filtersKey));
        const res = await discoveryService.searchFlats(
          { ...parsed, page: targetPage, size: PAGE_SIZE },
          { signal: controller.signal }
        );
        const incoming = res?.items || [];
        setItems((prev) => {
          if (!append) return incoming;
          const seen = new Set(prev.map((p) => p.listingId));
          return [...prev, ...incoming.filter((p) => !seen.has(p.listingId))];
        });
        setPage(res?.page ?? targetPage);
        setTotalElements(res?.totalElements ?? incoming.length);
        setHasNext(Boolean(res?.hasNext));
        setAvailableCities(res?.availableCities || []);
        setEmptyReason(res?.emptyReason || 'NONE');
      } catch (err) {
        if (err?.name === 'AbortError') return;
        setError(err?.message || 'Unable to load flats right now. Please try again.');
      } finally {
        if (abortRef.current === controller) {
          setIsLoading(false);
          setIsLoadingMore(false);
        }
      }
    },
    [filtersKey, readyToFetch]
  );

  useEffect(() => {
    fetchPage(0, { append: false });
    return () => abortRef.current?.abort();
  }, [fetchPage]);

  // Restore scroll position once after returning from Property Details
  useEffect(() => {
    if (isLoading || scrollRestoredRef.current) return;
    scrollRestoredRef.current = true;
    try {
      const savedY = sessionStorage.getItem(SCROLL_STORAGE_KEY);
      if (savedY) {
        sessionStorage.removeItem(SCROLL_STORAGE_KEY);
        window.scrollTo({ top: Number(savedY) || 0, behavior: 'auto' });
      }
    } catch {
      // Ignore storage errors
    }
  }, [isLoading]);

  const handleOpenProperty = (listingId) => {
    try {
      sessionStorage.setItem(SCROLL_STORAGE_KEY, String(window.scrollY || 0));
    } catch {
      // Ignore storage errors
    }
    navigate(`/find-flat/${listingId}`, {
      state: { fromSearch: `${location.pathname}${location.search}` },
    });
  };

  // Optional one-click personalization from saved Discovery Preferences
  const discoveryPref = profile?.discoveryPreferences;
  const hasSavedPrefs = Boolean(
    discoveryPref?.preferredCity ||
      discoveryPref?.preferredLocalities?.length ||
      discoveryPref?.maximumBudget ||
      discoveryPref?.minimumBudget ||
      (discoveryPref?.furnishingPreference && discoveryPref.furnishingPreference !== 'FLEXIBLE') ||
      (discoveryPref?.roomSharingPreference && discoveryPref.roomSharingPreference !== 'FLEXIBLE')
  );

  const handleUseMyPreferences = async () => {
    if (!discoveryPref) return;
    clearTimeout(searchTimerRef.current);
    setSearchInput('');
    const next = { ...EMPTY_FILTERS, sort: filters.sort };
    const preferredCity = discoveryPref.preferredCity || profile?.personalInfo?.currentCity || '';
    if (preferredCity) {
      const canonical = normalizeCityInput(preferredCity);
      next.city = canonical;
      next.locationMode = '';
      if (discoveryPref.preferredLocalities?.length) {
        next.localities = [...discoveryPref.preferredLocalities];
      }
      await selectCity(canonical, {
        localities: next.localities,
        source: discoveryPref.preferredCity ? 'DISCOVERY_PREFERENCE' : 'PROFILE',
        persist: true,
      });
    } else {
      next.locationMode = 'ALL_CITIES';
      await selectAllCities({ source: 'DISCOVERY_PREFERENCE', persist: true });
    }
    if (discoveryPref.minimumBudget) next.minimumRent = String(Math.round(discoveryPref.minimumBudget));
    if (discoveryPref.maximumBudget) next.maximumRent = String(Math.round(discoveryPref.maximumBudget));
    if (discoveryPref.furnishingPreference && discoveryPref.furnishingPreference !== 'FLEXIBLE') {
      next.furnishingTypes = [discoveryPref.furnishingPreference];
    }
    if (discoveryPref.roomSharingPreference === 'PRIVATE_ROOM') {
      next.listingType = 'PRIVATE_ROOM';
    } else if (
      discoveryPref.roomSharingPreference === 'DOUBLE_SHARING' ||
      discoveryPref.roomSharingPreference === 'TRIPLE_SHARING'
    ) {
      next.listingType = 'SHARED_ROOM';
    }
    commitFilters(next, { replace: false });
  };

  // Clear ALL filters AND switch to ALL_CITIES
  const handleClearAll = async () => {
    clearTimeout(searchTimerRef.current);
    setSearchInput('');
    await selectAllCities({ source: 'MANUAL', persist: true });
    commitFilters({ ...EMPTY_FILTERS, locationMode: 'ALL_CITIES', sort: filters.sort }, { replace: false });
  };

  // Clear ONLY non-location filters (preserves active city!)
  const handleClearFiltersKeepCity = () => {
    clearTimeout(searchTimerRef.current);
    setSearchInput('');
    commitFilters(clearNonLocationFilters(filters), { replace: false });
  };

  // Clear ONLY keyword search
  const handleClearSearch = () => {
    clearTimeout(searchTimerRef.current);
    setSearchInput('');
    commitFilters({ ...filters, search: '' }, { replace: true });
  };

  // Remove individual chip (removing city chip switches to ALL_CITIES)
  const handleRemoveChip = async (chip) => {
    const next = removeChipFromFilters(filters, chip);
    if (chip.key === 'city') {
      await selectAllCities({ source: 'MANUAL', persist: true });
    } else if (chip.key === 'localities' && filters.city) {
      await selectCity(filters.city, {
        localities: next.localities,
        source: 'MANUAL',
        persist: false,
      });
    }
    commitFilters(next, { replace: false });
  };

  const chips = useMemo(() => buildFilterChips(filters), [filters]);
  const advancedCount = useMemo(() => countAdvancedFilters(filters), [filters]);

  // Distinct empty states (Cases 1–4)
  const renderEmptyState = () => {
    if (emptyReason === 'NO_LISTINGS_IN_CITY' && filters.city) {
      return (
        <EmptyResults
          title={`No homes available in ${filters.city} yet`}
          description={
            availableCities.length > 0
              ? `Explore available flats in ${availableCities.slice(0, 3).join(', ')} or browse all cities.`
              : 'Check back soon as new property owners publish homes.'
          }
          primaryLabel="Browse all cities"
          onPrimary={handleClearAll}
          secondaryLabel={filters.search ? 'Clear search' : undefined}
          onSecondary={filters.search ? handleClearSearch : undefined}
        />
      );
    }

    if (emptyReason === 'NO_KEYWORD_MATCH' && filters.search) {
      return (
        <EmptyResults
          title={`No homes matched "${filters.search}"`}
          description="Check the spelling, try a recognized city or locality, or clear your search."
          primaryLabel="Clear search"
          onPrimary={handleClearSearch}
          secondaryLabel="Browse all cities"
          onSecondary={handleClearAll}
        />
      );
    }

    if (emptyReason === 'NO_LISTINGS_ANYWHERE') {
      return (
        <EmptyResults
          title="No published flats yet"
          description="When property owners publish flats, they will appear here."
          primaryLabel={filters.city || filters.search ? 'Browse all cities' : undefined}
          onPrimary={filters.city || filters.search ? handleClearAll : undefined}
        />
      );
    }

    return (
      <EmptyResults
        title="No homes match your filters"
        description={
          filters.city
            ? `Try increasing your budget or removing a few filters in ${filters.city}.`
            : 'Try increasing your budget or removing a few filters.'
        }
        primaryLabel="Clear filters"
        onPrimary={handleClearFiltersKeepCity}
        secondaryLabel="Browse all cities"
        onSecondary={handleClearAll}
      />
    );
  };

  return (
    <div className="fd-page">
      {/* Page Heading + Saved button */}
      <header className="fd-header">
        <h1 className="fd-header__title">Find a flat</h1>
        <button
          type="button"
          className="fd-saved-pill"
          onClick={() => navigate('/saved')}
        >
          <Heart
            size={16}
            strokeWidth={2}
            fill={savedCount > 0 ? '#FF6855' : 'none'}
            color={savedCount > 0 ? '#FF6855' : '#262B31'}
          />
          <span>Saved ({savedCount})</span>
        </button>
      </header>

      {/* Single horizontal Search & Quick Filter bar */}
      <div className="fd-search-row">
        <PropertySearchBar
          value={searchInput}
          onChange={handleSearchChange}
          onClear={handleClearSearch}
          onSubmit={(q) => {
            clearTimeout(searchTimerRef.current);
            resolveAndCommitSearch(q, { replace: false, allowPartialFallback: true });
          }}
          onSelectSuggestion={async (s) => {
            clearTimeout(searchTimerRef.current);
            resolveAbortRef.current?.abort();
            const itemType = s.type === 'LISTING' ? 'PROPERTY' : s.type;
            if (itemType === 'PROPERTY' && s.listingId) {
              handleOpenProperty(s.listingId);
            } else if (itemType === 'LOCALITY' && s.locality) {
              setSearchInput('');
              const targetCity = s.city || filters.city;
              if (targetCity) {
                await selectCity(targetCity, {
                  state: s.state || '',
                  locality: s.locality,
                  source: 'MANUAL',
                  persist: true,
                });
              }
              commitFilters(
                { ...filters, search: '', city: targetCity, locationMode: targetCity ? '' : 'ALL_CITIES', localities: [s.locality] },
                { replace: false }
              );
            } else if (s.city) {
              setSearchInput('');
              await selectCity(s.city, { state: s.state || '', source: 'MANUAL', persist: true });
              commitFilters(
                { ...filters, search: '', city: s.city, locationMode: '', localities: [] },
                { replace: false }
              );
            }
          }}
        />

        <QuickFilters
          minimumRent={filters.minimumRent}
          maximumRent={filters.maximumRent}
          availableNow={filters.availableNow}
          advancedCount={advancedCount}
          onBudgetChange={(min, max) =>
            commitFilters({ ...filters, minimumRent: min, maximumRent: max }, { replace: false })
          }
          onToggleAvailableNow={() =>
            commitFilters({ ...filters, availableNow: !filters.availableNow }, { replace: false })
          }
          onOpenFilters={() => setFilterModalOpen(true)}
        />
      </div>

      {/* Category Tabs + Sorting */}
      <PropertyCategoryTabs
        activeType={filters.listingType}
        sort={filters.sort}
        onSelectType={(nextType) => commitFilters({ ...filters, listingType: nextType }, { replace: false })}
        onSortChange={(nextSort) => commitFilters({ ...filters, sort: nextSort }, { replace: false })}
      />

      {/* Results Count + Optional "Use my preferences" + Active Chips */}
      <div className="fd-results-bar">
        <div className="fd-results-bar__left">
          <p className="fd-results-count">
            {!readyToFetch || (isLoading && items.length === 0)
              ? 'Finding flats…'
              : formatResultsHeading(totalElements, filters)}
          </p>
          {hasSavedPrefs && (
            <button
              type="button"
              className="fd-pref-btn"
              onClick={handleUseMyPreferences}
            >
              <Sparkles size={13} strokeWidth={2} />
              <span>Use my preferences</span>
            </button>
          )}
        </div>

        <ActiveFilterChips
          chips={chips}
          onRemove={handleRemoveChip}
          onClearAll={handleClearAll}
        />
      </div>

      {/* Grid / Error / Empty states */}
      {error ? (
        <div className="fd-empty" role="alert">
          <h2 className="fd-empty__title">Unable to load flats</h2>
          <p className="fd-empty__desc">{error}</p>
          <div className="fd-empty__actions">
            <Button variant="primary" size="sm" onClick={() => fetchPage(0, { append: false })}>
              Retry
            </Button>
          </div>
        </div>
      ) : readyToFetch && !isLoading && items.length === 0 ? (
        renderEmptyState()
      ) : (
        <>
          <PropertyGrid
            items={items}
            isLoading={!readyToFetch || isLoading || isLoadingMore}
            onOpenProperty={handleOpenProperty}
          />

          {hasNext && !isLoading && (
            <div className="fd-load-more">
              <Button
                variant="secondary"
                disabled={isLoadingMore}
                onClick={() => fetchPage(page + 1, { append: true })}
              >
                {isLoadingMore ? 'Loading more…' : 'Load more flats'}
              </Button>
            </div>
          )}
        </>
      )}

      {/* Advanced Filter Modal */}
      <AdvancedFilterModal
        isOpen={filterModalOpen}
        initialFilters={filters}
        onClose={() => setFilterModalOpen(false)}
        onApply={async (next) => {
          const normalizedCity = next.city ? normalizeCityInput(next.city) : '';
          const updated = {
            ...next,
            city: normalizedCity,
            locationMode: normalizedCity ? '' : 'ALL_CITIES',
          };
          if (normalizedCity !== filters.city) {
            if (normalizedCity) {
              await selectCity(normalizedCity, {
                localities: updated.localities,
                source: 'MANUAL',
                persist: true,
              });
            } else {
              await selectAllCities({ source: 'MANUAL', persist: true });
            }
          }
          commitFilters(updated, { replace: false });
        }}
      />
    </div>
  );
}
