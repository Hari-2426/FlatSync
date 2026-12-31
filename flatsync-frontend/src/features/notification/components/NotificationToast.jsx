import { useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { Bell, Home, MessageSquare, ShieldAlert, UserCheck, UserPlus, X } from 'lucide-react';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { useNotifications } from '../hooks/useNotifications';
import { resolveNotificationRoute } from '../utils/notificationNavigation';

function toastIcon(type) {
  switch (type) {
    case 'CONNECTION_REQUEST_RECEIVED':
      return UserPlus;
    case 'CONNECTION_REQUEST_ACCEPTED':
      return UserCheck;
    case 'NEW_MESSAGE':
      return MessageSquare;
    case 'PROPERTY_ENQUIRY_RECEIVED':
    case 'PROPERTY_ENQUIRY_ACCEPTED':
    case 'PROPERTY_ENQUIRY_DECLINED':
    case 'LISTING_PUBLISHED':
    case 'LISTING_PAUSED':
    case 'LISTING_OCCUPIED':
    case 'LISTING_EXPIRED':
      return Home;
    case 'SECURITY_ALERT':
      return ShieldAlert;
    default:
      return Bell;
  }
}

export function NotificationToast() {
  const navigate = useNavigate();
  const {
    toasts,
    dismissToast,
    pauseToastDismiss,
    resumeToastDismiss,
    markAsRead,
  } = useNotifications();

  return (
    <div className="nf-toast-stack" aria-live="polite" aria-relevant="additions">
      <AnimatePresence initial={false}>
        {toasts.map((toast) => {
          const Icon = toastIcon(toast.type);
          return (
            <motion.div
              key={toast.toastId}
              className="nf-toast"
              role="status"
              initial={{ opacity: 0, y: -10, scale: 0.98 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: -8, scale: 0.97 }}
              transition={{ duration: 0.22 }}
              onMouseEnter={() => pauseToastDismiss(toast.toastId)}
              onMouseLeave={() => resumeToastDismiss(toast.toastId)}
              onFocus={() => pauseToastDismiss(toast.toastId)}
              onBlur={() => resumeToastDismiss(toast.toastId)}
            >
              <button
                type="button"
                className="nf-toast__main"
                onClick={() => {
                  dismissToast(toast.toastId);
                  if (!toast.read) markAsRead(toast.id);
                  navigate(resolveNotificationRoute(toast));
                }}
              >
                {toast.actorName ? (
                  <FlatmateAvatar
                    src={toast.actorAvatarUrl}
                    name={toast.actorName}
                    size={34}
                  />
                ) : (
                  <span className="nf-toast__icon" aria-hidden="true">
                    <Icon size={16} strokeWidth={1.9} />
                  </span>
                )}
                <div className="nf-toast__body">
                  <strong className="nf-toast__title">{toast.title}</strong>
                  <span className="nf-toast__msg">{toast.message}</span>
                </div>
              </button>
              <button
                type="button"
                className="nf-toast__close"
                aria-label="Dismiss notification"
                onClick={() => dismissToast(toast.toastId)}
              >
                <X size={14} />
              </button>
            </motion.div>
          );
        })}
      </AnimatePresence>
    </div>
  );
}
