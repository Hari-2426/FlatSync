import { useState } from 'react';
import {
  AirVent,
  Car,
  Check,
  Refrigerator,
  Shield,
  WashingMachine,
  Wifi,
} from 'lucide-react';
import { AMENITY_CATEGORY_LABELS } from '../../listings/constants/listingOptions';

const ICON_BY_CODE = {
  WIFI: Wifi,
  AIR_CONDITIONER: AirVent,
  WASHING_MACHINE: WashingMachine,
  REFRIGERATOR: Refrigerator,
  CAR_PARKING: Car,
  SECURITY: Shield,
};

export function PropertyAmenities({ amenities = [] }) {
  const [expanded, setExpanded] = useState(false);
  if (!amenities || amenities.length === 0) return null;

  const grouped = amenities.reduce((acc, a) => {
    const key = a.category || 'ESSENTIALS';
    if (!acc[key]) acc[key] = [];
    acc[key].push(a);
    return acc;
  }, {});

  const isLong = amenities.length > 10;
  const visible = isLong && !expanded ? amenities.slice(0, 10) : amenities;

  return (
    <section className="pd-section">
      <h2 className="pd-section__title">Amenities</h2>

      {isLong && !expanded ? (
        <div className="pd-amenities-grid">
          {visible.map((a) => {
            const Icon = ICON_BY_CODE[a.code] || Check;
            return (
              <div key={a.code} className="pd-amenity-item">
                <Icon size={16} strokeWidth={1.85} aria-hidden="true" />
                <span>{a.displayName}</span>
              </div>
            );
          })}
        </div>
      ) : (
        <div className="pd-amenity-groups">
          {Object.entries(AMENITY_CATEGORY_LABELS).map(([catKey, catLabel]) => {
            const items = grouped[catKey] || [];
            if (items.length === 0) return null;
            return (
              <div key={catKey}>
                <h3 className="pd-amenity-group-title">{catLabel}</h3>
                <div className="pd-amenities-grid">
                  {items.map((a) => {
                    const Icon = ICON_BY_CODE[a.code] || Check;
                    return (
                      <div key={a.code} className="pd-amenity-item">
                        <Icon size={16} strokeWidth={1.85} aria-hidden="true" />
                        <span>{a.displayName}</span>
                      </div>
                    );
                  })}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {isLong && (
        <button
          type="button"
          className="lsw-link-btn"
          style={{ marginTop: 12 }}
          onClick={() => setExpanded((v) => !v)}
        >
          {expanded ? 'Show fewer amenities' : `Show all ${amenities.length} amenities`}
        </button>
      )}
    </section>
  );
}
