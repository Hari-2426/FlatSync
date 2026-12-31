import { LogOut } from 'lucide-react';
import { motion } from 'framer-motion';
import { useLogout } from '../../../hooks/useLogout';

export function ProfileHeader() {
  const { openLogoutModal } = useLogout();

  return (
    <header className="pf-header">
      <div>
        <h1 className="pf-header__title">My Profile</h1>
        <p className="pf-header__subtitle">
          Manage your personal information and living preferences.
        </p>
      </div>

      <motion.button
        type="button"
        className="pf-logout-btn"
        whileTap={{ scale: 0.98 }}
        onClick={openLogoutModal}
      >
        <LogOut size={16} strokeWidth={1.9} />
        <span>Log out</span>
      </motion.button>
    </header>
  );
}
