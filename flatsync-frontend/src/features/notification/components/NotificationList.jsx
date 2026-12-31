import { AnimatePresence } from 'framer-motion';
import { NotificationItem } from './NotificationItem';

export function NotificationList({
  items = [],
  compact = false,
  onSelect,
  onMarkRead,
  onRemove,
}) {
  return (
    <div className={`nf-list ${compact ? 'is-compact' : ''}`} role="list">
      <AnimatePresence initial={false}>
        {items.map((item) => (
          <NotificationItem
            key={item.id}
            notification={item}
            compact={compact}
            onSelect={onSelect}
            onMarkRead={onMarkRead}
            onRemove={onRemove}
          />
        ))}
      </AnimatePresence>
    </div>
  );
}
