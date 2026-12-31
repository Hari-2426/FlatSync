import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { CheckCheck, Settings, Trash2 } from 'lucide-react';
import { notificationService } from '../services/notificationService';
import { useNotifications } from '../hooks/useNotifications';
import { groupNotificationsByDate, mergeNotificationsById } from '../utils/notificationGrouping';
import { resolveNotificationRoute } from '../utils/notificationNavigation';
import { NotificationTabs } from '../components/NotificationTabs';
import { NotificationList } from '../components/NotificationList';
import { NotificationEmptyState } from '../components/NotificationEmptyState';
import { NotificationSkeleton } from '../components/NotificationSkeleton';
import '../styles/notification.css';
import '../styles/notificationsPage.css';

const PAGE_TABS = [
  { id: 'ALL', label: 'All' },
  { id: 'UNREAD', label: 'Unread' },
  { id: 'MESSAGES', label: 'Messages' },
  { id: 'CONNECTIONS', label: 'Connections' },
  { id: 'PROPERTIES', label: 'Properties' },
  { id: 'ENQUIRIES', label: 'Enquiries' },
  { id: 'HOUSEHOLD', label: 'Household' },
  { id: 'TASKS', label: 'Tasks' },
  { id: 'EXPENSES', label: 'Expenses' },
  { id: 'SYSTEM', label: 'System' },
];

