import { motion } from 'framer-motion';

export function NotificationTabs({ tabs, activeId, onChange, layoutId = 'nf-tab-underline', compact = false }) {
  return (
    <div
      className={`nf-tabs ${compact ? 'is-compact' : ''}`}
      role="tablist"
      aria-label="Notification filters"
    >
      {tabs.map((tab) => {
        const isActive = tab.id === activeId;
        return (
          <button
            key={tab.id}
            type="button"
            role="tab"
            aria-selected={isActive}
            className={`nf-tab ${isActive ? 'is-active' : ''}`}
            onClick={() => onChange(tab.id)}
          >
            <span>{tab.label}</span>
            {typeof tab.count === 'number' && tab.count > 0 && (
              <span className="nf-tab__count">{tab.count > 99 ? '99+' : tab.count}</span>
            )}
            {isActive && (
              <motion.span
                className="nf-tab__indicator"
                layoutId={layoutId}
                transition={{ type: 'spring', stiffness: 460, damping: 36 }}
              />
            )}
          </button>
        );
      })}
    </div>
  );
}
