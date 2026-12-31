import { BellOff, CheckCircle2 } from 'lucide-react';

export function NotificationEmptyState({ mode = 'all', compact = false }) {
  const isUnread = mode === 'unread';
  const Icon = isUnread ? CheckCircle2 : BellOff;

  return (
    <div className={`nf-empty ${compact ? 'is-compact' : ''}`}>
      <span className="nf-empty__icon" aria-hidden="true">
        <Icon size={compact ? 18 : 22} strokeWidth={1.7} />
      </span>
      <p className="nf-empty__title">
        {isUnread ? 'No unread notifications.' : "You're all caught up."}
      </p>
      {!isUnread && (
        <p className="nf-empty__desc">
          Your messages, connections and property updates will appear here.
        </p>
      )}
    </div>
  );
}
