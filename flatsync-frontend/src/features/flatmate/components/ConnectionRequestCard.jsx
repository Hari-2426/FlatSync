import { CheckCircle2, MapPin } from 'lucide-react';
import { formatRelativeTime } from '../../dashboard/utils/greetingUtils';
import { formatIntentLabel, formatOccupationLabel } from '../utils/flatmateFormatters';
import { FlatmateAvatar } from './FlatmateAvatar';

export function ConnectionRequestCard({
  item,
  mode = 'received', // 'received' | 'sent' | 'connected'
  onOpenProfile,
  onAccept,
  onDecline,
  onCancel,
  onRemove,
  busy = false,
}) {
  const locationText = [item.primaryLocality, item.city].filter(Boolean).join(', ');
  const timestamp = formatRelativeTime(mode === 'connected' ? item.respondedAt || item.createdAt : item.createdAt);

  return (
    <div className="fm-req-card">
      <div
        className="fm-req-card__main"
        role="link"
        tabIndex={0}
        onClick={() => item.profileId && onOpenProfile?.(item.profileId)}
        onKeyDown={(e) => {
          if (item.profileId && (e.key === 'Enter' || e.key === ' ')) {
            e.preventDefault();
            onOpenProfile?.(item.profileId);
          }
        }}
      >
        <FlatmateAvatar src={item.avatarUrl} name={item.displayName} size={56} />
        <div className="fm-req-card__info">
          <div className="fm-card__name-row">
            <strong className="fm-req-card__name">{item.displayName}</strong>
            {item.emailVerified && (
              <span title="Email verified" aria-label="Email verified" className="fm-verified-icon">
                <CheckCircle2 size={14} strokeWidth={2.2} />
              </span>
            )}
            {item.intent && <span className="fm-intent-badge">{formatIntentLabel(item.intent)}</span>}
          </div>
          <p className="fm-req-card__meta">
            {formatOccupationLabel(item.occupation)}
            {locationText && (
              <>
                {item.occupation ? ' · ' : ''}
                <MapPin size={12} style={{ display: 'inline', verticalAlign: '-1px' }} /> {locationText}
              </>
            )}
          </p>
          <p className="fm-req-card__sub">
            {item.compatibilityScore != null && item.comparedFactors >= 3
              ? `${item.compatibilityScore}% match · `
              : ''}
            {mode === 'connected' ? `Connected ${timestamp}` : timestamp}
          </p>
        </div>
      </div>

      <div className="fm-req-card__actions">
        {mode === 'received' && (
          <>
            <button type="button" className="fm-btn-primary-sm" disabled={busy} onClick={() => onAccept?.(item)}>
              Accept
            </button>
            <button type="button" className="fm-btn-outline-sm" disabled={busy} onClick={() => onDecline?.(item)}>
              Decline
            </button>
          </>
        )}
        {mode === 'sent' && (
          <button type="button" className="fm-btn-outline-sm" disabled={busy} onClick={() => onCancel?.(item)}>
            Cancel request
          </button>
        )}
        {mode === 'connected' && (
          <>
            {item.profileId && (
              <button type="button" className="fm-btn-outline-sm" onClick={() => onOpenProfile?.(item.profileId)}>
                View profile
              </button>
            )}
            <button type="button" className="fm-btn-outline-sm fm-btn-outline-sm--danger" disabled={busy} onClick={() => onRemove?.(item)}>
              Remove
            </button>
          </>
        )}
      </div>
    </div>
  );
}
