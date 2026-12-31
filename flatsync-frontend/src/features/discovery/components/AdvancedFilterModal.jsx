import { useEffect, useMemo, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { MOTION_EASE } from '../../../animations/motionConfig';
import {
  BHK_OPTIONS,
  LISTING_FURNISHING_OPTIONS,
  LISTING_PREF_FIELDS,
  PROPERTY_TYPE_OPTIONS,
} from '../../listings/constants/listingOptions';
import {
  CITY_NAMES,
  getSuggestedLocalities,
  normalizeCityName,
} from '../../listings/constants/indianLocations';
import { listingService } from '../../listings/services/listingService';
import { discoveryService } from '../services/discoveryService';
import { EMPTY_FILTERS } from '../utils/propertyFilterUtils';
import '../styles/propertyFilters.css';

const PRIMARY_AMENITY_CODES = [
  'WIFI',
  'AIR_CONDITIONER',
  'WASHING_MACHINE',
  'REFRIGERATOR',
  'POWER_BACKUP',
  'DRINKING_WATER',
  'LIFT',
  'CAR_PARKING',
  'BIKE_PARKING',
  'SECURITY',
  'CCTV',
  'GYM',
  'SWIMMING_POOL',
  'ATTACHED_BATHROOM',
  'BALCONY',
];

const PREF_FILTER_KEYS = [
  'foodPreference',
  'smokingPolicy',
  'drinkingPolicy',
  'petPolicy',
  'guestPolicy',
  'cleanlinessPreference',
  'sleepSchedule',
];

export function AdvancedFilterModal({
  isOpen,
  initialFilters,
  onClose,
  onApply,
}) {
  const [draft, setDraft] = useState(initialFilters || EMPTY_FILTERS);
  const [amenityCatalog, setAmenityCatalog] = useState([]);
  const [showAllAmenities, setShowAllAmenities] = useState(false);
  const [localityQuery, setLocalityQuery] = useState('');
  const [previewCount, setPreviewCount] = useState(null);
  const [countLoading, setCountLoading] = useState(false);
  const modalRef = useRef(null);
  const countTimerRef = useRef(null);

  useScrollLock(isOpen);

  // Sync draft when opening
  useEffect(() => {
    if (!isOpen) return;
    setDraft({ ...EMPTY_FILTERS, ...initialFilters });
    setLocalityQuery('');
    setShowAllAmenities(false);
  }, [isOpen, initialFilters]);

  // Fetch amenity catalog once
  useEffect(() => {
    if (!isOpen || amenityCatalog.length > 0) return;
    listingService.getAmenitiesCatalog().then(setAmenityCatalog).catch(() => {});
  }, [isOpen, amenityCatalog.length]);

  // Escape key & focus modal
  useEffect(() => {
    if (!isOpen) return undefined;
    const prevFocus = document.activeElement;
    modalRef.current?.focus();
    const onKey = (e) => {
      if (e.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('keydown', onKey);
      prevFocus?.focus?.();
    };
  }, [isOpen, onClose]);

  // Debounced preview count (lightweight size=1 query) — does NOT refresh main results grid!
  useEffect(() => {
    if (!isOpen) return undefined;
    clearTimeout(countTimerRef.current);
    setCountLoading(true);
    const controller = new AbortController();
    countTimerRef.current = setTimeout(() => {
      discoveryService
        .searchFlats({ ...draft, page: 0, size: 1 }, { signal: controller.signal })
        .then((res) => setPreviewCount(res?.totalElements ?? 0))
        .catch(() => {})
        .finally(() => setCountLoading(false));
    }, 280);
    return () => {
      clearTimeout(countTimerRef.current);
      controller.abort();
    };
  }, [draft, isOpen]);

  const toggleMulti = (key, value) => {
    setDraft((prev) => {
      const list = prev[key] || [];
      return {
        ...prev,
        [key]: list.includes(value) ? list.filter((v) => v !== value) : [...list, value],
      };
    });
  };

  const suggestedLocalities = useMemo(() => {
    const base = getSuggestedLocalities(draft.city);
    const q = localityQuery.trim().toLowerCase();
    return q ? base.filter((l) => l.toLowerCase().includes(q)) : base;
  }, [draft.city, localityQuery]);

  const primaryAmenities = useMemo(() => {
    const map = new Map(amenityCatalog.map((a) => [a.code, a]));
    return PRIMARY_AMENITY_CODES.map((c) => map.get(c)).filter(Boolean);
  }, [amenityCatalog]);

  const extraAmenities = useMemo(() => {
    const set = new Set(PRIMARY_AMENITY_CODES);
    return amenityCatalog.filter((a) => !set.has(a.code));
  }, [amenityCatalog]);

  const visiblePrefFields = useMemo(() => {
    const isEntire = draft.listingType === 'ENTIRE_FLAT';
    return LISTING_PREF_FIELDS.filter((f) => {
      if (!PREF_FILTER_KEYS.includes(f.key)) return false;
      if (isEntire && (f.key === 'cleanlinessPreference' || f.key === 'sleepSchedule')) return false;
      return true;
    });
  }, [draft.listingType]);

  const handleClearDraft = () => {
    setDraft({ ...EMPTY_FILTERS, listingType: draft.listingType, sort: draft.sort });
  };

  const countLabel = countLoading
    ? 'Show results'
    : previewCount === null
    ? 'Show results'
    : `Show ${previewCount} ${previewCount === 1 ? 'result' : 'results'}`;

  return (
    <AnimatePresence>
      {isOpen && (
        <div className="fd-modal-root" role="dialog" aria-modal="true" aria-labelledby="fd-filter-title">
          <motion.div
            className="fd-modal-backdrop"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.2 }}
            onClick={onClose}
          />

          <motion.div
            ref={modalRef}
            tabIndex={-1}
            className="fd-modal-panel"
            initial={{ opacity: 0, y: 18, scale: 0.985 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 14, scale: 0.985 }}
            transition={{ duration: 0.24, ease: MOTION_EASE }}
          >
            {/* Header */}
            <header className="fd-modal-head">
              <h2 id="fd-filter-title" className="fd-modal-title">Filters</h2>
              <button type="button" className="fs-icon-btn" aria-label="Close filters" onClick={onClose}>
                <X size={20} />
              </button>
            </header>

            {/* Scrollable Body */}
            <div className="fd-modal-body">
              {/* A. Location */}
              <section className="fd-fsec">
                <h3 className="fd-fsec__title">Location</h3>
                <div className="fd-fgrid-2">
                  <div className="pf-form-field">
                    <label htmlFor="fd-f-city" className="pf-label">City</label>
                    <input
                      id="fd-f-city"
                      type="text"
                      list="fd-city-options"
                      placeholder="Any city"
                      className="pf-input"
                      value={draft.city || ''}
                      onChange={(e) => {
                        const raw = e.target.value;
                        setDraft((prev) => ({ ...prev, city: raw, localities: [] }));
                      }}
                      onBlur={(e) => {
                        const norm = normalizeCityName(e.target.value);
                        if (norm && norm !== draft.city) {
                          setDraft((prev) => ({ ...prev, city: norm }));
                        }
                      }}
                    />
                    <datalist id="fd-city-options">
                      {CITY_NAMES.map((c) => <option key={c} value={c} />)}
                    </datalist>
                  </div>

                  <div className="pf-form-field">
                    <label htmlFor="fd-f-loc" className="pf-label">Filter localities</label>
                    <input
                      id="fd-f-loc"
                      type="text"
                      placeholder="Search or add locality"
                      className="pf-input"
                      value={localityQuery}
                      onChange={(e) => setLocalityQuery(e.target.value)}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter' && localityQuery.trim()) {
                          e.preventDefault();
                          toggleMulti('localities', localityQuery.trim());
                          setLocalityQuery('');
                        }
                      }}
                    />
                  </div>
                </div>

                {(suggestedLocalities.length > 0 || draft.localities.length > 0) && (
                  <div className="fd-fchips">
                    {Array.from(new Set([...draft.localities, ...suggestedLocalities.slice(0, 10)])).map((loc) => {
                      const active = draft.localities.includes(loc);
                      return (
                        <button
                          key={loc}
                          type="button"
                          aria-pressed={active}
                          className={`fd-fchip ${active ? 'is-selected' : ''}`}
                          onClick={() => toggleMulti('localities', loc)}
                        >
                          {loc}
                        </button>
                      );
                    })}
                  </div>
                )}
              </section>

              {/* B. Budget */}
              <section className="fd-fsec">
                <h3 className="fd-fsec__title">Budget</h3>
                <div className="fd-fgrid-3">
                  <div className="pf-form-field">
                    <label htmlFor="fd-f-min" className="pf-label">Min rent (₹)</label>
                    <input
                      id="fd-f-min"
                      type="number"
                      min={0}
                      inputMode="numeric"
                      placeholder="0"
                      className="pf-input"
                      value={draft.minimumRent}
                      onChange={(e) => setDraft((prev) => ({ ...prev, minimumRent: e.target.value }))}
                    />
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fd-f-max" className="pf-label">Max rent (₹)</label>
                    <input
                      id="fd-f-max"
                      type="number"
                      min={0}
                      inputMode="numeric"
                      placeholder="Any"
                      className="pf-input"
                      value={draft.maximumRent}
                      onChange={(e) => setDraft((prev) => ({ ...prev, maximumRent: e.target.value }))}
                    />
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fd-f-dep" className="pf-label">Max deposit (₹)</label>
                    <input
                      id="fd-f-dep"
                      type="number"
                      min={0}
                      inputMode="numeric"
                      placeholder="Any"
                      className="pf-input"
                      value={draft.maximumDeposit}
                      onChange={(e) => setDraft((prev) => ({ ...prev, maximumDeposit: e.target.value }))}
                    />
                  </div>
                </div>
                <div className="fd-fchecks">
                  <label className="lsw-inline-check">
                    <input
                      type="checkbox"
                      checked={Boolean(draft.brokerageFree)}
                      onChange={(e) => setDraft((prev) => ({ ...prev, brokerageFree: e.target.checked }))}
                    />
                    <span>No brokerage</span>
                  </label>
                  <label className="lsw-inline-check">
                    <input
                      type="checkbox"
                      checked={Boolean(draft.negotiable)}
                      onChange={(e) => setDraft((prev) => ({ ...prev, negotiable: e.target.checked }))}
                    />
                    <span>Rent negotiable</span>
                  </label>
                </div>
              </section>

              {/* C. Flat Configuration */}
              <section className="fd-fsec">
                <h3 className="fd-fsec__title">Flat configuration</h3>
                <div className="fd-fchips">
                  {BHK_OPTIONS.map((opt) => (
                    <button
                      key={opt.value}
                      type="button"
                      aria-pressed={draft.configurations.includes(opt.value)}
                      className={`fd-fchip ${draft.configurations.includes(opt.value) ? 'is-selected' : ''}`}
                      onClick={() => toggleMulti('configurations', opt.value)}
                    >
                      {opt.label}
                    </button>
                  ))}
                </div>
              </section>

              {/* D. Furnishing */}
              <section className="fd-fsec">
                <h3 className="fd-fsec__title">Furnishing</h3>
                <div className="fd-fchips">
                  {LISTING_FURNISHING_OPTIONS.map((opt) => (
                    <button
                      key={opt.value}
                      type="button"
                      aria-pressed={draft.furnishingTypes.includes(opt.value)}
                      className={`fd-fchip ${draft.furnishingTypes.includes(opt.value) ? 'is-selected' : ''}`}
                      onClick={() => toggleMulti('furnishingTypes', opt.value)}
                    >
                      {opt.label}
                    </button>
                  ))}
                </div>
              </section>

              {/* E. Property Type */}
              <section className="fd-fsec">
                <h3 className="fd-fsec__title">Property type</h3>
                <div className="fd-fchips">
                  {PROPERTY_TYPE_OPTIONS.map((opt) => (
                    <button
                      key={opt.value}
                      type="button"
                      aria-pressed={draft.propertyTypes.includes(opt.value)}
                      className={`fd-fchip ${draft.propertyTypes.includes(opt.value) ? 'is-selected' : ''}`}
                      onClick={() => toggleMulti('propertyTypes', opt.value)}
                    >
                      {opt.label}
                    </button>
                  ))}
                </div>
              </section>

              {/* F. Availability */}
              <section className="fd-fsec">
                <h3 className="fd-fsec__title">Availability</h3>
                <div className="fd-fchips">
                  <button
                    type="button"
                    aria-pressed={draft.availableNow}
                    className={`fd-fchip ${draft.availableNow ? 'is-selected' : ''}`}
                    onClick={() => setDraft((prev) => ({ ...prev, availableNow: !prev.availableNow, availableBy: '' }))}
                  >
                    Available immediately
                  </button>
                  <button
                    type="button"
                    aria-pressed={!draft.availableNow && !draft.availableBy}
                    className={`fd-fchip ${!draft.availableNow && !draft.availableBy ? 'is-selected' : ''}`}
                    onClick={() => setDraft((prev) => ({ ...prev, availableNow: false, availableBy: '' }))}
                  >
                    Flexible move-in
                  </button>
                </div>
                {!draft.availableNow && (
                  <div className="pf-form-field" style={{ maxWidth: 220, marginTop: 10 }}>
                    <label htmlFor="fd-f-date" className="pf-label">Available by date</label>
                    <input
                      id="fd-f-date"
                      type="date"
                      className="pf-input"
                      value={draft.availableBy || ''}
                      onChange={(e) => setDraft((prev) => ({ ...prev, availableBy: e.target.value }))}
                    />
                  </div>
                )}
              </section>

              {/* G. Amenities */}
              {primaryAmenities.length > 0 && (
                <section className="fd-fsec">
                  <h3 className="fd-fsec__title">Amenities</h3>
                  <div className="fd-fchips">
                    {(showAllAmenities ? [...primaryAmenities, ...extraAmenities] : primaryAmenities).map((a) => (
                      <button
                        key={a.code}
                        type="button"
                        aria-pressed={draft.amenities.includes(a.code)}
                        className={`fd-fchip ${draft.amenities.includes(a.code) ? 'is-selected' : ''}`}
                        onClick={() => toggleMulti('amenities', a.code)}
                      >
                        {a.displayName}
                      </button>
                    ))}
                  </div>
                  {extraAmenities.length > 0 && (
                    <button
                      type="button"
                      className="lsw-link-btn"
                      style={{ alignSelf: 'flex-start', marginTop: 6 }}
                      onClick={() => setShowAllAmenities((v) => !v)}
                    >
                      {showAllAmenities ? 'Show fewer amenities' : `View ${extraAmenities.length} more amenities`}
                    </button>
                  )}
                </section>
              )}

              {/* H. Household & Lifestyle Policies */}
              <section className="fd-fsec">
                <h3 className="fd-fsec__title">Household preferences</h3>
                <div className="fd-fgrid-2">
                  {visiblePrefFields.map((field) => (
                    <div key={field.key} className="pf-form-field">
                      <label htmlFor={`fd-f-${field.key}`} className="pf-label">{field.label}</label>
                      <select
                        id={`fd-f-${field.key}`}
                        className="pf-select"
                        value={draft[field.key] || ''}
                        onChange={(e) => setDraft((prev) => ({ ...prev, [field.key]: e.target.value }))}
                      >
                        <option value="">Any</option>
                        {field.options
                          .filter((o) => o.value !== 'NO_PREFERENCE')
                          .map((opt) => (
                            <option key={opt.value} value={opt.value}>{opt.label}</option>
                          ))}
                      </select>
                    </div>
                  ))}
                </div>
              </section>
            </div>

            {/* Fixed Footer Actions */}
            <footer className="fd-modal-foot">
              <button type="button" className="lsw-link-btn" onClick={handleClearDraft}>
                Clear all
              </button>
              <button
                type="button"
                className="fd-btn-charcoal"
                onClick={() => {
                  onApply(draft);
                  onClose();
                }}
              >
                {countLabel}
              </button>
            </footer>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}
