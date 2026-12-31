import { motion } from 'framer-motion';

export function TaskCheckbox({ checked, disabled, onToggle, label = 'Mark task as completed' }) {
  return (
    <button
      type="button"
      role="checkbox"
      aria-checked={checked}
      aria-label={label}
      disabled={disabled}
      className={`tk-check ${checked ? 'is-checked' : ''}`}
      onClick={(e) => {
        e.stopPropagation();
        if (!disabled) onToggle?.();
      }}
    >
      <svg viewBox="0 0 18 18" className="tk-check__svg" aria-hidden="true">
        <motion.path
          d="M4.2 9.4L7.4 12.6L13.8 5.6"
          fill="none"
          stroke="currentColor"
          strokeWidth="2.2"
          strokeLinecap="round"
          strokeLinejoin="round"
          initial={false}
          animate={{ pathLength: checked ? 1 : 0, opacity: checked ? 1 : 0 }}
          transition={{ duration: 0.22, ease: [0.22, 1, 0.36, 1] }}
        />
      </svg>
    </button>
  );
}
