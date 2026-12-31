import { X } from 'lucide-react';

export function ActiveFilterChips({ chips = [], onRemove, onClearAll }) {
  if (chips.length === 0) return null;

  return (
    <div className="fd-active-chips" aria-label="Applied filters">
      {chips.map((chip) => (
        <button
          key={`${chip.key}-${chip.value ?? chip.label}`}
          type="button"
          className="fd-filter-chip"
          onClick={() => onRemove(chip)}
        >
          <span>{chip.label}</span>
          <X size={13} strokeWidth={2.2} aria-hidden="true" />
        </button>
      ))}
      <button type="button" className="fd-clear-link" onClick={onClearAll}>
        Clear all
      </button>
    </div>
  );
}
