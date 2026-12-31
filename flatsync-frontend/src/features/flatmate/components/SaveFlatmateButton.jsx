import { Heart } from 'lucide-react';
import { motion } from 'framer-motion';
import { useFlatmateContext } from '../context/FlatmateContext';

export function SaveFlatmateButton({ profileId, size = 16, className = '' }) {
  const { isSaved, toggleSave } = useFlatmateContext();
  const saved = isSaved(profileId);

  const handleClick = (e) => {
    e.preventDefault();
    e.stopPropagation();
    toggleSave(profileId);
  };

  return (
    <motion.button
      type="button"
      whileTap={{ scale: 0.86 }}
      animate={{ scale: saved ? [1, 1.14, 1] : 1 }}
      transition={{ duration: 0.22 }}
      className={`fm-heart-btn ${saved ? 'is-saved' : ''} ${className}`.trim()}
      aria-label={saved ? 'Remove from saved people' : 'Save profile'}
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
