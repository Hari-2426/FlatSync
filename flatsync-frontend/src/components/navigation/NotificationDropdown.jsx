import { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { BellOff } from 'lucide-react';
import { dropdownVariants } from '../../animations/navigationVariants';

/**
 * Notification dropdown anchored beneath the navbar bell icon.
 * Shows an honest empty state because real-time notifications are not yet
 * backed by a server endpoint (no fabricated notifications).
 */
export function NotificationDropdown({ isOpen, onClose, triggerRef }) {
  const navigate = useNavigate();
  const panelRef = useRef(null);

  useEffect(() => {
    if (!isOpen) return undefined;

    const handleKey = (e) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        onClose();
        triggerRef?.current?.focus();
      }
    };

    const handleClickOutside = (e) => {
      if (
        panelRef.current &&
        !panelRef.current.contains(e.target) &&
        (!triggerRef?.current || !triggerRef.current.contains(e.target))
      ) {
        onClose();
      }
    };

    document.addEventListener('keydown', handleKey);
    document.addEventListener('mousedown', handleClickOutside);
    return () => {
      document.removeEventListener('keydown', handleKey);
      document.removeEventListener('mousedown', handleClickOutside);
    };
  }, [isOpen, onClose, triggerRef]);

  return (
    <AnimatePresence>
      {isOpen && (
        <motion.div
          ref={panelRef}
          className="fs-dropdown fs-dropdown--notifications"
          role="dialog"
          aria-label="Notifications"
          variants={dropdownVariants}
          initial="hidden"
          animate="visible"
          exit="exit"
          style={{ transformOrigin: 'top right' }}
        >
          <div className="fs-dropdown__head">
            <h3 className="fs-dropdown__title">Notifications</h3>
            <span className="fs-dropdown__badge">All caught up</span>
          </div>

          <div className="fs-notif-empty">
            <span className="fs-notif-empty__icon" aria-hidden="true">
              <BellOff size={18} strokeWidth={1.7} />
            </span>
            <p className="fs-notif-empty__title">No notifications yet</p>
            <p className="fs-notif-empty__desc">
              Updates about enquiries, flatmate matches, and shared tasks will appear here once those modules are live.
            </p>
          </div>

          <div className="fs-dropdown__divider" />

          <button
            type="button"
            className="fs-dropdown__footer-link"
            onClick={() => {
              onClose();
              navigate('/notifications');
            }}
          >
            Notification settings &amp; history
          </button>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
