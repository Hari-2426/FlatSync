import { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { EMPTY_FLATMATE_FILTERS } from '../utils/flatmateFilterUtils';

export function FlatmateFiltersModal({ isOpen, initialFilters, onClose, onApply }) {
  const [draft, setDraft] = useState(initialFilters || EMPTY_FLATMATE_FILTERS);
  const [locInput, setLocInput] = useState('');

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return;
    setDraft({ ...EMPTY_FLATMATE_FILTERS, ...initialFilters });
    setLocInput('');
  }, [isOpen, initialFilters]);

  useEffect(() => {
    if (!isOpen) return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, onClose]);

  const addLocality = () => {
    const clean = locInput.trim();
    if (!clean) return;
    setDraft((prev) => ({
      ...prev,
      localities: prev.localities.includes(clean) ? prev.localities : [...prev.localities, clean],
    }));
    setLocInput('');
  };

  const reset = () => {
    setDraft({
      ...EMPTY_FLATMATE_FILTERS,
      city: draft.city,
      locationMode: draft.locationMode,
      intent: draft.intent,
      sort: draft.sort,
    });
  };

  return (
    <AnimatePresence>
      {isOpen && (
        <div className="fm-modal-root" role="dialog" aria-modal="true" aria-labelledby="fm-filters-title">
          <motion.div
            className="fm-modal-backdrop"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={onClose}
          />
          <motion.div
            className="fm-modal-card fm-modal-card--md fm-modal-card--sheet-mobile"
            initial={{ opacity: 0, y: 16, scale: 0.985 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 12, scale: 0.985 }}
            transition={{ duration: 0.22, ease: [0.22, 1, 0.36, 1] }}
          >
            <header className="fm-modal-head">
              <h2 id="fm-filters-title" className="fm-modal-title">Filters</h2>
              <button type="button" className="fs-icon-btn" aria-label="Close filters" onClick={onClose}>
                <X size={19} />
              </button>
            </header>

            <div className="fm-modal-body">
              {/* Accommodation */}
              <section className="fm-sec">
                <h3 className="fm-sec__label">Accommodation preferences</h3>
                <div className="fm-form-grid-2">
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-min" className="pf-label">Min budget (₹)</label>
                    <input
                      id="fm-f-min"
                      type="number"
                      min={0}
                      className="pf-input"
                      placeholder="0"
                      value={draft.minimumBudget}
                      onChange={(e) => setDraft((p) => ({ ...p, minimumBudget: e.target.value }))}
                    />
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-max" className="pf-label">Max budget (₹)</label>
                    <input
                      id="fm-f-max"
                      type="number"
                      min={0}
                      className="pf-input"
                      placeholder="Any"
                      value={draft.maximumBudget}
                      onChange={(e) => setDraft((p) => ({ ...p, maximumBudget: e.target.value }))}
                    />
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-room" className="pf-label">Room preference</label>
                    <select
                      id="fm-f-room"
                      className="pf-select"
                      value={draft.roomPreference}
                      onChange={(e) => setDraft((p) => ({ ...p, roomPreference: e.target.value }))}
                    >
                      <option value="">Any</option>
                      <option value="PRIVATE_ROOM">Private room</option>
                      <option value="DOUBLE_SHARING">Shared room (Double)</option>
                      <option value="TRIPLE_SHARING">Shared room (Triple)</option>
                      <option value="FLEXIBLE">Flexible</option>
                    </select>
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-move" className="pf-label">Move-in timeline</label>
                    <select
                      id="fm-f-move"
                      className="pf-select"
                      value={draft.availableNow ? 'NOW' : draft.moveInWithinDays || ''}
                      onChange={(e) => {
                        const val = e.target.value;
                        if (val === 'NOW') {
                          setDraft((p) => ({ ...p, availableNow: true, moveInWithinDays: '', moveInBy: '' }));
                        } else {
                          setDraft((p) => ({ ...p, availableNow: false, moveInWithinDays: val, moveInBy: '' }));
                        }
                      }}
                    >
                      <option value="">Any time</option>
                      <option value="NOW">Available immediately</option>
                      <option value="7">Within 7 days</option>
                      <option value="15">Within 15 days</option>
                      <option value="30">Within 30 days</option>
                    </select>
                  </div>
                </div>

                <div className="pf-form-field">
                  <label htmlFor="fm-f-loc" className="pf-label">Preferred localities</label>
                  <div className="fm-inline-add">
                    <input
                      id="fm-f-loc"
                      type="text"
                      className="pf-input"
                      placeholder="Add locality and press Enter"
                      value={locInput}
                      onChange={(e) => setLocInput(e.target.value)}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter') {
                          e.preventDefault();
                          addLocality();
                        }
                      }}
                    />
                    <button type="button" className="fm-btn-outline-sm" onClick={addLocality}>Add</button>
                  </div>
                  {draft.localities.length > 0 && (
                    <div className="fm-chip-row">
                      {draft.localities.map((loc) => (
                        <button
                          key={loc}
                          type="button"
                          className="fm-removable-chip"
                          onClick={() => setDraft((p) => ({ ...p, localities: p.localities.filter((x) => x !== loc) }))}
                        >
                          {loc} ×
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              </section>

              {/* Lifestyle & Occupation */}
              <section className="fm-sec">
                <h3 className="fm-sec__label">Lifestyle &amp; profile</h3>
                <div className="fm-form-grid-2">
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-occ" className="pf-label">Occupation</label>
                    <select id="fm-f-occ" className="pf-select" value={draft.occupation} onChange={(e) => setDraft((p) => ({ ...p, occupation: e.target.value }))}>
                      <option value="">Any</option>
                      <option value="STUDENT">Student</option>
                      <option value="WORKING_PROFESSIONAL">Working professional</option>
                      <option value="FREELANCER">Freelancer</option>
                      <option value="BUSINESS_OWNER">Business owner</option>
                      <option value="OTHER">Other</option>
                    </select>
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-food" className="pf-label">Food preference</label>
                    <select id="fm-f-food" className="pf-select" value={draft.foodPreference} onChange={(e) => setDraft((p) => ({ ...p, foodPreference: e.target.value }))}>
                      <option value="">Any</option>
                      <option value="VEGETARIAN">Vegetarian</option>
                      <option value="NON_VEGETARIAN">Non-vegetarian</option>
                      <option value="VEGAN">Vegan</option>
                      <option value="EGGETARIAN">Eggetarian</option>
                    </select>
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-smoke" className="pf-label">Smoking</label>
                    <select id="fm-f-smoke" className="pf-select" value={draft.smoking} onChange={(e) => setDraft((p) => ({ ...p, smoking: e.target.value }))}>
                      <option value="">Any</option>
                      <option value="NO">No</option>
                      <option value="OCCASIONALLY">Occasionally</option>
                      <option value="YES">Yes</option>
                    </select>
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-drink" className="pf-label">Drinking</label>
                    <select id="fm-f-drink" className="pf-select" value={draft.drinking} onChange={(e) => setDraft((p) => ({ ...p, drinking: e.target.value }))}>
                      <option value="">Any</option>
                      <option value="NO">No</option>
                      <option value="OCCASIONALLY">Occasionally</option>
                      <option value="YES">Yes</option>
                    </select>
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-clean" className="pf-label">Cleanliness</label>
                    <select id="fm-f-clean" className="pf-select" value={draft.cleanliness} onChange={(e) => setDraft((p) => ({ ...p, cleanliness: e.target.value }))}>
                      <option value="">Any</option>
                      <option value="RELAXED">Relaxed</option>
                      <option value="MODERATE">Moderate</option>
                      <option value="VERY_CLEAN">Very clean</option>
                    </select>
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-sleep" className="pf-label">Sleep schedule</label>
                    <select id="fm-f-sleep" className="pf-select" value={draft.sleepSchedule} onChange={(e) => setDraft((p) => ({ ...p, sleepSchedule: e.target.value }))}>
                      <option value="">Any</option>
                      <option value="EARLY_BIRD">Early bird</option>
                      <option value="NIGHT_OWL">Night owl</option>
                      <option value="FLEXIBLE">Flexible</option>
                    </select>
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-pets" className="pf-label">Pets</label>
                    <select id="fm-f-pets" className="pf-select" value={draft.petPreference} onChange={(e) => setDraft((p) => ({ ...p, petPreference: e.target.value }))}>
                      <option value="">Any</option>
                      <option value="PET_FRIENDLY">Pet friendly</option>
                      <option value="NOT_COMFORTABLE">Not comfortable</option>
                      <option value="FLEXIBLE">Flexible</option>
                    </select>
                  </div>
                  <div className="pf-form-field">
                    <label htmlFor="fm-f-work" className="pf-label">Work mode</label>
                    <select id="fm-f-work" className="pf-select" value={draft.workingMode} onChange={(e) => setDraft((p) => ({ ...p, workingMode: e.target.value }))}>
                      <option value="">Any</option>
                      <option value="OFFICE">Office</option>
                      <option value="REMOTE">Remote</option>
                      <option value="HYBRID">Hybrid</option>
                    </select>
                  </div>
                </div>
              </section>
            </div>

            <footer className="fm-modal-foot fm-modal-foot--between">
              <button type="button" className="fm-link-btn" onClick={reset}>
                Reset filters
              </button>
              <button
                type="button"
                className="fm-connect-btn"
                onClick={() => {
                  onApply(draft);
                  onClose();
                }}
              >
                Apply filters
              </button>
            </footer>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}
