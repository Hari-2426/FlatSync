import { useEffect, useRef } from 'react';

const exploreItems = [
  { id: 'flats', label: 'Find a Flat', desc: 'Browse sample homes in Hyderabad' },
  { id: 'flatmates', label: 'Find a Flatmate', desc: 'Compare routines & budgets' },
  { id: 'list-flat', label: 'List Your Flat', desc: 'Draft a listing for your spare room' },
];

export function ExploreDropdown({ isOpen, onClose, onSelect }) {
  const menuRef = useRef(null);

  useEffect(() => {
    if (!isOpen) return undefined;

    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };

    document.addEventListener('keydown', handleKeyDown);
    return () => document.removeEventListener('keydown', handleKeyDown);
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  return (
    <div
      ref={menuRef}
      className="explore-dropdown"
      role="menu"
      aria-label="Explore FlatSync"
    >
      {exploreItems.map((item) => (
        <button
          key={item.id}
          type="button"
          className="explore-dropdown__item"
          role="menuitem"
          onClick={() => {
            onClose();
            onSelect(item.id);
          }}
        >
          <span className="explore-dropdown__label">{item.label}</span>
          <span className="explore-dropdown__desc">{item.desc}</span>
        </button>
      ))}
    </div>
  );
}
