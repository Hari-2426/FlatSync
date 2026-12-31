import { useMemo, useState } from 'react';
import {
  AirVent,
  Car,
  Check,
  Refrigerator,
  ShieldCheck,
  WashingMachine,
  Wifi,
} from 'lucide-react';
import { motion } from 'framer-motion';
import { AMENITY_CATEGORY_LABELS } from '../constants/listingOptions';
import { ExpandableSection } from './ExpandableSection';

// Top 6 everyday amenities shown immediately in a compact 3-col grid
const FEATURED_CODES = [
  { code: 'WIFI', label: 'Wi-Fi', icon: Wifi },
  { code: 'CAR_PARKING', label: 'Parking', icon: Car },
  { code: 'AIR_CONDITIONER', label: 'AC', icon: AirVent },
  { code: 'WASHING_MACHINE', label: 'Washing Machine', icon: WashingMachine },
  { code: 'REFRIGERATOR', label: 'Refrigerator', icon: Refrigerator },
  { code: 'SECURITY', label: 'Security', icon: ShieldCheck },
];

const FEATURED_CODE_SET = new Set(FEATURED_CODES.map((f) => f.code));

export function AmenitySelector({ catalog = [], selectedCodes = [], onChange }) {
  const [moreOpen, setMoreOpen] = useState(false);

  const groupedMore = useMemo(() => {
    const groups = {};
    for (const item of catalog) {
      if (FEATURED_CODE_SET.has(item.code)) continue;
      const cat = item.category || 'ESSENTIALS';
      if (!groups[cat]) groups[cat] = [];
      groups[cat].push(item);
    }
    return groups;
  }, [catalog]);

  const toggle = (code) => {
    const exists = selectedCodes.includes(code);
    onChange(exists ? selectedCodes.filter((c) => c !== code) : [...selectedCodes, code]);
  };

  const extraSelectedCount = selectedCodes.filter((c) => !FEATURED_CODE_SET.has(c)).length;

  return (
    <div className="lsw-amenity-wrap">
      <div className="lsw-amenity-head">
        <span className="lsw-label">Amenities</span>
        {selectedCodes.length > 0 && (
          <div className="lsw-amenity-meta">
            <span>{selectedCodes.length} selected</span>
            <button type="button" className="lsw-link-btn" onClick={() => onChange([])}>
              Clear all
            </button>
          </div>
        )}
      </div>

      <div className="lsw-amenity-grid">
        {FEATURED_CODES.map(({ code, label, icon: Icon }) => {
          const selected = selectedCodes.includes(code);
          return (
            <motion.button
              key={code}
              type="button"
              aria-pressed={selected}
              whileTap={{ scale: 0.975 }}
              className={`lsw-amenity-tile ${selected ? 'is-selected' : ''}`}
              onClick={() => toggle(code)}
            >
              <span className="lsw-amenity-tile__left">
                <Icon size={16} strokeWidth={1.9} className="lsw-amenity-tile__icon" aria-hidden="true" />
                <span>{label}</span>
              </span>
              {selected && (
                <motion.span
                  initial={{ scale: 0.4, opacity: 0 }}
                  animate={{ scale: 1, opacity: 1 }}
                  className="lsw-amenity-tile__check"
                  aria-hidden="true"
                >
                  <Check size={14} strokeWidth={2.6} />
                </motion.span>
              )}
            </motion.button>
          );
        })}
      </div>

      {catalog.length > FEATURED_CODES.length && (
        <ExpandableSection
          title="View more amenities"
          subtitle={extraSelectedCount > 0 ? `${extraSelectedCount} more selected` : 'Essentials, appliances, furniture & building'}
          isOpen={moreOpen}
          onToggle={setMoreOpen}
        >
          <div className="lsw-amenity-groups">
            {Object.entries(AMENITY_CATEGORY_LABELS).map(([catKey, catLabel]) => {
              const items = groupedMore[catKey] || [];
              if (items.length === 0) return null;
              return (
                <div key={catKey} className="lsw-amenity-group">
                  <h4 className="lsw-amenity-group__title">{catLabel}</h4>
                  <div className="lsw-amenity-chips">
                    {items.map((item) => {
                      const selected = selectedCodes.includes(item.code);
                      return (
                        <button
                          key={item.code}
                          type="button"
                          aria-pressed={selected}
                          className={`lsw-chip lsw-chip--sm ${selected ? 'is-selected' : ''}`}
                          onClick={() => toggle(item.code)}
                        >
                          {selected && <Check size={12} strokeWidth={2.6} aria-hidden="true" />}
                          <span>{item.displayName}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>
              );
            })}
          </div>
        </ExpandableSection>
      )}
    </div>
  );
}
