import { AnimatePresence, motion } from 'framer-motion';
import { MessageSquare, X } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { useMessaging } from '../context/MessagingContext';

/**
 * Subtle in-app toast notification for messages arriving outside the active visible conversation.
 * Intentionally omits raw message content for privacy.
 */
export function MessageNotification() {
  const navigate = useNavigate();
  const { notification, dismissNotification } = useMessaging();

  return (
    <AnimatePresence>
      {notification && (
        <motion.div
          className="msg-toast-notif"
          role="status"
          aria-live="polite"
          initial={{ opacity: 0, y: 16, scale: 0.97 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          exit={{ opacity: 0, y: 12, scale: 0.97 }}
          transition={{ duration: 0.22, ease: [0.22, 1, 0.36, 1] }}
        >
          <button
            type="button"
            className="msg-toast-notif__body"
            onClick={() => {
              const cid = notification.conversationId;
              dismissNotification();
              navigate(`/messages/${cid}`);
            }}
          >
            <span className="msg-toast-notif__icon" aria-hidden="true">
              <MessageSquare size={16} strokeWidth={2} />
            </span>
            <span className="msg-toast-notif__text">
              <strong>{notification.senderName || 'New message'}</strong>
              <small>You have a new message</small>
            </span>
          </button>
          <button
            type="button"
            className="msg-toast-notif__close"
            aria-label="Dismiss notification"
            onClick={dismissNotification}
          >
            <X size={14} />
          </button>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
