import { useEffect, useRef, useState } from 'react';
import { Calendar, ChevronDown, SlidersHorizontal } from 'lucide-react';
import { BUDGET_PRESETS } from '../utils/propertyFilterUtils';

export function QuickFilters({
  minimumRent,
  maximumRent,
  availableNow,
  advancedCount,
  onBudgetChange,
  onToggleAvailableNow,
  onOpenFilters,
}) {
  const [budgetOpen, setBudgetOpen] = useState(false);
  const [customOpen, setCustomOpen] = useState(false);
  const [draftMin, setDraftMin] = useState(minimumRent || '');
  const [draftMax, setDraftMax] = useState(maximumRent || '');
  const budgetRef = useRef(null);

  useEffect(() => {
    setDraftMin(minimumRent || '');
    setDraftMax(maximumRent || '');
  }, [minimumRent, maximumRent]);

  useEffect(() => {
    const close = (e) => {
      if (budgetRef.current && !budgetRef.current.contains(e.target)) {
        setBudgetOpen(false);
        setCustomOpen(false);
      }
    };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const budgetLabel =
    minimumRent && maximumRent
      ? `₹${Number(minimumRent).toLocaleString('en-IN')} – ₹${Number(maximumRent).toLocaleString('en-IN')}`
      : maximumRent
      ? `Up to ₹${Number(maximumRent).toLocaleString('en-IN')}`
      : minimumRent
      ? `Min ₹${Number(minimumRent).toLocaleString('en-IN')}`
      : 'Monthly budget';

  return (
    <div className="fd-quick-filters">
      {/* Budget dropdown */}
      <div className="fd-budget-wrap" ref={budgetRef}>
        <button
          type="button"
          className={`fd-control-btn ${minimumRent || maximumRent ? 'is-active' : ''}`}
          aria-haspopup="menu"
          aria-expanded={budgetOpen}
          onClick={() => setBudgetOpen((v) => !v)}
        >
          <span>{budgetLabel}</span>
          <ChevronDown size={15} strokeWidth={2} />
        </button>

        {budgetOpen && (
          <div className="fd-budget-panel" role="menu">
            {!customOpen ? (
              <>
                {BUDGET_PRESETS.map((preset) => {
                  const selected =
                    String(minimumRent || '') === preset.min &&
                    String(maximumRent || '') === preset.max;
                  return (
                    <button
                      key={preset.label}
                      type="button"
                      role="menuitem"
                      className={`fd-budget-option ${selected ? 'is-selected' : ''}`}
                      onClick={() => {
                        onBudgetChange(preset.min, preset.max);
                        setBudgetOpen(false);
                      }}
                    >
                      {preset.label}
                    </button>
                  );
                })}
                <button
                  type="button"
                  role="menuitem"
                  className="fd-budget-option fd-budget-option--custom"
                  onClick={() => setCustomOpen(true)}
                >
                  Custom budget…
                </button>
              </>
            ) : (
              <div className="fd-budget-custom">
                <p className="fd-budget-custom__title">Custom monthly rent (₹)</p>
                <div className="fd-budget-custom__row">
                  <input
                    type="number"
                    min={0}
                    inputMode="numeric"
                    placeholder="Min"
                    className="pf-input"
                    value={draftMin}
                    onChange={(e) => setDraftMin(e.target.value)}
                  />
                  <span>–</span>
                  <input
                    type="number"
                    min={0}
                    inputMode="numeric"
                    placeholder="Max"
                    className="pf-input"
                    value={draftMax}
                    onChange={(e) => setDraftMax(e.target.value)}
                  />
                </div>
                <div className="fd-budget-custom__actions">
                  <button
                    type="button"
                    className="lsw-link-btn"
                    onClick={() => setCustomOpen(false)}
                  >
                    Back
                  </button>
                  <button
                    type="button"
                    className="fd-btn-charcoal-sm"
                    onClick={() => {
                      onBudgetChange(draftMin, draftMax);
                      setBudgetOpen(false);
                      setCustomOpen(false);
                    }}
                  >
                    Apply
                  </button>
                </div>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Available now toggle */}
      <button
        type="button"
        aria-pressed={availableNow}
        className={`fd-control-btn fd-avail-btn ${availableNow ? 'is-selected' : ''}`}
        onClick={onToggleAvailableNow}
      >
        <Calendar size={15} strokeWidth={1.9} aria-hidden="true" />
        <span>Available now</span>
      </button>

      {/* Charcoal Filters button */}
      <button
        type="button"
        className="fd-filters-btn"
        onClick={onOpenFilters}
      >
        <SlidersHorizontal size={15} strokeWidth={2} aria-hidden="true" />
        <span>Filters</span>
        {advancedCount > 0 && (
          <span className="fd-filters-count">{advancedCount}</span>
        )}
      </button>
    </div>
  );
}
