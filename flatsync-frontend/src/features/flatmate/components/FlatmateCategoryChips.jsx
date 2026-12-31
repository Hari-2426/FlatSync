import { DoorOpen, House, Search, Users } from 'lucide-react';

const CATEGORIES = [
  { id: '', label: 'Everyone', Icon: Users },
  { id: 'HAS_FLAT', label: 'Has a flat', Icon: House },
  { id: 'NEEDS_ROOM', label: 'Needs a room', Icon: DoorOpen },
  { id: 'SEARCH_TOGETHER', label: 'Searching together', Icon: Search },
];

export function FlatmateCategoryChips({ value = '', onChange }) {
  return (
    <div className="fm-cats" role="group" aria-label="Filter by flatmate intention">
      {CATEGORIES.map(({ id, label, Icon }) => {
        const active = value === id;
        return (
          <button
            key={id || 'all'}
            type="button"
            aria-pressed={active}
            className={`fm-cat-chip ${active ? 'is-selected' : ''}`}
            onClick={() => onChange?.(id)}
          >
            <Icon size={15} strokeWidth={1.9} aria-hidden="true" />
            <span>{label}</span>
          </button>
        );
      })}
    </div>
  );
}
