import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { ArrowUpDown, ChevronDown, Eye, EyeOff, SlidersHorizontal, X } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { useLocationSelection } from '../../location/hooks/useLocationSelection';
import { locationService } from '../../location/services/locationService';
import { cleanLocationText, normalizeCityInput } from '../../location/utils/locationNormalizer';
import { useFlatmateContext } from '../context/FlatmateContext';
import { flatmateService } from '../services/flatmateService';
import {
  buildFlatmateChips,
  countFlatmateAdvancedFilters,
  EMPTY_FLATMATE_FILTERS,
  FLATMATE_BUDGET_PRESETS,
  parseFlatmateFilters,
  removeFlatmateChip,
  serializeFlatmateFilters,
} from '../utils/flatmateFilterUtils';
import { formatPeopleHeading } from '../utils/flatmateFormatters';
import { FlatmateTabs } from '../components/FlatmateTabs';
import { FlatmateSearchBar } from '../components/FlatmateSearchBar';
import { FlatmateCategoryChips } from '../components/FlatmateCategoryChips';
import { FlatmateGrid } from '../components/FlatmateGrid';
import { FlatmateFiltersModal } from '../components/FlatmateFiltersModal';
import { FlatmateProfileModal } from '../components/FlatmateProfileModal';
import { FlatmateEmptyState } from '../components/FlatmateEmptyState';
import { VisibilityBanner } from '../components/VisibilityBanner';
import '../styles/flatmate.css';
import '../styles/flatmateCard.css';
import '../styles/flatmateFilters.css';
import '../styles/flatmateProfile.css';
import '../styles/connections.css';
import '../styles/visibility.css';

const PAGE_SIZE = 12;