export function NotificationsPage() {
  const navigate = useNavigate();
  const {
    unreadCount,
    unreadByCategory,
    lastWsEvent,
    markAsRead,
    markAllAsRead,
    removeNotification,
    clearReadNotifications,
    refreshUnreadCount,
  } = useNotifications();

  const [activeTab, setActiveTab] = useState('ALL');
  const [items, setItems] = useState([]);
  const [cursor, setCursor] = useState(null);
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState('');
  const [confirmClearOpen, setConfirmClearOpen] = useState(false);
  const [clearing, setClearing] = useState(false);

  const loadFeed = useCallback(async ({ tab = activeTab, nextCursor = null, append = false } = {}) => {
    if (append) setLoadingMore(true);
    else setLoading(true);
    setError('');
    try {
      const res = await notificationService.list({
        category: tab,
        unreadOnly: tab === 'UNREAD',
        cursor: nextCursor,
        limit: 20,
      });
      const fetched = res?.items || [];
      setItems((prev) => (append ? mergeNotificationsById(prev, fetched) : fetched));
      setCursor(res?.nextCursor || null);
      setHasMore(Boolean(res?.hasMore));
    } catch {
      if (!append) setItems([]);
      setError('Unable to load notifications.');
    } finally {
      setLoading(false);
      setLoadingMore(false);
    }
  }, [activeTab]);

  useEffect(() => {
    loadFeed({ tab: activeTab, nextCursor: null, append: false });
  }, [activeTab, loadFeed]);

  // Synchronize live WebSocket events directly into the full feed page
  useEffect(() => {
    if (!lastWsEvent?.eventType) return;
    const { eventType, notification, notificationId } = lastWsEvent;

    if (eventType === 'NOTIFICATION_CREATED' || eventType === 'NOTIFICATION_UPDATED') {
      if (!notification) return;
      const matchesTab =
        activeTab === 'ALL'
        || activeTab === 'UNREAD'
        || activeTab === notification.category;
      if (matchesTab) {
        setItems((prev) => mergeNotificationsById(prev, [notification]));
      }
    } else if (eventType === 'NOTIFICATION_READ' && notificationId) {
      setItems((prev) => {
        if (activeTab === 'UNREAD') {
          return prev.filter((i) => i.id !== notificationId);
        }
        return prev.map((i) => (i.id === notificationId ? { ...i, read: true } : i));
      });
    } else if (eventType === 'ALL_NOTIFICATIONS_READ') {
      setItems((prev) =>
        activeTab === 'UNREAD'
          ? []
          : prev.map((i) => ({ ...i, read: true }))
      );
    } else if (eventType === 'NOTIFICATION_DELETED' && notificationId) {
      setItems((prev) => prev.filter((i) => i.id !== notificationId));
    }
  }, [lastWsEvent, activeTab]);

  const handleSelect = async (notif) => {
    if (!notif.read) {
      await markAsRead(notif.id);
      setItems((prev) =>
        activeTab === 'UNREAD'
          ? prev.filter((i) => i.id !== notif.id)
          : prev.map((i) => (i.id === notif.id ? { ...i, read: true } : i))
      );
    }
    navigate(resolveNotificationRoute(notif));
  };

  const handleMarkRead = async (id) => {
    await markAsRead(id);
    setItems((prev) =>
      activeTab === 'UNREAD'
        ? prev.filter((i) => i.id !== id)
        : prev.map((i) => (i.id === id ? { ...i, read: true } : i))
    );
  };

  const handleMarkAll = async () => {
    const ok = await markAllAsRead();
    if (ok) {
      setItems((prev) => (activeTab === 'UNREAD' ? [] : prev.map((i) => ({ ...i, read: true }))));
    }
  };

  const handleRemove = async (id) => {
    const ok = await removeNotification(id);
    if (ok) {
      setItems((prev) => prev.filter((i) => i.id !== id));
    }
  };

  const handleConfirmClearRead = async () => {
    setClearing(true);
    const res = await clearReadNotifications();
    setClearing(false);
    setConfirmClearOpen(false);
    if (res.ok) {
      setItems((prev) => prev.filter((i) => !i.read));
      refreshUnreadCount();
    }
  };

  const tabsWithCounts = useMemo(() => PAGE_TABS.map((t) => {
    if (t.id === 'UNREAD') return { ...t, count: unreadCount > 0 ? unreadCount : undefined };
    if (t.id !== 'ALL') {
      const c = Number(unreadByCategory?.[t.id] || 0);
      return { ...t, count: c > 0 ? c : undefined };
    }
    return t;
  }), [unreadCount, unreadByCategory]);

  const groups = useMemo(() => groupNotificationsByDate(items), [items]);
  const hasReadItems = useMemo(() => items.some((i) => i.read), [items]);

  return (
    <div className="nf-page">
      <header className="nf-page__header">
        <div>
          <h1 className="nf-page__title">Notifications</h1>
          <p className="nf-page__subtitle">
            Stay updated with your conversations, connections and property activity.
          </p>
        </div>

        <div className="nf-page__actions">
          {unreadCount > 0 && (
            <button type="button" className="nf-btn-secondary" onClick={handleMarkAll}>
              <CheckCheck size={15} strokeWidth={1.9} />
              <span>Mark all as read</span>
            </button>
          )}
          <button
            type="button"
            className="nf-btn-secondary"
            onClick={() => navigate('/settings#notifications-settings')}
          >
            <Settings size={15} strokeWidth={1.8} />
            <span>Notification settings</span>
          </button>
        </div>
      </header>

      <div className="nf-page__tabs-row">
        <NotificationTabs
          tabs={tabsWithCounts}
          activeId={activeTab}
          onChange={setActiveTab}
          layoutId="nf-page-tab"
        />
        {hasReadItems && (
          <button
            type="button"
            className="nf-clear-read-btn"
            onClick={() => setConfirmClearOpen(true)}
          >
            <Trash2 size={14} strokeWidth={1.8} />
            <span>Clear read notifications</span>
          </button>
        )}
      </div>

      <section className="nf-feed-card" aria-label="Notification feed">
        {loading ? (
          <NotificationSkeleton count={5} />
        ) : error ? (
          <div className="nf-error-box">
            <p>{error}</p>
            <button
              type="button"
              className="nf-retry-btn"
              onClick={() => loadFeed({ tab: activeTab, nextCursor: null, append: false })}
            >
              Retry
            </button>
          </div>
        ) : items.length === 0 ? (
          <NotificationEmptyState mode={activeTab === 'UNREAD' ? 'unread' : 'all'} />
        ) : (
          <div className="nf-groups">
            {groups.map((group) => (
              <div key={group.label} className="nf-group">
                <h2 className="nf-group__label">{group.label}</h2>
                <NotificationList
                  items={group.items}
                  onSelect={handleSelect}
                  onMarkRead={handleMarkRead}
                  onRemove={handleRemove}
                />
              </div>
            ))}
          </div>
        )}

        {hasMore && !loading && (
          <div className="nf-load-more">
            <button
              type="button"
              className="nf-btn-secondary"
              disabled={loadingMore}
              onClick={() => loadFeed({ tab: activeTab, nextCursor: cursor, append: true })}
            >
              {loadingMore ? 'Loading…' : 'Load more'}
            </button>
          </div>
        )}
      </section>

      {confirmClearOpen && (
        <div className="nf-modal-root" role="dialog" aria-modal="true" aria-labelledby="nf-clear-title">
          <div className="nf-modal-backdrop" onClick={() => !clearing && setConfirmClearOpen(false)} />
          <div className="nf-modal-card">
            <h3 id="nf-clear-title" className="nf-modal-title">Clear read notifications?</h3>
            <p className="nf-modal-desc">
              All read notifications will be removed from your activity feed. Unread notifications will stay.
            </p>
            <div className="nf-modal-foot">
              <button
                type="button"
                className="nf-btn-secondary"
                disabled={clearing}
                onClick={() => setConfirmClearOpen(false)}
              >
                Cancel
              </button>
              <button
                type="button"
                className="nf-btn-danger"
                disabled={clearing}
                onClick={handleConfirmClearRead}
              >
                {clearing ? 'Clearing…' : 'Clear read'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
