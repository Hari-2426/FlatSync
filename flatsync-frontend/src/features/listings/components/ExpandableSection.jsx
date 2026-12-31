import { useState } from 'react';
import { ChevronDown } from 'lucide-react';
import { AnimatePresence, motion } from 'framer-motion';
import { MOTION_EASE } from '../../../animations/motionConfig';

export function ExpandableSection({
  title,
  subtitle = '',
  defaultOpen = false,
  isOpen: controlledOpen,
  onToggle,
  children,
}) {
  const [internalOpen, setInternalOpen] = useState(defaultOpen);
  const open = controlledOpen !== undefined ? controlledOpen : internalOpen;

  const handleToggle = () => {
    if (onToggle) onToggle(!open);
    else setInternalOpen((v) => !v);
  };

  return (
    <div className={`lsw-expand ${open ? 'is-open' : ''}`}>
      <button
        type="button"
        className="lsw-expand__trigger"
        aria-expanded={open}
        onClick={handleToggle}
      >
        <span className="lsw-expand__meta">
          <span className="lsw-expand__title">{title}</span>
          {subtitle && <span className="lsw-expand__sub">{subtitle}</span>}
        </span>
        <motion.span
          className="lsw-expand__chevron"
          animate={{ rotate: open ? 180 : 0 }}
          transition={{ duration: 0.22, ease: MOTION_EASE }}
          aria-hidden="true"
        >
          <ChevronDown size={17} strokeWidth={2} />
        </motion.span>
      </button>

      <AnimatePresence initial={false}>
        {open && (
          <motion.div
            key="content"
            initial={{ height: 0, opacity: 0 }}
            animate={{ height: 'auto', opacity: 1 }}
            exit={{ height: 0, opacity: 0 }}
            transition={{ duration: 0.24, ease: MOTION_EASE }}
            style={{ overflow: 'hidden' }}
          >
            <div className="lsw-expand__body">{children}</div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
