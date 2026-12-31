import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { adminRequest } from '../services/adminApiClient';
import { useAdminAuth } from './AdminAuthContext';

const AdminNotificationContext = createContext(null);

export function AdminNotificationProvider({ children }) {
  const { isAuthenticated, mustChangePassword } = useAdminAuth();
  const [items, setItems] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);

  const refresh = useCallback(async () => {
    if (!isAuthenticated || mustChangePassword) return;
    try {
      const data = await adminRequest('/admin/notifications?page=0&size=20');
      setItems(Array.isArray(data?.items) ? data.items : []);
      setUnreadCount(Number(data?.unreadCount || 0));
    } catch {
      // Non-fatal polling error
    }
  }, [isAuthenticated, mustChangePassword]);

  useEffect(() => {
    if (!isAuthenticated || mustChangePassword) {
      setItems([]);
      setUnreadCount(0);
      return undefined;
    }
    refresh();
    const id = setInterval(refresh, 30000);
    return () => clearInterval(id);
  }, [isAuthenticated, mustChangePassword, refresh]);

  const markRead = useCallback(async (id) => {
    try {
      await adminRequest(`/admin/notifications/${id}/read`, { method: 'PATCH' });
      refresh();
    } catch {}
  }, [refresh]);

  const markAllRead = useCallback(async () => {
    try {
      await adminRequest('/admin/notifications/read-all', { method: 'POST' });
      refresh();
    } catch {}
  }, [refresh]);

  const value = useMemo(() => ({ items, unreadCount, refresh, markRead, markAllRead }), [items, unreadCount, refresh, markRead, markAllRead]);
  return <AdminNotificationContext.Provider value={value}>{children}</AdminNotificationContext.Provider>;
}

export function useAdminNotifications() {
  const ctx = useContext(AdminNotificationContext);
  if (!ctx) throw new Error('useAdminNotifications must be used inside AdminNotificationProvider');
  return ctx;
}
