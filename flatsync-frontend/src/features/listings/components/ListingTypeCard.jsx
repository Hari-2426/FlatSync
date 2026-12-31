import { Check } from 'lucide-react';
import { motion } from 'framer-motion';
import {
  EntireFlatIllustration,
  PrivateRoomIllustration,
  SharedRoomIllustration,
} from './PropertyIllustrations';

const ILLUSTRATION_BY_TYPE = {
  ENTIRE_FLAT: EntireFlatIllustration,
  PRIVATE_ROOM: PrivateRoomIllustration,
  SHARED_ROOM: SharedRoomIllustration,
};

export function ListingTypeCard({ value, label, description, selected, onSelect }) {
  const Illustration = ILLUSTRATION_BY_TYPE[value] || EntireFlatIllustration;

  return (
    <motion.button
      type="button"
      aria-pressed={selected}
      className={`lsw-type-card ${selected ? 'is-selected' : ''}`}
      whileTap={{ scale: 0.985 }}
      onClick={() => onSelect(value)}
    >
      <span className={`lsw-type-card__check ${selected ? 'is-selected' : ''}`} aria-hidden="true">
        {selected && (
          <motion.span
            initial={{ scale: 0.4, opacity: 0 }}
            animate={{ scale: 1, opacity: 1 }}
            transition={{ duration: 0.16 }}
            style={{ display: 'inline-flex' }}
          >
            <Check size={12} strokeWidth={3} />
          </motion.span>
        )}
      </span>

      <motion.span
        className="lsw-type-card__art"
        animate={{ y: selected ? -2 : 0 }}
        transition={{ duration: 0.2 }}
      >
        <Illustration />
      </motion.span>

      <span className="lsw-type-card__label">{label}</span>
      {description && <span className="lsw-type-card__desc">{description}</span>}
    </motion.button>
  );
}
