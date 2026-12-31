import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { Bell, Menu, PanelLeftClose, PanelLeftOpen } from 'lucide-react';
import { useAdminAuth } from '../../context/AdminAuthContext';
import { useAdminNotifications } from '../../context/AdminNotificationContext';

const BREADCRUMBS = {
  '/dashboard': 'Dashboard',
  '/analytics': 'Analytics',
  '/users': 'Users',
  '/properties': 'Properties',
  '/households': 'Households',
  '/administrators': 'Administrators',
  '/reports': 'Reports & Complaints',
  '/moderation-history': 'Moderation History',
  '/announcements': 'Announcements',
  '/audit-logs': 'Audit Logs',
  '/platform-settings': 'Platform Settings',
  '/my-account': 'My Account',
};

export function AdminTopbar({ collapsed, onToggleCollapse, onOpenMobile }) {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const { admin, isSuperAdmin } = useAdminAuth();
  const { items, unreadCount, markRead, markAllRead } = useAdminNotifications();
  const [notifOpen, setNotifOpen] = useState(false);

  const crumb = BREADCRUMBS[pathname] || 'Administration';

  return (
    <header className="ad-topbar">
      <div className="ad-topbar__left">
        <button type="button" className="ad-btn ad-btn--ghost ad-mobile-toggle" aria-label="Open menu" onClick={onOpenMobile}>
          <Menu size={19} />
        </button>
        <button
          type="button"
          className="ad-btn ad-btn--ghost"
          aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          onClick={onToggleCollapse}
        >
          {collapsed ? <PanelLeftOpen size={18} /> : <PanelLeftClose size={18} />}
        </button>
        <span className="ad-breadcrumb">{crumb}</span>
      </div>

      <div className="ad-topbar__right">
        <div className="ad-notif-wrap">
          <button
            type="button"
            className="ad-btn ad-btn--ghost"
            aria-label="Notifications"
            onClick={() => setNotifOpen((o) => !o)}
          >
            <Bell size={18} />
            {unreadCount > 0 && <span className="ad-notif-badge">{unreadCount > 99 ? '99+' : unreadCount}</span>}
          </button>
          {notifOpen && (
            <div className="ad-notif-dropdown" role="menu">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '10px 14px', borderBottom: '1px solid #E6E8EB' }}>
                <strong style={{ fontSize: 13 }}>Notifications</strong>
                {unreadCount > 0 && (
                  <button type="button" className="ad-btn ad-btn--ghost" style={{ fontSize: 12, padding: '2px 6px' }} onClick={markAllRead}>
                    Mark all read
                  </button>
                )}
              </div>
              <div style={{ maxHeight: 300, overflowY: 'auto' }}>
                {items.length === 0 ? (
                  <div className="ad-empty" style={{ padding: 20 }}>No notifications yet.</div>
                ) : items.map((n) => (
                  <button
                    key={n.id}
                    type="button"
                    style={{
                      width: '100%', textAlign: 'left', border: 'none', borderBottom: '1px solid #E6E8EB',
                      background: n.read ? '#FFFFFF' : '#FFF8F7', padding: '10px 14px', cursor: 'pointer',
                    }}
                    onClick={() => {
                      if (!n.read) markRead(n.id);
                      setNotifOpen(false);
                      if (n.referenceType === 'REPORT') navigate('/reports');
                    }}
                  >
                    <div style={{ fontWeight: 600, fontSize: 13, color: '#17191C' }}>{n.title}</div>
                    <div style={{ fontSize: 12, color: '#626870', marginTop: 2 }}>{n.message}</div>
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>

        <span className={`ad-role-pill ${isSuperAdmin ? 'is-super' : ''}`}>
          {isSuperAdmin ? 'SUPER ADMIN' : 'ADMIN'}
        </span>

        <button
          type="button"
          className="ad-btn ad-btn--ghost"
          onClick={() => navigate('/my-account')}
          style={{ fontWeight: 600, color: '#17191C' }}
        >
          {admin?.fullName || 'Admin'}
        </button>
      </div>
    </header>
  );
}
