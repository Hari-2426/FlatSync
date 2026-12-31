import { forwardRef, useEffect, useState } from 'react';
import { motion } from 'framer-motion';
import { Bell } from 'lucide-react';
import { IconButton } from '../../../components/ui/IconButton';
import { NotificationBadge } from './NotificationBadge';

export const NotificationBell = forwardRef(function NotificationBell(
  { unreadCount = 0, arrivalPulse = 0, active = false, onClick },
  ref
) {
  const [pulseKey, setPulseKey] = useState(0);

  useEffect(() => {
    if (arrivalPulse > 0) {
      setPulseKey((k) => k + 1);
    }
  }, [arrivalPulse]);

  return (
    <div className="nf-bell-wrap">
      <IconButton
        ref={ref}
        label={unreadCount > 0 ? `Notifications (${unreadCount} unread)` : 'Notifications'}
        active={active}
        aria-haspopup="dialog"
        aria-expanded={active}
        onClick={onClick}
      >
        <motion.span
          key={pulseKey}
          className="nf-bell-icon"
          initial={pulseKey > 0 ? { rotate: -10 } : false}
          animate={{ rotate: 0 }}
          transition={{ type: 'spring', stiffness: 420, damping: 16 }}
        >
          <Bell size={22} strokeWidth={1.8} />
        </motion.span>
      </IconButton>
      <NotificationBadge count={unreadCount} />
    </div>
  );
});
