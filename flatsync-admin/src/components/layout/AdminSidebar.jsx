import { useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Building2,
  FileSearch,
  Flag,
  History,
  Home,
  LayoutDashboard,
  LogOut,
  Megaphone,
  Settings,
  Shield,
  UserCheck,
  Users,
} from 'lucide-react';
import { useAdminAuth } from '../../context/AdminAuthContext';

const GROUPS = [
  {
    label: 'OVERVIEW',
    items: [
      { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/analytics', label: 'Analytics', icon: BarChart3 },
    ],
  },
  {
    label: 'MANAGEMENT',
    items: [
      { to: '/users', label: 'Users', icon: Users },
      { to: '/properties', label: 'Properties', icon: Building2 },
      { to: '/households', label: 'Households', icon: Home },
      { to: '/administrators', label: 'Administrators', icon: Shield, superOnly: true },
    ],
  },
  {
    label: 'MODERATION',
    items: [
      { to: '/reports', label: 'Reports & Complaints', icon: Flag },
      { to: '/moderation-history', label: 'Moderation History', icon: History },
    ],
  },
  {
    label: 'COMMUNICATION',
    items: [
      { to: '/announcements', label: 'Announcements', icon: Megaphone },
    ],
  },
  {
    label: 'SYSTEM',
    items: [
      { to: '/audit-logs', label: 'Audit Logs', icon: FileSearch, superOnly: true },
      { to: '/platform-settings', label: 'Platform Settings', icon: Settings, superOnly: true },
    ],
  },
];

export function AdminSidebar({ collapsed, onRequestLogout, mobileMode = false, onNavigate }) {
  const { isSuperAdmin } = useAdminAuth();

  return (
    <aside className={`ad-sidebar ${collapsed && !mobileMode ? 'is-collapsed' : ''}`} style={mobileMode ? { display: 'flex', height: '100%', width: 256 } : undefined}>
      <div className="ad-sidebar__brand">
        <span className="ad-brand-mark" aria-hidden="true">F</span>
        {(!collapsed || mobileMode) && (
          <div className="ad-brand-text">
            <strong>FlatSync</strong>
            <span>Administration</span>
          </div>
        )}
      </div>

      <nav className="ad-sidebar__nav" aria-label="Administration navigation">
        {GROUPS.map((group) => {
          const visible = group.items.filter((i) => !i.superOnly || isSuperAdmin);
          if (visible.length === 0) return null;
          return (
            <div key={group.label}>
              <p className="ad-nav-group__label">{group.label}</p>
              {visible.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    title={collapsed && !mobileMode ? item.label : undefined}
                    className={({ isActive }) => `ad-nav-item ${isActive ? 'is-active' : ''}`}
                    onClick={() => onNavigate?.()}
                  >
                    <Icon size={18} strokeWidth={1.85} />
                    <span>{item.label}</span>
                  </NavLink>
                );
              })}
            </div>
          );
        })}
      </nav>

      <div className="ad-sidebar__foot">
        <NavLink
          to="/my-account"
          title={collapsed && !mobileMode ? 'My Account' : undefined}
          className={({ isActive }) => `ad-nav-item ${isActive ? 'is-active' : ''}`}
          onClick={() => onNavigate?.()}
        >
          <UserCheck size={18} strokeWidth={1.85} />
          <span>My Account</span>
        </NavLink>
        <button
          type="button"
          className="ad-nav-item"
          title={collapsed && !mobileMode ? 'Logout' : undefined}
          onClick={() => { onNavigate?.(); onRequestLogout?.(); }}
        >
          <LogOut size={18} strokeWidth={1.85} />
          <span>Logout</span>
        </button>
      </div>
    </aside>
  );
}
