import { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { CheckCircle2, LogOut, User } from 'lucide-react';
import { dropdownItemVariants, dropdownVariants } from '../../animations/navigationVariants';
import { useAppProfile } from '../../context/AppProfileContext';
import { useLogout } from '../../hooks/useLogout';
import { Avatar } from '../ui/Avatar';

/**
 * Profile dropdown triggered by the user avatar/name in the authenticated navbar.
 * Shows avatar/initials, full name, verified email, profile completion %, My Profile, Logout.
 */
export function ProfileDropdown({ isOpen, onClose, triggerRef }) {
  const navigate = useNavigate();
  const panelRef = useRef(null);
  const { openLogoutModal } = useLogout();
  const { avatarSrc, fullName, email, emailVerified, completionPercentage } = useAppProfile();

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

  const handleMyProfile = () => {
    onClose();
    navigate('/profile');
  };

  const handleLogout = () => {
    onClose();
    openLogoutModal();
  };

  return (
    <AnimatePresence>
      {isOpen && (
        <motion.div
          ref={panelRef}
          className="fs-dropdown fs-dropdown--profile"
          role="menu"
          aria-label="Account menu"
          variants={dropdownVariants}
          initial="hidden"
          animate="visible"
          exit="exit"
          style={{ transformOrigin: 'top right' }}
        >
          <div className="fs-dropdown__profile-head">
            <Avatar src={avatarSrc} name={fullName} size={42} />
            <div className="fs-dropdown__profile-meta">
              <p className="fs-dropdown__name">{fullName || 'FlatSync Member'}</p>
              <p className="fs-dropdown__email">
                <span>{email}</span>
                {emailVerified && (
                  <CheckCircle2
                    size={13}
                    className="fs-dropdown__verified"
                    aria-label="Verified email"
                  />
                )}
              </p>
            </div>
          </div>

          <div className="fs-dropdown__completion">
            <div className="fs-dropdown__completion-row">
              <span>Profile completion</span>
              <strong>{completionPercentage}%</strong>
            </div>
            <div className="fs-dropdown__bar" aria-hidden="true">
              <span
                className="fs-dropdown__bar-fill"
                style={{ width: `${Math.min(100, Math.max(0, completionPercentage))}%` }}
              />
            </div>
          </div>

          <div className="fs-dropdown__divider" />

          <motion.button
            type="button"
            role="menuitem"
            className="fs-dropdown__action"
            variants={dropdownItemVariants}
            onClick={handleMyProfile}
          >
            <User size={16} strokeWidth={1.8} />
            <span>My Profile</span>
          </motion.button>

          <motion.button
            type="button"
            role="menuitem"
            className="fs-dropdown__action fs-dropdown__action--danger"
            variants={dropdownItemVariants}
            onClick={handleLogout}
          >
            <LogOut size={16} strokeWidth={1.8} />
            <span>Log out</span>
          </motion.button>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
