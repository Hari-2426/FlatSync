import { useEffect, useMemo, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { ArrowRight, X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { useNotifications } from '../hooks/useNotifications';
import { resolveNotificationRoute } from '../utils/notificationNavigation';
import { NotificationTabs } from './NotificationTabs';
import { NotificationList } from './NotificationList';
import { NotificationEmptyState } from './NotificationEmptyState';
import { NotificationSkeleton } from './NotificationSkeleton';

function useIsMobileViewport() {
  const [isMobile, setIsMobile] = useState(() =>
    typeof window !== 'undefined' ? window.innerWidth <= 640 : false
  );
  useEffect(() => {
    const mq = window.matchMedia('(max-width: 640px)');
    const onChange = (e) => setIsMobile(e.matches);
    setIsMobile(mq.matches);
    mq.addEventListener('change', onChange);
    return () => mq.removeEventListener('change', onChange);
  }, []);
  return isMobile;
}

export function NotificationDropdown({ isOpen, onClose, triggerRef }) {
  const navigate = useNavigate();
  const isMobile = useIsMobileViewport();
  const panelRef = useRef(null);
  const [activeTab, setActiveTab] = useState('ALL');
  const touchStartYRef = useRef(null);

  const {
    recentItems,
    recentLoaded,
    recentError,
    unreadCount,
    refreshRecent,
    markAsRead,
    markAllAsRead,
    removeNotification,
  } = useNotifications();

  useScrollLock(isOpen && isMobile);

  useEffect(() => {
    if (isOpen) {
      refreshRecent();
    }
  }, [isOpen, refreshRecent]);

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
      if (isMobile) return;
      if (
        panelRef.current
        && !panelRef.current.contains(e.target)
        && (!triggerRef?.current || !triggerRef.current.contains(e.target))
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
  }, [isOpen, isMobile, onClose, triggerRef]);

  const visibleItems = useMemo(() => {
    const filtered = activeTab === 'UNREAD'
      ? recentItems.filter((n) => !n.read)
      : recentItems;
    return filtered.slice(0, 6);
  }, [recentItems, activeTab]);

  const tabs = useMemo(() => [
    { id: 'ALL', label: 'All' },
    { id: 'UNREAD', label: 'Unread', count: unreadCount > 0 ? unreadCount : undefined },
  ], [unreadCount]);

  const handleSelect = async (notif) => {
    onClose();
    if (!notif.read) {
      markAsRead(notif.id);
    }
    navigate(resolveNotificationRoute(notif));
  };

  const handleViewAll = () => {
    onClose();
    navigate('/notifications');
  };

  const innerContent = (
    <>
      <div className="nf-dd__head">
        <h3 className="nf-dd__title">Notifications</h3>
        <div className="nf-dd__head-actions">
          {unreadCount > 0 && (
            <button type="button" className="nf-dd__mark-all" onClick={markAllAsRead}>
              Mark all as read
            </button>
          )}
          {isMobile && (
            <button
              type="button"
              className="nf-dd__close"
              aria-label="Close notifications"
              onClick={onClose}
            >
              <X size={18} />
            </button>
          )}
        </div>
      </div>

      <div className="nf-dd__tabs-wrap">
        <NotificationTabs
          tabs={tabs}
          activeId={activeTab}
          onChange={setActiveTab}
          layoutId={isMobile ? 'nf-sheet-tab' : 'nf-dd-tab'}
          compact
        />
      </div>

      <div className="nf-dd__body">
        {!recentLoaded ? (
          <NotificationSkeleton count={4} compact />
        ) : recentError ? (
          <div className="nf-error-box">
            <p>{recentError}</p>
            <button type="button" className="nf-retry-btn" onClick={refreshRecent}>
              Retry
            </button>
          </div>
        ) : visibleItems.length === 0 ? (
          <NotificationEmptyState mode={activeTab === 'UNREAD' ? 'unread' : 'all'} compact />
        ) : (
          <NotificationList
            items={visibleItems}
            compact
            onSelect={handleSelect}
            onMarkRead={markAsRead}
            onRemove={removeNotification}
          />
        )}
      </div>

      <div className="nf-dd__foot">
        <button type="button" className="nf-dd__view-all" onClick={handleViewAll}>
          <span>View all notifications</span>
          <ArrowRight size={14} strokeWidth={2} />
        </button>
      </div>
    </>
  );

  // Render mobile bottom sheet through portal to escape navbar backdrop-filter containment
  if (isMobile) {
    return createPortal(
      <AnimatePresence>
        {isOpen && (
          <div className="nf-sheet-root" role="dialog" aria-modal="true" aria-label="Notifications">
            <motion.div
              className="nf-sheet-backdrop"
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              transition={{ duration: 0.2 }}
              onClick={onClose}
            />
            <motion.div
              ref={panelRef}
              className="nf-sheet"
              initial={{ y: '100%' }}
              animate={{ y: 0 }}
              exit={{ y: '100%' }}
              transition={{ duration: 0.24, ease: [0.22, 1, 0.36, 1] }}
              onTouchStart={(e) => {
                touchStartYRef.current = e.touches[0]?.clientY ?? null;
              }}
              onTouchEnd={(e) => {
                const endY = e.changedTouches[0]?.clientY ?? null;
                if (touchStartYRef.current != null && endY != null && endY - touchStartYRef.current > 70) {
                  onClose();
                }
                touchStartYRef.current = null;
              }}
            >
              <div className="nf-sheet__handle" aria-hidden="true" />
              {innerContent}
            </motion.div>
          </div>
        )}
      </AnimatePresence>,
      document.body
    );
  }

  return (
    <AnimatePresence>
      {isOpen && (
        <motion.div
          ref={panelRef}
          className="nf-dd"
          role="dialog"
          aria-label="Notifications"
          initial={{ opacity: 0, y: 8, scale: 0.98 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          exit={{ opacity: 0, y: 6, scale: 0.98 }}
          transition={{ duration: 0.2, ease: [0.22, 1, 0.36, 1] }}
          style={{ transformOrigin: 'top right' }}
        >
          {innerContent}
        </motion.div>
      )}
    </AnimatePresence>
  );
}
