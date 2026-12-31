import { LayoutDashboard, LogOut, Settings, User } from 'lucide-react';
import { Modal } from '../../../components/common/Modal';
import { Button } from '../../../components/common/Button';
import { useAuth } from '../hooks/useAuth';
import { getUserInitials } from '../utils/authUtils';

const PLACEHOLDER_COPY = {
  profile: {
    title: 'My Profile',
    subtitle: 'Temporary preview · Full profile module coming soon',
    icon: User,
    description:
      'Soon you will be able to update your living preferences, budget range, work schedule, and flatmate bio here.',
  },
  dashboard: {
    title: 'Dashboard',
    subtitle: 'Temporary preview · Connected workspace coming soon',
    icon: LayoutDashboard,
    description:
      'Your unified FlatSync hub for saved flats, active flatmate chats, shared expense splits, and weekly household chores will live here.',
  },
  settings: {
    title: 'Settings',
    subtitle: 'Temporary preview · Account controls coming soon',
    icon: Settings,
    description:
      'Notification preferences, password updates, email verification status, and privacy controls will be managed here once the Spring Boot API is live.',
  },
};

export function AccountPlaceholder() {
  const { user, activePlaceholder, closePlaceholder, logout } = useAuth();
  if (!activePlaceholder || !user) return null;

  const meta = PLACEHOLDER_COPY[activePlaceholder] || PLACEHOLDER_COPY.dashboard;
  const Icon = meta.icon;

  return (
    <Modal
      isOpen={Boolean(activePlaceholder)}
      title={meta.title}
      subtitle={meta.subtitle}
      onClose={closePlaceholder}
      maxWidth={500}
    >
      <div className="account-placeholder">
        <div className="account-placeholder__card">
          <div className="account-placeholder__avatar" aria-hidden="true">
            {getUserInitials(user.fullName)}
          </div>
          <div>
            <span className="account-placeholder__badge">
              <Icon size={12} />
              <span>Preview placeholder</span>
            </span>
            <p className="account-placeholder__name">{user.fullName}</p>
            <p className="account-placeholder__email">{user.email}</p>
          </div>
        </div>

        <p className="fs-note" style={{ marginBottom: 0 }}>
          {meta.description}
        </p>

        <div className="fs-modal-footer-actions" style={{ justifyContent: 'space-between' }}>
          <Button variant="outline" onClick={logout}>
            <LogOut size={15} />
            <span>Logout</span>
          </Button>
          <Button variant="navy" onClick={closePlaceholder}>
            Done
          </Button>
        </div>
      </div>
    </Modal>
  );
}