export function FindFlatmatePage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const location = useLocation();
  const navigate = useNavigate();
  const {
    selectedCity,
    locationMode,
    isInitialized: isLocationInitialized,
    selectCity,
    selectAllCities,
    applyUrlLocation,
    setIsDropdownOpen: setLocationDropdownOpen,
  } = useLocationSelection();

  const {
    myProfile,
    isVisible,
    isLoading: isProfileLoading,
    bannerDismissed,
    dismissBanner,
    openVisibilityModal,
    setLastDiscoverSearch,
  } = useFlatmateContext();

  const filters = useMemo(() => parseFlatmateFilters(searchParams), [searchParams]);
  const [searchInput, setSearchInput] = useState(filters.search);
  const [budgetOpen, setBudgetOpen] = useState(false);
  const [customMin, setCustomMin] = useState('');
  const [customMax, setCustomMax] = useState('');
  const [filtersOpen, setFiltersOpen] = useState(false);
  const [activeProfileId, setActiveProfileId] = useState(null);

  const [items, setItems] = useState([]);
  const [page, setPage] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [hasNext, setHasNext] = useState(false);
  const [emptyReason, setEmptyReason] = useState('NONE');
  const [availableCities, setAvailableCities] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [isLoadingMore, setIsLoadingMore] = useState(false);
  const [error, setError] = useState('');

  const abortRef = useRef(null);
  const resolveAbortRef = useRef(null);
  const timerRef = useRef(null);
  const budgetRef = useRef(null);
  const urlBootstrappedRef = useRef(false);

  const hasExplicitUrlLocation = useMemo(
    () => searchParams.has('city') || searchParams.get('locationMode') === 'ALL_CITIES',
    [searchParams]
  );

  // Persist current discovery query so returning from Saved/Requests/Connections preserves filters!
  useEffect(() => {
    setLastDiscoverSearch(location.search);
  }, [location.search, setLastDiscoverSearch]);

  // Synchronize LocationContext <-> URL (no conflicting filters, no history spam)
  useEffect(() => {
    if (!isLocationInitialized) return;
    if (!urlBootstrappedRef.current) {
      urlBootstrappedRef.current = true;
      if (!hasExplicitUrlLocation) {
        const next = { ...filters };
        if (locationMode === 'CITY' && selectedCity) {
          next.city = selectedCity;
          next.locationMode = '';
        } else {
          next.city = '';
          next.locationMode = 'ALL_CITIES';
        }
        setSearchParams(serializeFlatmateFilters(next), { replace: true });
        return;
      }
    }
    if (hasExplicitUrlLocation) {
      const urlMode = filters.locationMode === 'ALL_CITIES' ? 'ALL_CITIES' : filters.city ? 'CITY' : 'ALL_CITIES';
      const differs =
        urlMode !== locationMode ||
        (urlMode === 'CITY' && filters.city.toLowerCase() !== (selectedCity || '').toLowerCase());
      if (differs) {
        applyUrlLocation({ city: filters.city, locationMode: urlMode });
      }
    }
  }, [isLocationInitialized, hasExplicitUrlLocation, filters, locationMode, selectedCity, setSearchParams, applyUrlLocation]);

  useEffect(() => {
    setSearchInput(filters.search);
  }, [filters.search]);

  useEffect(() => {
    const closeBudget = (e) => {
      if (budgetRef.current && !budgetRef.current.contains(e.target)) setBudgetOpen(false);
    };
    document.addEventListener('mousedown', closeBudget);
    return () => document.removeEventListener('mousedown', closeBudget);
  }, []);

  const commitFilters = useCallback(
    (next, { replace = true } = {}) => {
      setSearchParams(serializeFlatmateFilters(next), { replace });
    },
    [setSearchParams]
  );

  // Smart city resolution so searching "Kurnool" replaces "Bengaluru" cleanly!
  const resolveAndCommitSearch = useCallback(
    async (rawVal, { replace = true } = {}) => {
      const trimmed = cleanLocationText(rawVal);
      resolveAbortRef.current?.abort();
      if (!trimmed) {
        commitFilters({ ...filters, search: '' }, { replace });
        return;
      }
      const controller = new AbortController();
      resolveAbortRef.current = controller;
      try {
        const norm = normalizeCityInput(trimmed).toLowerCase();
        const suggestions = await locationService.searchLocations(trimmed, {
          includeProperties: false,
          limit: 5,
          signal: controller.signal,
        });
        if (controller.signal.aborted) return;
        const exactCity = (suggestions || []).find(
          (s) => s.type === 'CITY' && s.city && (s.city.toLowerCase() === trimmed.toLowerCase() || s.city.toLowerCase() === norm)
        );
        if (exactCity) {
          setSearchInput('');
          await selectCity(exactCity.city, { state: exactCity.state || '', source: 'MANUAL', persist: true });
          commitFilters({ ...filters, search: '', city: exactCity.city, locationMode: '', localities: [] }, { replace: false });
          return;
        }
      } catch {
        if (controller.signal.aborted) return;
      }
      commitFilters({ ...filters, search: trimmed }, { replace });
    },
    [commitFilters, filters, selectCity]
  );

  const handleSearchChange = (val) => {
    setSearchInput(val);
    clearTimeout(timerRef.current);
    timerRef.current = setTimeout(() => {
      resolveAndCommitSearch(val, { replace: true });
    }, 350);
  };

  useEffect(() => () => {
    clearTimeout(timerRef.current);
    resolveAbortRef.current?.abort();
  }, []);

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
        const parsed = parseFlatmateFilters(new URLSearchParams(filtersKey));
        const res = await flatmateService.searchFlatmates(
          { ...parsed, page: targetPage, size: PAGE_SIZE },
          { signal: controller.signal }
        );
        const incoming = res?.items || [];
        setItems((prev) => {
          if (!append) return incoming;
          const seen = new Set(prev.map((x) => x.profileId));
          return [...prev, ...incoming.filter((x) => !seen.has(x.profileId))];
        });
        setPage(res?.page ?? targetPage);
        setTotalElements(res?.totalElements ?? incoming.length);
        setHasNext(Boolean(res?.hasNext));
        setEmptyReason(res?.emptyReason || 'NONE');
        setAvailableCities(res?.availableCities || []);
      } catch (err) {
        if (err?.name === 'AbortError') return;
        setError(err?.message || 'Unable to load flatmates right now.');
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

  const handleBrowseAllCities = async () => {
    clearTimeout(timerRef.current);
    setSearchInput('');
    await selectAllCities({ source: 'MANUAL', persist: true });
    commitFilters({ ...EMPTY_FLATMATE_FILTERS, locationMode: 'ALL_CITIES', sort: filters.sort }, { replace: false });
  };

  const handleRemoveChip = async (chip) => {
    const next = removeFlatmateChip(filters, chip);
    if (chip.key === 'city') {
      await selectAllCities({ source: 'MANUAL', persist: true });
    }
    commitFilters(next, { replace: false });
  };

  const handleConnectionChange = (profileId, next) => {
    setItems((prev) =>
      prev.map((it) =>
        it.profileId === profileId
          ? { ...it, connectionStatus: next.status, connectionRequestId: next.requestId, incomingRequest: next.incomingRequest }
          : it
      )
    );
  };

  const handleBlocked = (profileId) => {
    setItems((prev) => prev.filter((it) => it.profileId !== profileId));
    setTotalElements((t) => Math.max(0, t - 1));
  };

  const chips = useMemo(() => buildFlatmateChips(filters), [filters]);
  const advancedCount = useMemo(() => countFlatmateAdvancedFilters(filters), [filters]);
  const budgetLabel = filters.minimumBudget && filters.maximumBudget
    ? `₹${Number(filters.minimumBudget).toLocaleString('en-IN')}–₹${Number(filters.maximumBudget).toLocaleString('en-IN')}`
    : filters.maximumBudget
    ? `Up to ₹${Number(filters.maximumBudget).toLocaleString('en-IN')}`
    : 'Monthly budget';

  return (
    <div className="fm-page">
      {/* Header + Visibility button */}
      <header className="fm-header">
        <h1 className="fm-header__title">Find a flatmate</h1>
        {isProfileLoading && !myProfile ? (
          <span className="fm-vis-btn-skel" aria-label="Loading visibility status">
            <span className="fm-skel fm-skel--vis-btn" />
          </span>
        ) : (
          <button
            type="button"
            className={`fm-vis-btn ${isVisible ? 'is-visible' : ''}`}
            onClick={openVisibilityModal}
            aria-label={`My visibility: ${isVisible ? 'Visible' : 'Hidden'}. Click to configure.`}
          >
            {isVisible ? <Eye size={15} strokeWidth={2} /> : <EyeOff size={15} strokeWidth={2} />}
            <span>{isVisible ? 'Visible' : 'Hidden'}</span>
            <ChevronDown size={14} strokeWidth={2} />
          </button>
        )}
      </header>

      <VisibilityBanner
        show={!isProfileLoading && Boolean(myProfile) && !isVisible && !bannerDismissed}
        onMakeVisible={openVisibilityModal}
        onDismiss={dismissBanner}
      />

      <FlatmateTabs activeTab="discover" />

      {/* Search & Quick Filters Row */}
      <div className="fm-search-row">
        <FlatmateSearchBar
          value={searchInput}
          onChange={handleSearchChange}
          onClear={() => {
            clearTimeout(timerRef.current);
            setSearchInput('');
            commitFilters({ ...filters, search: '' }, { replace: true });
          }}
          onSubmit={(q) => {
            clearTimeout(timerRef.current);
            resolveAndCommitSearch(q, { replace: false });
          }}
          onSelectSuggestion={async (s) => {
            clearTimeout(timerRef.current);
            resolveAbortRef.current?.abort();
            setSearchInput('');
            if (s.city) {
              await selectCity(s.city, {
                state: s.state || '',
                locality: s.type === 'LOCALITY' ? s.locality : null,
                source: 'MANUAL',
                persist: true,
              });
              commitFilters(
                {
                  ...filters,
                  search: '',
                  city: s.city,
                  locationMode: '',
                  localities: s.type === 'LOCALITY' && s.locality ? [s.locality] : [],
                },
                { replace: false }
              );
            }
          }}
        />

        <div className="fm-quick-filters">
          <div className="fm-budget-wrap" ref={budgetRef}>
            <button
              type="button"
              className={`fm-control-btn ${filters.minimumBudget || filters.maximumBudget ? 'is-active' : ''}`}
              onClick={() => {
                setCustomMin(filters.minimumBudget);
                setCustomMax(filters.maximumBudget);
                setBudgetOpen((o) => !o);
              }}
            >
              <span>{budgetLabel}</span>
              <ChevronDown size={14} />
            </button>

            {budgetOpen && (
              <div className="fm-budget-panel">
                {FLATMATE_BUDGET_PRESETS.map((p) => (
                  <button
                    key={p.label}
                    type="button"
                    className={`fm-budget-opt ${filters.minimumBudget === p.min && filters.maximumBudget === p.max ? 'is-selected' : ''}`}
                    onClick={() => {
                      commitFilters({ ...filters, minimumBudget: p.min, maximumBudget: p.max }, { replace: false });
                      setBudgetOpen(false);
                    }}
                  >
                    {p.label}
                  </button>
                ))}
                <div className="fm-budget-custom">
                  <div className="fm-budget-custom__row">
                    <input type="number" min={0} placeholder="Min" className="pf-input" value={customMin} onChange={(e) => setCustomMin(e.target.value)} />
                    <input type="number" min={0} placeholder="Max" className="pf-input" value={customMax} onChange={(e) => setCustomMax(e.target.value)} />
                  </div>
                  <button
                    type="button"
                    className="fm-btn-primary-sm"
                    onClick={() => {
                      commitFilters({ ...filters, minimumBudget: customMin, maximumBudget: customMax }, { replace: false });
                      setBudgetOpen(false);
                    }}
                  >
                    Apply
                  </button>
                </div>
              </div>
            )}
          </div>

          <button type="button" className="fm-filters-btn" onClick={() => setFiltersOpen(true)}>
            <SlidersHorizontal size={15} strokeWidth={2} />
            <span>Filters</span>
            {advancedCount > 0 && <span className="fm-filters-count">{advancedCount}</span>}
          </button>
        </div>
      </div>

      {/* Category Chips + Sorting */}
      <div className="fm-cats-row">
        <FlatmateCategoryChips
          value={filters.intent}
          onChange={(nextIntent) => commitFilters({ ...filters, intent: nextIntent }, { replace: false })}
        />

        <div className="fm-sort-wrap">
          <ArrowUpDown size={14} aria-hidden="true" />
          <select
            className="fm-sort-select"
            aria-label="Sort flatmates"
            value={filters.sort}
            onChange={(e) => commitFilters({ ...filters, sort: e.target.value }, { replace: false })}
          >
            <option value="BEST_MATCH">Best match</option>
            <option value="BUDGET_ASC">Lowest budget</option>
            <option value="BUDGET_DESC">Highest budget</option>
            <option value="EARLIEST_MOVE_IN">Earliest move-in</option>
            <option value="NEWEST">Newest profiles</option>
          </select>
        </div>
      </div>

      {/* Results Count + Active Chips */}
      <div className="fm-results-bar">
        <p className="fm-results-count">
          {!readyToFetch || (isLoading && items.length === 0)
            ? 'Finding flatmates…'
            : formatPeopleHeading(totalElements, filters)}
        </p>

        {chips.length > 0 && (
          <div className="fm-active-chips">
            {chips.map((chip) => (
              <button
                key={`${chip.key}-${chip.value || chip.label}`}
                type="button"
                className="fm-filter-chip"
                onClick={() => handleRemoveChip(chip)}
              >
                <span>{chip.label}</span>
                <X size={12} />
              </button>
            ))}
            <button type="button" className="fm-clear-link" onClick={handleBrowseAllCities}>
              Clear all
            </button>
          </div>
        )}
      </div>

      {/* Grid / Error / Empty States */}
      {error ? (
        <FlatmateEmptyState
          title="Unable to load flatmates"
          description={error}
          primaryLabel="Retry"
          onPrimary={() => fetchPage(0, { append: false })}
        />
      ) : readyToFetch && !isLoading && items.length === 0 ? (
        emptyReason === 'NO_PROFILES_ANYWHERE' ? (
          <FlatmateEmptyState
            title="No flatmates are discoverable yet"
            description="Profiles appear here when people choose to make themselves visible."
            primaryLabel={!isVisible ? 'Make me visible' : undefined}
            onPrimary={!isVisible ? openVisibilityModal : undefined}
          />
        ) : emptyReason === 'NO_PROFILES_IN_CITY' && filters.city ? (
          <FlatmateEmptyState
            title={`No flatmates available in ${filters.city} yet`}
            description="Try exploring another city or browse all cities."
            primaryLabel="Change location"
            onPrimary={() => setLocationDropdownOpen(true)}
            secondaryLabel="Browse all cities"
            onSecondary={handleBrowseAllCities}
          />
        ) : emptyReason === 'NO_KEYWORD_MATCH' && filters.search ? (
          <FlatmateEmptyState
            title="No profiles found for your search"
            description={`No visible flatmates matched "${filters.search}".`}
            primaryLabel="Clear search"
            onPrimary={() => {
              clearTimeout(timerRef.current);
              setSearchInput('');
              commitFilters({ ...filters, search: '' }, { replace: false });
            }}
          />
        ) : (
          <FlatmateEmptyState
            title="No flatmates match your filters"
            description="Try adjusting your budget or removing a few filters."
            primaryLabel="Clear filters"
            onPrimary={() =>
              commitFilters(
                { ...EMPTY_FLATMATE_FILTERS, city: filters.city, locationMode: filters.locationMode, sort: filters.sort },
                { replace: false }
              )
            }
            secondaryLabel="Browse all cities"
            onSecondary={handleBrowseAllCities}
          />
        )
      ) : (
        <>
          <FlatmateGrid
            items={items}
            isLoading={!readyToFetch || isLoading || isLoadingMore}
            onOpen={(pid) => setActiveProfileId(pid)}
            onOpenCompatibility={(pid) => setActiveProfileId(pid)}
            onConnectionChange={handleConnectionChange}
          />

          {hasNext && !isLoading && (
            <div className="fm-load-more">
              <Button variant="secondary" disabled={isLoadingMore} onClick={() => fetchPage(page + 1, { append: true })}>
                {isLoadingMore ? 'Loading more…' : 'Load more people'}
              </Button>
            </div>
          )}
        </>
      )}

      {/* Modals */}
      <FlatmateFiltersModal
        isOpen={filtersOpen}
        initialFilters={filters}
        onClose={() => setFiltersOpen(false)}
        onApply={(next) => commitFilters(next, { replace: false })}
      />

      <FlatmateProfileModal
        profileId={activeProfileId}
        onClose={() => setActiveProfileId(null)}
        onBlocked={handleBlocked}
        onConnectionChange={handleConnectionChange}
      />
    </div>
  );
}
