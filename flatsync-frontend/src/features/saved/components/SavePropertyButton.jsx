import { Heart } from 'lucide-react';
import { motion } from 'framer-motion';
import { useSavedProperties } from '../hooks/useSavedProperties';

export function SavePropertyButton({
  listingId,
  className = '',
  size = 17,
  labelMode = false,
  ariaLabel,
}) {
  const { isSaved, toggleSave } = useSavedProperties();
  const saved = isSaved(listingId);

  const handleClick = (e) => {
    e.preventDefault();
    e.stopPropagation();
    toggleSave(listingId);
  };

  if (labelMode) {
    return (
      <motion.button
        type="button"
        whileTap={{ scale: 0.96 }}
        className={`fd-save-btn-labeled ${saved ? 'is-saved' : ''} ${className}`.trim()}
        aria-pressed={saved}
        onClick={handleClick}
      >
        <Heart
          size={16}
          strokeWidth={2}
          fill={saved ? '#FF6855' : 'none'}
          color={saved ? '#FF6855' : '#262B31'}
        />
        <span>{saved ? 'Saved' : 'Save property'}</span>
      </motion.button>
    );
  }

  return (
    <motion.button
      type="button"
      whileTap={{ scale: 0.88 }}
      animate={{ scale: saved ? [1, 1.12, 1] : 1 }}
      transition={{ duration: 0.24 }}
      className={`fd-heart-btn ${saved ? 'is-saved' : ''} ${className}`.trim()}
      aria-label={ariaLabel || (saved ? 'Remove from saved flats' : 'Save flat')}
      aria-pressed={saved}
      onClick={handleClick}
    >
      <Heart
        size={size}
        strokeWidth={2}
        fill={saved ? '#FF6855' : 'none'}
        color={saved ? '#FF6855' : '#262B31'}
      />
    </motion.button>
  );
}
