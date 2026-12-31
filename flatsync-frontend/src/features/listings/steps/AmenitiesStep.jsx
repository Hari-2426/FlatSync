import { Check } from 'lucide-react';
import { motion } from 'framer-motion';
import { Button } from '../../../components/ui/Button';
import { AMENITY_CATEGORY_LABELS } from '../constants/listingOptions';

export function AmenitiesStep({ catalog = [], selectedCodes = [], onChange }) {
  const grouped = catalog.reduce((acc, item) => {
    const key = item.category || 'ESSENTIALS';
    if (!acc[key]) acc[key] = [];
    acc[key].push(item);
    return acc;
  }, {});

  const toggle = (code) => {
    const exists = selectedCodes.includes(code);
    onChange(exists ? selectedCodes.filter((c) => c !== code) : [...selectedCodes, code]);
  };

  return (
    <div>
      <header className="ls-step-intro" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <p className="ls-step-eyebrow">Step 4 of 7 · Optional</p>
          <h2 className="ls-step-heading">What does your flat offer?</h2>
          <p className="ls-step-desc">Select all amenities available at your property.</p>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <span className="pf-chip pf-chip--accent">{selectedCodes.length} selected</span>
          {selectedCodes.length > 0 && (
            <Button variant="ghost" size="sm" onClick={() => onChange([])}>
              Clear all
            </Button>
          )}
        </div>
      </header>

      {Object.entries(AMENITY_CATEGORY_LABELS).map(([catKey, catLabel]) => {
        const items = grouped[catKey] || [];
        if (items.length === 0) return null;
        return (
          <div key={catKey} className="ls-section">
            <h3 className="ls-section__title">{catLabel}</h3>
            <div className="ls-amenity-grid">
              {items.map((item) => {
                const selected = selectedCodes.includes(item.code);
                return (
                  <motion.button
                    key={item.code}
                    type="button"
                    aria-pressed={selected}
                    className={`ls-amenity-tile ${selected ? 'is-selected' : ''}`}
                    whileTap={{ scale: 0.97 }}
                    onClick={() => toggle(item.code)}
                  >
                    <span className="ls-amenity-tile__left">{item.displayName}</span>
                    {selected && (
                      <motion.span
                        className="ls-amenity-tile__check"
                        initial={{ scale: 0 }}
                        animate={{ scale: 1 }}
                        aria-hidden="true"
                      >
                        <Check size={15} strokeWidth={2.5} />
                      </motion.span>
                    )}
                  </motion.button>
                );
              })}
            </div>
          </div>
        );
      })}
    </div>
  );
}
