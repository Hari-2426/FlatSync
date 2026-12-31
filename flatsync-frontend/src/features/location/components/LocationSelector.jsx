import { useRef } from 'react';
import { motion } from 'framer-motion';
import { ChevronDown, MapPin } from 'lucide-react';
import { MOTION_EASE } from '../../../animations/motionConfig';
import { useLocationSelection } from '../hooks/useLocationSelection';
import { LocationDropdown } from './LocationDropdown';
import '../styles/location.css';

export function LocationSelector({ onOpenChange }) {
  const {
    navbarLabel,
    isDropdownOpen,
    setIsDropdownOpen,
  } = useLocationSelection();

  const triggerRef = useRef(null);

  const toggle = () => {
    const next = !isDropdownOpen;
    setIsDropdownOpen(next);
    onOpenChange?.(next);
  };

  return (
    <div className="loc-selector-anchor">
      <button
        ref={triggerRef}
        type="button"
        className={`loc-selector-btn ${isDropdownOpen ? 'is-open' : ''}`}
        aria-haspopup="dialog"
        aria-expanded={isDropdownOpen}
        aria-label={`Search location: ${navbarLabel}. Click to change city.`}
        onClick={toggle}
      >
        <MapPin size={14} strokeWidth={1.9} className="loc-selector-pin" aria-hidden="true" />
        <span className="loc-selector-label">{navbarLabel}</span>
        <motion.span
          className="loc-selector-chevron"
          animate={{ rotate: isDropdownOpen ? 180 : 0 }}
          transition={{ duration: 0.2, ease: MOTION_EASE }}
        >
          <ChevronDown size={13} strokeWidth={2} />
        </motion.span>
      </button>

      <LocationDropdown
        isOpen={isDropdownOpen}
        onClose={() => setIsDropdownOpen(false)}
        triggerRef={triggerRef}
      />
    </div>
  );
}
