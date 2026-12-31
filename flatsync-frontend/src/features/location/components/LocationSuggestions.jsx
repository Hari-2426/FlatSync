import { Building2, MapPin, MapPinned } from 'lucide-react';

const GROUP_META = {
  CITY: { label: 'Cities', Icon: MapPin },
  LOCALITY: { label: 'Localities', Icon: MapPinned },
  PROPERTY: { label: 'Properties', Icon: Building2 },
};

export function LocationSuggestions({
  suggestions = [],
  highlightedIndex = -1,
  onSelect,
  isLoading = false,
  query = '',
}) {
  if (isLoading && suggestions.length === 0) {
    return (
      <div className="loc-suggestions-empty">Searching locations…</div>
    );
  }

  if (!isLoading && query.trim() && suggestions.length === 0) {
    return (
      <div className="loc-suggestions-empty">
        No matching cities or localities found for &ldquo;{query.trim()}&rdquo;
      </div>
    );
  }

  if (suggestions.length === 0) return null;

  // Group while preserving flat index for keyboard navigation
  const groups = [];
  const groupIndex = {};
  suggestions.forEach((item, flatIdx) => {
    const type = item.type === 'LISTING' ? 'PROPERTY' : item.type || 'CITY';
    if (groupIndex[type] === undefined) {
      groupIndex[type] = groups.length;
      groups.push({ type, items: [] });
    }
    groups[groupIndex[type]].items.push({ item, flatIdx });
  });

  return (
    <div className="loc-suggestions" role="listbox" aria-label="Location suggestions">
      {groups.map((group) => {
        const meta = GROUP_META[group.type] || GROUP_META.CITY;
        const GroupIcon = meta.Icon;
        return (
          <div key={group.type} className="loc-suggestions__group">
            <p className="loc-section-label">{meta.label}</p>
            {group.items.map(({ item, flatIdx }) => {
              const key = `${group.type}-${item.listingId || item.cityId || `${item.city}-${item.locality}-${item.label}`}`;
              return (
                <button
                  key={key}
                  type="button"
                  role="option"
                  aria-selected={flatIdx === highlightedIndex}
                  className={`loc-suggestion-item ${flatIdx === highlightedIndex ? 'is-highlighted' : ''}`}
                  onMouseDown={(e) => {
                    e.preventDefault();
                    onSelect?.(item);
                  }}
                >
                  <span className="loc-suggestion-item__icon" aria-hidden="true">
                    <GroupIcon size={15} strokeWidth={1.85} />
                  </span>
                  <span className="loc-suggestion-item__text">
                    <strong>{item.label}</strong>
                    {item.subtitle && <small>{item.subtitle}</small>}
                  </span>
                </button>
              );
            })}
          </div>
        );
      })}
    </div>
  );
}
