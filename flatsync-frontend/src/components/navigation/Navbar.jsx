import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { ChevronDown, Menu } from 'lucide-react';
import { navbarEntranceVariants } from '../../animations/navigationVariants';
import { MOTION_EASE } from '../../animations/motionConfig';
import { useAppProfile } from '../../context/AppProfileContext';
import { getDefaultAuthenticatedRoute } from '../../utils/getDefaultAuthenticatedRoute';
import { LocationSelector } from '../../features/location/components/LocationSelector';
import { useLocationSelection } from '../../features/location/hooks/useLocationSelection';
import { useMessaging } from '../../features/messaging/context/MessagingContext';
import { useNotifications } from '../../features/notification/hooks/useNotifications';
import { NotificationBell } from '../../features/notification/components/NotificationBell';
import { NotificationDropdown } from '../../features/notification/components/NotificationDropdown';
import { formatUnreadBadge } from '../../features/messaging/utils/messageUtils';
import { FlatSyncLogo } from '../icons/FlatSyncLogo';
import { AnimatedSettingsIcon } from '../icons/AnimatedIcons';
import { Avatar } from '../ui/Avatar';
import { IconButton } from '../ui/IconButton';
import { isExplorePathActive, PRIMARY_NAV_ITEMS } from './navigationConfig';
import { NavigationIndicator } from './NavigationIndicator';
import { MegaMenu } from './MegaMenu';
import { ProfileDropdown } from './ProfileDropdown';
import { MobileNavigation } from './MobileNavigation';
import './Navbar.css';

let hasNavbarEntered = false;

