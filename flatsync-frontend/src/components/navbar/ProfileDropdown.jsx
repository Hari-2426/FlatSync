import { useEffect, useRef, useState } from 'react';
import { ChevronDown, LayoutDashboard, LogOut, Settings, User } from 'lucide-react';
import { getUserInitials } from '../../features/authentication/utils/authUtils';
import { FEATURE_FLAGS } from '../../config/featureFlags';

export function ProfileDropdown({ user, onOpenSection, onLogout, onOpenChange }) {
  const [isOpen, setIsOpen] = useState(false);
  const wrapperRef = useRef(null);

  useEffect(() => {
    onOpenChange?.(isOpen);
  }, [isOpen, onOpenChange]);

  useEffect(() => {
    if (!isOpen) return undefined;

    const handleClickOutside = (event) => {
      if (wrapperRef.current && !wrapperRef.current.contains(event.target)) {
        setIsOpen(false);
      }
    };

    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        setIsOpen(false);
      }
    };

    document.addEventListener('mousedown', handleClickOutside);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen]);

  const handleSelect = (section) => {
    setIsOpen(false);
    onOpenSection(section);
  };

  return (
    <div className="profile-menu" ref={wrapperRef}>
      <button
        type="button"
        className="profile-menu__trigger"
        aria-expanded={isOpen}
        aria-haspopup="menu"
        aria-label={`Account menu for ${user.fullName}`}
        onClick={() => setIsOpen((prev) => !prev)}
      >
        <span className="profile-menu__avatar" aria-hidden="true">
          {getUserInitials(user.fullName)}
        </span>
        <ChevronDown
          size={14}
          strokeWidth={2.2}
          className={`navbar__chevron ${isOpen ? 'is-rotated' : ''}`}
        />
      </button>

      {isOpen && (
        <div
          className="profile-dropdown"
          role="menu"
          aria-label="User account menu"
        >
          <div className="profile-dropdown__header">
            <p className="profile-dropdown__name">{user.fullName}</p>
            <p className="profile-dropdown__email">{user.email}</p>
          </div>

          <button
            type="button"
            className="profile-dropdown__item"
            role="menuitem"
            onClick={() => handleSelect('profile')}
          >
            <User size={15} strokeWidth={1.9} />
            <span>My Profile</span>
          </button>

          {FEATURE_FLAGS.DASHBOARD_ENABLED && (
            <button
              type="button"
              className="profile-dropdown__item"
              role="menuitem"
              onClick={() => handleSelect('dashboard')}
            >
              <LayoutDashboard size={15} strokeWidth={1.9} />
              <span>Dashboard</span>
            </button>
          )}

          <button
            type="button"
            className="profile-dropdown__item"
            role="menuitem"
            onClick={() => handleSelect('settings')}
          >
            <Settings size={15} strokeWidth={1.9} />
            <span>Settings</span>
          </button>

          <div className="profile-dropdown__divider" aria-hidden="true" />

          <button
            type="button"
            className="profile-dropdown__item profile-dropdown__item--danger"
            role="menuitem"
            onClick={() => {
              setIsOpen(false);
              onLogout();
            }}
          >
            <LogOut size={15} strokeWidth={1.9} />
            <span>Logout</span>
          </button>
        </div>
      )}
    </div>
  );
}
