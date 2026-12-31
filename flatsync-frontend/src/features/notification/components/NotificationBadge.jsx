import { AnimatePresence, motion } from 'framer-motion';
import { formatNotificationBadge } from '../utils/notificationFormatter';

export function NotificationBadge({ count }) {
  const label = formatNotificationBadge(count);
  return (
    <AnimatePresence mode="popLayout">
      {label && (
        <motion.span
          key={label}
          className="nf-badge"
          initial={{ scale: 0.7, opacity: 0 }}
          animate={{ scale: 1, opacity: 1 }}
          exit={{ scale: 0.7, opacity: 0 }}
          transition={{ duration: 0.18 }}
          aria-label={`${count} unread notifications`}
        >
          {label}
        </motion.span>
      )}
    </AnimatePresence>
  );
}