export function Navbar() {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const { avatarSrc, firstName, fullName, purposes } = useAppProfile();
  const { unreadCount } = useMessaging();
  const { unreadCount: notifUnreadCount, arrivalPulse } = useNotifications();
  const homeRoute = getDefaultAuthenticatedRoute({ onboardingCompleted: true, purposes });
  const { setIsDropdownOpen: setLocationDropdownOpen } = useLocationSelection();

  const [isScrolled, setIsScrolled] = useState(false);
  const [isMegaOpen, setIsMegaOpen] = useState(false);
  const [isProfileOpen, setIsProfileOpen] = useState(false);
  const [isNotifOpen, setIsNotifOpen] = useState(false);
  const [isMobileOpen, setIsMobileOpen] = useState(false);
  const [settingsHovered, setSettingsHovered] = useState(false);

  const exploreBtnRef = useRef(null);
  const profileBtnRef = useRef(null);
  const notifBtnRef = useRef(null);
  const openTimerRef = useRef(null);
  const closeTimerRef = useRef(null);

  const shouldAnimateEntrance = !hasNavbarEntered;
  useEffect(() => {
    hasNavbarEntered = true;
  }, []);

  // Track window scroll to adjust translucent navbar opacity & height
  useEffect(() => {
    const onScroll = () => setIsScrolled(window.scrollY > 24);
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  // Close menus on route change
  useEffect(() => {
    setIsMegaOpen(false);
    setIsProfileOpen(false);
    setIsNotifOpen(false);
    setIsMobileOpen(false);
    setLocationDropdownOpen(false);
  }, [pathname, setLocationDropdownOpen]);

  // Clear pending hover timers on unmount
  useEffect(() => () => {
    clearTimeout(openTimerRef.current);
    clearTimeout(closeTimerRef.current);
  }, []);

  const scheduleOpenMega = useCallback(() => {
    clearTimeout(closeTimerRef.current);
    openTimerRef.current = setTimeout(() => {
      setIsProfileOpen(false);
      setIsNotifOpen(false);
      setLocationDropdownOpen(false);
      setIsMegaOpen(true);
    }, 110);
  }, [setLocationDropdownOpen]);

  const scheduleCloseMega = useCallback(() => {
    clearTimeout(openTimerRef.current);
    closeTimerRef.current = setTimeout(() => setIsMegaOpen(false), 180);
  }, []);

  const handleToggleMega = () => {
    clearTimeout(openTimerRef.current);
    clearTimeout(closeTimerRef.current);
    setIsProfileOpen(false);
    setIsNotifOpen(false);
    setLocationDropdownOpen(false);
    setIsMegaOpen((prev) => !prev);
  };

  const handleToggleProfile = () => {
    setIsMegaOpen(false);
    setIsNotifOpen(false);
    setLocationDropdownOpen(false);
    setIsProfileOpen((prev) => !prev);
  };

  const handleToggleNotif = () => {
    setIsMegaOpen(false);
    setIsProfileOpen(false);
    setLocationDropdownOpen(false);
    setIsNotifOpen((prev) => !prev);
  };

  const getIsActive = (item) => {
    if (item.type === 'megamenu') {
      return isExplorePathActive(pathname) || isMegaOpen;
    }
    if (item.to === '/messages') {
      return pathname === '/messages' || pathname.startsWith('/messages/');
    }
    return pathname === item.to;
  };

  return (
    <>
      <motion.header
        className={`fs-navbar ${isScrolled ? 'is-scrolled' : ''}`}
        variants={navbarEntranceVariants}
        initial={shouldAnimateEntrance ? 'hidden' : 'visible'}
        animate="visible"
      >
        <div className="fs-navbar__inner">
          {/* Left: Brand */}
          <div className="fs-navbar__left">
            <Link to={homeRoute} className="fs-navbar__brand" aria-label="FlatSync Home">
              <FlatSyncLogo size={32} />
            </Link>
          </div>

          {/* Center: Primary navigation */}
          <nav className="fs-navbar__center" aria-label="Primary navigation">
            {PRIMARY_NAV_ITEMS.map((item) => {
              const active = getIsActive(item);
              if (item.type === 'megamenu') {
                return (
                  <button
                    key={item.id}
                    ref={exploreBtnRef}
                    type="button"
                    aria-haspopup="menu"
                    aria-expanded={isMegaOpen}
                    className={`fs-nav__item ${active ? 'is-active' : ''}`}
                    onClick={handleToggleMega}
                    onMouseEnter={scheduleOpenMega}
                    onMouseLeave={scheduleCloseMega}
                  >
                    <span>{item.label}</span>
                    <motion.span
                      className="fs-nav__chevron"
                      animate={{ rotate: isMegaOpen ? 180 : 0 }}
                      transition={{ duration: 0.24, ease: MOTION_EASE }}
                    >
                      <ChevronDown size={15} strokeWidth={2} />
                    </motion.span>
                    {active && <NavigationIndicator />}
                  </button>
                );
              }

              return (
                <Link
                  key={item.id}
                  to={item.to}
                  className={`fs-nav__item ${active ? 'is-active' : ''}`}
                >
                  <span>{item.label}</span>
                  {item.id === 'messages' && unreadCount > 0 && (
                    <span className="fs-nav-badge" aria-label={`${unreadCount} unread messages`}>
                      {formatUnreadBadge(unreadCount)}
                    </span>
                  )}
                  {active && <NavigationIndicator />}
                </Link>
              );
            })}
          </nav>

          {/* Right: Location selector, Bell, Settings, Profile */}
          <div className="fs-navbar__right">
            <LocationSelector
              onOpenChange={(open) => {
                if (open) {
                  setIsMegaOpen(false);
                  setIsProfileOpen(false);
                  setIsNotifOpen(false);
                }
              }}
            />

            <div className="fs-navbar__anchor">
              <NotificationBell
                ref={notifBtnRef}
                unreadCount={notifUnreadCount}
                arrivalPulse={arrivalPulse}
                active={isNotifOpen}
                onClick={handleToggleNotif}
              />

              <NotificationDropdown
                isOpen={isNotifOpen}
                onClose={() => setIsNotifOpen(false)}
                triggerRef={notifBtnRef}
              />
            </div>

            <IconButton
              label="Settings"
              active={pathname === '/settings'}
              className="fs-navbar__settings-btn"
              onMouseEnter={() => setSettingsHovered(true)}
              onMouseLeave={() => setSettingsHovered(false)}
              onClick={() => navigate('/settings')}
            >
              <AnimatedSettingsIcon size={20} hovered={settingsHovered} />
            </IconButton>

            <div className="fs-navbar__anchor fs-navbar__profile-anchor">
              <button
                ref={profileBtnRef}
                type="button"
                aria-haspopup="menu"
                aria-expanded={isProfileOpen}
                className={`fs-navbar__profile-btn ${isProfileOpen ? 'is-open' : ''}`}
                onClick={handleToggleProfile}
              >
                <Avatar src={avatarSrc} name={fullName} size={32} />
                <span className="fs-navbar__profile-name">{firstName}</span>
                <motion.span
                  className="fs-nav__chevron"
                  animate={{ rotate: isProfileOpen ? 180 : 0 }}
                  transition={{ duration: 0.22, ease: MOTION_EASE }}
                >
                  <ChevronDown size={14} strokeWidth={2} />
                </motion.span>
              </button>

              <ProfileDropdown
                isOpen={isProfileOpen}
                onClose={() => setIsProfileOpen(false)}
                triggerRef={profileBtnRef}
              />
            </div>

            <IconButton
              label="Open navigation menu"
              className="fs-navbar__mobile-toggle"
              onClick={() => setIsMobileOpen(true)}
            >
              <Menu size={21} strokeWidth={1.9} />
            </IconButton>
          </div>
        </div>
      </motion.header>

      <MegaMenu
        isOpen={isMegaOpen}
        onClose={() => setIsMegaOpen(false)}
        onMouseEnter={() => clearTimeout(closeTimerRef.current)}
        onMouseLeave={scheduleCloseMega}
        triggerRef={exploreBtnRef}
      />

      <MobileNavigation
        isOpen={isMobileOpen}
        onClose={() => setIsMobileOpen(false)}
      />
    </>
  );
}
