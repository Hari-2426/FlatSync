import { motion } from 'framer-motion';

export function SelectionChip({ label, selected, onClick, className = '', type = 'button' }) {
  return (
    <motion.button
      type={type}
      aria-pressed={selected}
      whileTap={{ scale: 0.97 }}
      className={`lsw-chip ${selected ? 'is-selected' : ''} ${className}`.trim()}
      onClick={onClick}
    >
      {label}
    </motion.button>
  );
}
