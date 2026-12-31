import { useState } from 'react';
import { Outlet, useNavigate } from 'react-router-dom';
import { useAdminAuth } from '../../context/AdminAuthContext';
import { AdminSidebar } from './AdminSidebar';
import { AdminTopbar } from './AdminTopbar';

export function AdminLayout() {
  const { logout } = useAdminAuth();
  const navigate = useNavigate();
  const [collapsed, setCollapsed] = useState(() => {
    try { return localStorage.getItem('fs_admin_sidebar_collapsed') === '1'; }
    catch { return false; }
  });
  const [mobileOpen, setMobileOpen] = useState(false);
  const [logoutConfirm, setLogoutConfirm] = useState(false);

  const toggleCollapse = () => {
    setCollapsed((prev) => {
      const next = !prev;
      try { localStorage.setItem('fs_admin_sidebar_collapsed', next ? '1' : '0'); } catch {}
      return next;
    });
  };

  const handleConfirmLogout = async () => {
    setLogoutConfirm(false);
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="ad-shell">
      <AdminSidebar collapsed={collapsed} onRequestLogout={() => setLogoutConfirm(true)} />

      {mobileOpen && (
        <div className="ad-drawer-root" style={{ justifyContent: 'flex-start' }} role="dialog" aria-modal="true">
          <div className="ad-drawer-backdrop" onClick={() => setMobileOpen(false)} />
          <div style={{ position: 'relative', zIndex: 2, height: '100%' }}>
            <AdminSidebar
              collapsed={false}
              mobileMode
              onNavigate={() => setMobileOpen(false)}
              onRequestLogout={() => setLogoutConfirm(true)}
            />
          </div>
        </div>
      )}

      <div className="ad-main">
        <AdminTopbar
          collapsed={collapsed}
          onToggleCollapse={toggleCollapse}
          onOpenMobile={() => setMobileOpen(true)}
        />
        <main className="ad-content">
          <Outlet />
        </main>
      </div>

      {logoutConfirm && (
        <div className="ad-overlay" role="dialog" aria-modal="true" aria-labelledby="ad-logout-title">
          <div className="ad-modal" style={{ maxWidth: 380 }}>
            <h3 id="ad-logout-title" className="ad-modal__title">Are you sure you want to log out?</h3>
            <p className="ad-modal__sub">Your active administration session will be ended immediately.</p>
            <div className="ad-modal__foot">
              <button type="button" className="ad-btn ad-btn--secondary" onClick={() => setLogoutConfirm(false)}>Cancel</button>
              <button type="button" className="ad-btn ad-btn--danger" onClick={handleConfirmLogout}>Log out</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
