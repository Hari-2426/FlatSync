import { useEffect, useRef, useState } from 'react';
import { motion } from 'framer-motion';
import {
  Check,
  Home,
  MessageSquare,
  MoreVertical,
  ShieldAlert,
  Sparkles,
  Trash2,
  UserCheck,
  UserPlus,
} from 'lucide-react';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatRelativeTime } from '../utils/notificationFormatter';

function getNotificationIcon(type) {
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
      return Sparkles;
  }
}

export function NotificationItem({
  notification,
  compact = false,
  onSelect,
  onMarkRead,
  onRemove,
}) {
  const [menuOpen, setMenuOpen] = useState(false);
  const menuRef = useRef(null);

  useEffect(() => {
    if (!menuOpen) return undefined;
    const onOutside = (e) => {
      if (menuRef.current && !menuRef.current.contains(e.target)) {
        setMenuOpen(false);
      }
    };
    const onEsc = (e) => {
      if (e.key === 'Escape') setMenuOpen(false);
    };
    document.addEventListener('mousedown', onOutside);
    document.addEventListener('keydown', onEsc);
    return () => {
      document.removeEventListener('mousedown', onOutside);
      document.removeEventListener('keydown', onEsc);
    };
  }, [menuOpen]);

  const Icon = getNotificationIcon(notification.type);
  const showAvatar = Boolean(notification.actorName);
  const timeText = formatRelativeTime(notification.updatedAt || notification.createdAt);

  return (
    <motion.div
      layout={!compact}
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, height: 0, marginTop: 0, marginBottom: 0, overflow: 'hidden' }}
      transition={{ duration: 0.22 }}
      className={`nf-item ${!notification.read ? 'is-unread' : ''} ${compact ? 'is-compact' : ''}`}
      role="listitem"
    >
      <button
        type="button"
        className="nf-item__main"
        onClick={() => onSelect?.(notification)}
      >
        <div className="nf-item__visual" aria-hidden="true">
          {showAvatar ? (
            <FlatmateAvatar
              src={notification.actorAvatarUrl}
              name={notification.actorName}
              size={compact ? 38 : 42}
            />
          ) : (
            <span className={`nf-item__icon-circle ${notification.type === 'SECURITY_ALERT' ? 'is-alert' : ''}`}>
              <Icon size={compact ? 17 : 18} strokeWidth={1.8} />
            </span>
          )}
          {!notification.read && <span className="nf-item__dot" aria-label="Unread" />}
        </div>

        <div className="nf-item__body">
          <div className="nf-item__top">
            <span className="nf-item__title">{notification.title}</span>
            <span className="nf-item__time">{timeText}</span>
          </div>
          <p className="nf-item__message">{notification.message}</p>
        </div>
      </button>

      <div className="nf-item__menu-wrap" ref={menuRef}>
        <button
          type="button"
          className="nf-item__menu-btn"
          aria-label="Notification actions"
          aria-haspopup="menu"
          aria-expanded={menuOpen}
          onClick={(e) => {
            e.stopPropagation();
            setMenuOpen((o) => !o);
          }}
        >
          <MoreVertical size={15} />
        </button>

        {menuOpen && (
          <div className="nf-item__menu" role="menu">
            {!notification.read && (
              <button
                type="button"
                role="menuitem"
                className="nf-item__menu-option"
                onClick={(e) => {
                  e.stopPropagation();
                  setMenuOpen(false);
                  onMarkRead?.(notification.id);
                }}
              >
                <Check size={14} />
                <span>Mark as read</span>
              </button>
            )}
            <button
              type="button"
              role="menuitem"
              className="nf-item__menu-option is-danger"
              onClick={(e) => {
                e.stopPropagation();
                setMenuOpen(false);
                onRemove?.(notification.id);
              }}
            >
              <Trash2 size={14} />
              <span>Remove</span>
            </button>
          </div>
        )}
      </div>
    </motion.div>
  );
}
