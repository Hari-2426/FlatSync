import { useCallback, useEffect, useState } from 'react';
import { Activity, Home, ScrollText, Shield, UserMinus, UserPlus } from 'lucide-react';
import { householdService } from '../services/householdService';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatRelativeTime } from '../../notification/utils/notificationFormatter';

function iconFor(type) {
  switch (type) {
    case 'MEMBER_JOINED': return UserPlus;
    case 'MEMBER_LEFT':
    case 'MEMBER_REMOVED': return UserMinus;
    case 'RULES_UPDATED': return ScrollText;
    case 'ADMIN_TRANSFER_REQUESTED':
    case 'ADMIN_TRANSFERRED': return Shield;
    case 'HOUSEHOLD_CREATED':
    case 'LISTING_LINKED':
    case 'LISTING_UNLINKED': return Home;
    default: return Activity;
  }
}

export function HouseholdActivityFeed({ householdId, limit = 20, compact = false }) {
  const [items, setItems] = useState([]);
  const [cursor, setCursor] = useState(null);
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async (nextCursor = null, append = false) => {
    if (!householdId) return;
    if (!append) setLoading(true);
    try {
      const res = await householdService.getActivity(householdId, { cursor: nextCursor, limit });
      setItems((prev) => (append ? [...prev, ...(res?.items || [])] : (res?.items || [])));
      setCursor(res?.nextCursor || null);
      setHasMore(Boolean(res?.hasMore));
    } catch {
      if (!append) setItems([]);
    } finally {
      setLoading(false);
    }
  }, [householdId, limit]);

  useEffect(() => {
    load(null, false);
  }, [load]);

  if (loading) {
    return <p className="hh-muted">Loading activity…</p>;
  }
  if (items.length === 0) {
    return <p className="hh-muted">No activity recorded yet.</p>;
  }

  return (
    <div className="hh-activity">
      <ul className="hh-activity__list">
        {items.map((a) => {
          const Icon = iconFor(a.activityType);
          return (
            <li key={a.id} className="hh-activity__item">
              {a.actorAvatarUrl || a.actorName ? (
                <FlatmateAvatar src={a.actorAvatarUrl} name={a.actorName || 'Member'} size={28} />
              ) : (
                <span className="hh-activity__icon" aria-hidden="true">
                  <Icon size={14} strokeWidth={1.9} />
                </span>
              )}
              <span className="hh-activity__desc">{a.description}</span>
              <span className="hh-activity__time">{formatRelativeTime(a.createdAt)}</span>
            </li>
          );
        })}
      </ul>
      {!compact && hasMore && (
        <button type="button" className="hh-btn-secondary-sm" onClick={() => load(cursor, true)} style={{ alignSelf: 'center', marginTop: 12 }}>
          Load more
        </button>
      )}
    </div>
  );
}
