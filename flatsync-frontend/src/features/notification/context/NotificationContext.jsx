import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { useMessaging } from '../../messaging/context/MessagingContext';
import { notificationService } from '../services/notificationService';
import { useNotificationSocket } from '../hooks/useNotificationSocket';
import { mergeNotificationsById } from '../utils/notificationGrouping';
import { playSubtleNotificationTone } from '../utils/notificationFormatter';

const NotificationContext = createContext(null);

const MAX_TOASTS = 3;
const TOAST_TTL_MS = 4200;

export function NotificationProvider({ children }) {
  const { isAuthenticated, user } = useAuth();
  const { activeConversationId } = useMessaging();

  const [recentItems, setRecentItems] = useState([]);
  const [recentLoaded, setRecentLoaded] = useState(false);
  const [recentError, setRecentError] = useState('');
  const [unreadCount, setUnreadCount] = useState(0);
  const [unreadByCategory, setUnreadByCategory] = useState({});
  const [arrivalPulse, setArrivalPulse] = useState(0);
  const [toasts, setToasts] = useState([]);
  const [preferences, setPreferences] = useState(null);
  const [prefsLoading, setPrefsLoading] = useState(false);
  const [prefsError, setPrefsError] = useState('');
  const [lastWsEvent, setLastWsEvent] = useState(null);

  const activeConvRef = useRef(null);
  const prefsRef = useRef(null);
  const loadedForUserRef = useRef(null);
  const toastTimersRef = useRef(new Map());
  const toastSeenIdsRef = useRef(new Set());
  const bcRef = useRef(null);

  activeConvRef.current = activeConversationId;
  prefsRef.current = preferences;

  // Cross-tab toast dedup (never show duplicate toasts across open tabs)
  useEffect(() => {
    if (typeof BroadcastChannel === 'undefined') return undefined;
    const ch = new BroadcastChannel('flatsync_notif_toast');
    ch.onmessage = (ev) => {
      if (ev?.data?.dedupKey) {
        toastSeenIdsRef.current.add(ev.data.dedupKey);
      }
    };
    bcRef.current = ch;
    return () => {
      ch.close();
      bcRef.current = null;
    };
  }, []);

  const clearToastTimer = useCallback((toastId) => {
    const t = toastTimersRef.current.get(toastId);
    if (t) {
      clearTimeout(t);
      toastTimersRef.current.delete(toastId);
    }
  }, []);

  const dismissToast = useCallback((toastId) => {
    clearToastTimer(toastId);
    setToasts((prev) => prev.filter((t) => t.toastId !== toastId));
  }, [clearToastTimer]);

  const scheduleToastDismiss = useCallback((toastId, ms = TOAST_TTL_MS) => {
    clearToastTimer(toastId);
    const timer = setTimeout(() => {
      toastTimersRef.current.delete(toastId);
      setToasts((prev) => prev.filter((t) => t.toastId !== toastId));
    }, ms);
    toastTimersRef.current.set(toastId, timer);
  }, [clearToastTimer]);

  const enqueueToast = useCallback((notif) => {
    if (!notif?.id) return;
    // Do not show toast if recipient is actively viewing the exact conversation
    const isViewingConv =
      notif.referenceType === 'CONVERSATION'
      && notif.referenceId
      && activeConvRef.current === notif.referenceId
      && document.visibilityState === 'visible';
    if (isViewingConv) return;

    const dedupKey = `${notif.id}:v${notif.version ?? 0}`;
    if (toastSeenIdsRef.current.has(dedupKey)) return;
    toastSeenIdsRef.current.add(dedupKey);
    if (toastSeenIdsRef.current.size > 150) {
      toastSeenIdsRef.current.clear();
      toastSeenIdsRef.current.add(dedupKey);
    }
    try {
      bcRef.current?.postMessage({ dedupKey });
    } catch {
      // Ignore BroadcastChannel errors
    }

    const toastId = notif.id;
    setToasts((prev) => {
      const without = prev.filter((t) => t.toastId !== toastId);
      return [{ ...notif, toastId }, ...without].slice(0, MAX_TOASTS);
    });
    scheduleToastDismiss(toastId);

    if (prefsRef.current?.soundEnabled) {
      playSubtleNotificationTone();
    }
  }, [scheduleToastDismiss]);

  const refreshUnreadCount = useCallback(async () => {
    if (!isAuthenticated) return;
    try {
      const res = await notificationService.getUnreadCount();
      setUnreadCount(Number(res?.totalUnread || 0));
      setUnreadByCategory(res?.byCategory || {});
    } catch {
      // Non-fatal
    }
  }, [isAuthenticated]);

  const refreshRecent = useCallback(async () => {
    if (!isAuthenticated) return;
    setRecentError('');
    try {
      const res = await notificationService.list({ limit: 12 });
      setRecentItems(res?.items || []);
      setUnreadCount(Number(res?.unreadCount ?? 0));
      setRecentLoaded(true);
    } catch {
      setRecentError('Unable to load notifications.');
      setRecentLoaded(true);
    }
  }, [isAuthenticated]);

  const loadPreferences = useCallback(async () => {
    if (!isAuthenticated) return null;
    setPrefsLoading(true);
    setPrefsError('');
    try {
      const res = await notificationService.getPreferences();
      setPreferences(res);
      return res;
    } catch {
      setPrefsError('Unable to load notification preferences.');
      return null;
    } finally {
      setPrefsLoading(false);
    }
  }, [isAuthenticated]);

  const updatePreferences = useCallback(async (patch) => {
    if (!preferences) return { ok: false };
    const previous = preferences;
    const optimistic = { ...preferences, ...patch };
    setPreferences(optimistic);
    setPrefsError('');
    try {
      const saved = await notificationService.updatePreferences({
        messageNotifications: optimistic.messageNotifications,
        connectionNotifications: optimistic.connectionNotifications,
        propertyNotifications: optimistic.propertyNotifications,
        enquiryNotifications: optimistic.enquiryNotifications,
        householdNotifications: optimistic.householdNotifications ?? true,
        taskNotifications: optimistic.taskNotifications ?? true,
        expenseNotifications: optimistic.expenseNotifications ?? true,
        systemNotifications: optimistic.systemNotifications,
        soundEnabled: optimistic.soundEnabled,
      });
      setPreferences(saved);
      return { ok: true, data: saved };
    } catch (err) {
      setPreferences(previous);
      setPrefsError(err?.message || 'Could not save preferences. Please try again.');
      return { ok: false, error: err?.message };
    }
  }, [preferences]);

  const markAsRead = useCallback(async (notificationId) => {
    if (!notificationId) return null;
    // Optimistic update
    let wasUnread = false;
    setRecentItems((prev) =>
      prev.map((item) => {
        if (item.id === notificationId) {
          wasUnread = !item.read;
          return { ...item, read: true, readAt: item.readAt || new Date().toISOString() };
        }
        return item;
      })
    );
    if (wasUnread) {
      setUnreadCount((c) => Math.max(0, c - 1));
    }
    try {
      const updated = await notificationService.markAsRead(notificationId);
      setRecentItems((prev) => mergeNotificationsById(prev, [updated]));
      refreshUnreadCount();
      return updated;
    } catch {
      refreshRecent();
      refreshUnreadCount();
      return null;
    }
  }, [refreshRecent, refreshUnreadCount]);

  const markAllAsRead = useCallback(async () => {
    const nowIso = new Date().toISOString();
    setRecentItems((prev) => prev.map((item) => (item.read ? item : { ...item, read: true, readAt: nowIso })));
    setUnreadCount(0);
    setUnreadByCategory({});
    try {
      await notificationService.markAllAsRead();
      refreshUnreadCount();
      return true;
    } catch {
      refreshRecent();
      refreshUnreadCount();
      return false;
    }
  }, [refreshRecent, refreshUnreadCount]);

  const removeNotification = useCallback(async (notificationId) => {
    if (!notificationId) return false;
    let wasUnread = false;
    setRecentItems((prev) => {
      const target = prev.find((i) => i.id === notificationId);
      if (target && !target.read) wasUnread = true;
      return prev.filter((i) => i.id !== notificationId);
    });
    if (wasUnread) {
      setUnreadCount((c) => Math.max(0, c - 1));
    }
    try {
      await notificationService.remove(notificationId);
      refreshUnreadCount();
      return true;
    } catch {
      refreshRecent();
      refreshUnreadCount();
      return false;
    }
  }, [refreshRecent, refreshUnreadCount]);

  const clearReadNotifications = useCallback(async () => {
    try {
      const res = await notificationService.clearRead();
      setRecentItems((prev) => prev.filter((i) => !i.read));
      return { ok: true, removedCount: res?.removedCount ?? 0 };
    } catch {
      return { ok: false };
    }
  }, []);

  // Handle real-time STOMP notification events (single source of truth across tabs)
  const handleWsEvent = useCallback((event) => {
    if (!event?.eventType) return;
    setLastWsEvent({ ...event, _seq: Date.now() + Math.random() });

    if (typeof event.unreadCount === 'number') {
      setUnreadCount(event.unreadCount);
    }

    switch (event.eventType) {
      case 'NOTIFICATION_CREATED':
      case 'NOTIFICATION_UPDATED':
        if (event.notification) {
          setRecentItems((prev) => mergeNotificationsById(prev, [event.notification]).slice(0, 20));
          setArrivalPulse((n) => n + 1);
          enqueueToast(event.notification);
        }
        refreshUnreadCount();
        break;
      case 'NOTIFICATION_READ':
        if (event.notificationId) {
          setRecentItems((prev) =>
            prev.map((i) =>
              i.id === event.notificationId
                ? { ...i, read: true, readAt: i.readAt || event.timestamp || new Date().toISOString() }
                : i
            )
          );
        }
        refreshUnreadCount();
        break;
      case 'ALL_NOTIFICATIONS_READ':
        setRecentItems((prev) =>
          prev.map((i) => (i.read ? i : { ...i, read: true, readAt: event.timestamp || new Date().toISOString() }))
        );
        setUnreadCount(event.unreadCount ?? 0);
        setUnreadByCategory({});
        break;
      case 'NOTIFICATION_DELETED':
        if (event.notificationId) {
          setRecentItems((prev) => prev.filter((i) => i.id !== event.notificationId));
        }
        refreshUnreadCount();
        break;
      case 'UNREAD_COUNT_UPDATED':
        refreshUnreadCount();
        break;
      default:
        break;
    }
  }, [enqueueToast, refreshUnreadCount]);

  const handleReconnect = useCallback(() => {
    refreshRecent();
    refreshUnreadCount();
  }, [refreshRecent, refreshUnreadCount]);

  useNotificationSocket({
    enabled: isAuthenticated,
    onEvent: handleWsEvent,
    onReconnect: handleReconnect,
  });

  // Initialize on login, wipe cleanly on logout
  useEffect(() => {
    if (!isAuthenticated) {
      loadedForUserRef.current = null;
      setRecentItems([]);
      setRecentLoaded(false);
      setRecentError('');
      setUnreadCount(0);
      setUnreadByCategory({});
      setPreferences(null);
      setPrefsError('');
      setToasts([]);
      setLastWsEvent(null);
      toastSeenIdsRef.current.clear();
      toastTimersRef.current.forEach(clearTimeout);
      toastTimersRef.current.clear();
      return;
    }

    const uid = user?.id || 'authenticated';
    if (loadedForUserRef.current !== uid) {
      loadedForUserRef.current = uid;
      refreshUnreadCount();
      loadPreferences();
    }
  }, [isAuthenticated, user?.id, refreshUnreadCount, loadPreferences]);

  useEffect(() => () => {
    toastTimersRef.current.forEach(clearTimeout);
    toastTimersRef.current.clear();
  }, []);

  const value = useMemo(() => ({
    recentItems,
    recentLoaded,
    recentError,
    unreadCount,
    unreadByCategory,
    arrivalPulse,
    toasts,
    preferences,
    prefsLoading,
    prefsError,
    lastWsEvent,
    refreshRecent,
    refreshUnreadCount,
    loadPreferences,
    updatePreferences,
    markAsRead,
    markAllAsRead,
    removeNotification,
    clearReadNotifications,
    dismissToast,
    pauseToastDismiss: clearToastTimer,
    resumeToastDismiss: (id) => scheduleToastDismiss(id, 2200),
  }), [
    recentItems,
    recentLoaded,
    recentError,
    unreadCount,
    unreadByCategory,
    arrivalPulse,
    toasts,
    preferences,
    prefsLoading,
    prefsError,
    lastWsEvent,
    refreshRecent,
    refreshUnreadCount,
    loadPreferences,
    updatePreferences,
    markAsRead,
    markAllAsRead,
    removeNotification,
    clearReadNotifications,
    dismissToast,
    clearToastTimer,
    scheduleToastDismiss,
  ]);

  return (
    <NotificationContext.Provider value={value}>
      {children}
    </NotificationContext.Provider>
  );
}

export function useNotificationContext() {
  const ctx = useContext(NotificationContext);
  if (!ctx) {
    throw new Error('useNotificationContext must be used inside NotificationProvider');
  }
  return ctx;
}
