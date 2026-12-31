import { useEffect } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import {
  Bell,
  ChevronRight,
  LogOut,
  MapPin,
  Settings,
  User,
  X,
} from 'lucide-react';
import {
  mobileSheetBackdropVariants,
  mobileSheetVariants,
} from '../../animations/navigationVariants';
import { useScrollLock } from '../../hooks/useScrollLock';
import { useAppProfile } from '../../context/AppProfileContext';
import { FEATURE_FLAGS } from '../../config/featureFlags';
import { useLocationSelection } from '../../features/location/hooks/useLocationSelection';
import { useMessaging } from '../../features/messaging/context/MessagingContext';
import { useNotifications } from '../../features/notification/hooks/useNotifications';
import { formatUnreadBadge } from '../../features/messaging/utils/messageUtils';
import { useLogout } from '../../hooks/useLogout';
import { Avatar } from '../ui/Avatar';
import { MEGA_MENU_COLUMNS } from './navigationConfig';

/**
 * Responsive mobile navigation bottom sheet / panel.
 * Replaces desktop nav links + mega menu with clean grouped touch-friendly links (>= 44px).
 */
export function MobileNavigation({ isOpen, onClose }) {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const { openLogoutModal } = useLogout();
  const { avatarSrc, fullName, completionPercentage } = useAppProfile();
  const { navbarLabel, setIsDropdownOpen: setLocationDropdownOpen } = useLocationSelection();
  const { unreadCount } = useMessaging();
  const { unreadCount: notifUnreadCount } = useNotifications();

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return undefined;
    const handleKey = (e) => {
      if (e.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', handleKey);
    return () => document.removeEventListener('keydown', handleKey);
  }, [isOpen, onClose]);

  const go = (to) => {
    onClose();
    navigate(to);
  };

  const handleLogout = () => {
    onClose();
    openLogoutModal();
  };

  return (
    <AnimatePresence>
      {isOpen && (
        <div className="fs-mobile-nav" role="dialog" aria-modal="true" aria-label="Navigation menu">
          <motion.div
            className="fs-mobile-nav__backdrop"
            variants={mobileSheetBackdropVariants}
            initial="hidden"
            animate="visible"
            exit="exit"
            onClick={onClose}
          />

          <motion.div
            className="fs-mobile-nav__sheet"
            variants={mobileSheetVariants}
            initial="hidden"
            animate="visible"
            exit="exit"
          >
            <div className="fs-mobile-nav__handle" aria-hidden="true" />

            <div className="fs-mobile-nav__header">
              <div className="fs-mobile-nav__user">
                <Avatar src={avatarSrc} name={fullName} size={40} />
                <div className="fs-mobile-nav__user-info">
                  <p className="fs-mobile-nav__name">{fullName || 'FlatSync Member'}</p>
                  <p className="fs-mobile-nav__sub">
                    <>
                      <MapPin size={12} /> {navbarLabel} · {completionPercentage}% complete
                    </>
                  </p>
                </div>
              </div>
              <button
                type="button"
                className="fs-icon-btn"
                aria-label="Close navigation menu"
                onClick={onClose}
              >
                <X size={20} />
              </button>
            </div>

            <div className="fs-mobile-nav__body">
              <div className="fs-mobile-nav__group">
                <p className="fs-mobile-nav__label">Location</p>
                <button
                  type="button"
                  className="fs-mobile-nav__link"
                  onClick={() => {
                    onClose();
                    setLocationDropdownOpen(true);
                  }}
                >
                  <span className="fs-mobile-nav__inline">
                    <MapPin size={17} /> {navbarLabel}
                  </span>
                  <ChevronRight size={16} />
                </button>
              </div>

              <div className="fs-mobile-nav__group">
                <p className="fs-mobile-nav__label">Main</p>
                {[
                  ...(FEATURE_FLAGS.DASHBOARD_ENABLED
                    ? [{ label: 'Dashboard', to: '/dashboard' }]
                    : []),
                  { label: 'Saved', to: '/saved' },
                  { label: 'Messages', to: '/messages' },
                ].map((link) => (
                  <button
                    key={link.to}
                    type="button"
                    className={`fs-mobile-nav__link ${pathname === link.to ? 'is-active' : ''}`}
                    onClick={() => go(link.to)}
                  >
                    <span className="fs-mobile-nav__inline">
                      <span>{link.label}</span>
                      {link.to === '/messages' && unreadCount > 0 && (
                        <span className="fs-nav-badge" aria-label={`${unreadCount} unread messages`}>
                          {formatUnreadBadge(unreadCount)}
                        </span>
                      )}
                    </span>
                    <ChevronRight size={16} />
                  </button>
                ))}
              </div>

              {MEGA_MENU_COLUMNS.map((col) => (
                <div key={col.id} className="fs-mobile-nav__group">
                  <p className="fs-mobile-nav__label">{col.label}</p>
                  {col.items.map((item) => (
                    <button
                      key={item.id}
                      type="button"
                      className={`fs-mobile-nav__link ${pathname === item.to ? 'is-active' : ''}`}
                      onClick={() => go(item.to)}
                    >
                      <span className="fs-mobile-nav__link-text">
                        <strong>{item.label}</strong>
                        <small>{item.description}</small>
                      </span>
                      <ChevronRight size={16} />
                    </button>
                  ))}
                </div>
              ))}

              <div className="fs-mobile-nav__group">
                <p className="fs-mobile-nav__label">Account</p>
                <button
                  type="button"
                  className={`fs-mobile-nav__link ${pathname === '/profile' ? 'is-active' : ''}`}
                  onClick={() => go('/profile')}
                >
                  <span className="fs-mobile-nav__inline">
                    <User size={17} /> My Profile
                  </span>
                  <ChevronRight size={16} />
                </button>
                <button
                  type="button"
                  className={`fs-mobile-nav__link ${pathname === '/notifications' ? 'is-active' : ''}`}
                  onClick={() => go('/notifications')}
                >
                  <span className="fs-mobile-nav__inline">
                    <Bell size={17} /> Notifications
                    {notifUnreadCount > 0 && (
                      <span className="fs-nav-badge" aria-label={`${notifUnreadCount} unread notifications`}>
                        {formatUnreadBadge(notifUnreadCount)}
                      </span>
                    )}
                  </span>
                  <ChevronRight size={16} />
                </button>
                <button
                  type="button"
                  className={`fs-mobile-nav__link ${pathname === '/settings' ? 'is-active' : ''}`}
                  onClick={() => go('/settings')}
                >
                  <span className="fs-mobile-nav__inline">
                    <Settings size={17} /> Settings
                  </span>
                  <ChevronRight size={16} />
                </button>
                <button
                  type="button"
                  className="fs-mobile-nav__link fs-mobile-nav__link--danger"
                  onClick={handleLogout}
                >
                  <span className="fs-mobile-nav__inline">
                    <LogOut size={17} /> Log out
                  </span>
                </button>
              </div>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}
