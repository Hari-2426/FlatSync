import { isSameCity } from '../utils/locationNormalizer';

export function PopularCities({ cities = [], selectedCity = '', locationMode = 'ALL_CITIES', onSelect }) {
  if (!cities || cities.length === 0) return null;

  return (
    <section className="loc-section" aria-label="Popular cities">
      <p className="loc-section-label">Popular cities</p>
      <div className="loc-popular-grid">
        {cities.map((c) => {
          const active = locationMode === 'CITY' && isSameCity(selectedCity, c.city);
          return (
            <button
              key={c.id || c.city}
              type="button"
              aria-pressed={active}
              className={`loc-popular-chip ${active ? 'is-selected' : ''}`}
              onClick={() => onSelect?.(c)}
            >
              {c.city}
            </button>
          );
        })}
      </div>
    </section>
  );
}
