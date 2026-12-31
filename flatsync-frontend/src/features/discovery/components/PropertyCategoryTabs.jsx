import { ArrowUpDown, DoorOpen, House, LayoutGrid, Users } from 'lucide-react';
import { motion } from 'framer-motion';
import { MOTION_SPRING } from '../../../animations/motionConfig';

const CATEGORIES = [
  { id: '', label: 'All spaces', icon: LayoutGrid },
  { id: 'ENTIRE_FLAT', label: 'Entire flat', icon: House },
  { id: 'PRIVATE_ROOM', label: 'Private room', icon: DoorOpen },
  { id: 'SHARED_ROOM', label: 'Shared room', icon: Users },
];

const SORT_OPTIONS = [
  { value: 'RECOMMENDED', label: 'Recommended' },
  { value: 'NEWEST', label: 'Newest first' },
  { value: 'RENT_ASC', label: 'Lowest rent' },
  { value: 'RENT_DESC', label: 'Highest rent' },
  { value: 'AVAILABLE_SOONEST', label: 'Available soonest' },
];

export function PropertyCategoryTabs({
  activeType = '',
  sort = 'RECOMMENDED',
  onSelectType,
  onSortChange,
}) {
  return (
    <div className="fd-cat-row">
      <div className="fd-cat-tabs" role="tablist" aria-label="Property categories">
        {CATEGORIES.map(({ id, label, icon: Icon }) => {
          const active = activeType === id;
          return (
            <button
              key={id || 'all'}
              type="button"
              role="tab"
              aria-selected={active}
              className={`fd-cat-tab ${active ? 'is-active' : ''}`}
              onClick={() => onSelectType(id)}
            >
              <Icon size={16} strokeWidth={1.85} aria-hidden="true" />
              <span>{label}</span>
              {active && (
                <motion.span
                  layoutId="fd-cat-underline"
                  className="fd-cat-tab__indicator"
                  transition={MOTION_SPRING}
                />
              )}
            </button>
          );
        })}
      </div>

      <div className="fd-sort-wrap">
        <ArrowUpDown size={15} strokeWidth={1.9} aria-hidden="true" />
        <select
          className="fd-sort-select"
          value={sort}
          aria-label="Sort flats"
          onChange={(e) => onSortChange(e.target.value)}
        >
          {SORT_OPTIONS.map((opt) => (
            <option key={opt.value} value={opt.value}>
              {opt.label}
            </option>
          ))}
        </select>
      </div>
    </div>
  );
}
