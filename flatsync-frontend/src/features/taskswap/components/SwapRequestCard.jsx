import { ArrowLeftRight } from 'lucide-react';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

export function SwapRequestCard({ swap, busy, onAccept, onReject, onCancel }) {
  const pending = swap.status === 'PENDING';
  const statusLabel = swap.status.charAt(0) + swap.status.slice(1).toLowerCase();

  return (
    <div className="ts-card">
      <div className="ts-card__top">
        <div className="ts-card__people">
          <FlatmateAvatar
            src={swap.incoming ? swap.requesterAvatarUrl : swap.recipientAvatarUrl}
            name={swap.incoming ? swap.requesterName : swap.recipientName}
            size={32}
          />
          <div>
            <p className="ts-card__headline">
              {swap.incoming ? (
                <><strong>{swap.requesterName}</strong> wants to swap with you</>
              ) : (
                <>Requested swap with <strong>{swap.recipientName}</strong></>
              )}
            </p>
            <p className="ts-card__pair">
              <span>{swap.offeredTaskTitle}</span>
              <ArrowLeftRight size={12} strokeWidth={2.2} aria-hidden="true" />
              <span>{swap.requestedTaskTitle}</span>
            </p>
          </div>
        </div>
        <span className={`ts-status is-${swap.status.toLowerCase()}`}>{statusLabel}</span>
      </div>

      {swap.message && <p className="ts-card__msg">“{swap.message}”</p>}

      {pending && (
        <div className="ts-card__actions">
          {swap.incoming ? (
            <>
              <button type="button" className="tk-btn-secondary-sm" disabled={busy} onClick={() => onReject?.(swap)}>Decline</button>
              <button type="button" className="tk-btn-primary-sm" disabled={busy} onClick={() => onAccept?.(swap)}>Accept swap</button>
            </>
          ) : (
            <button type="button" className="tk-btn-secondary-sm" disabled={busy} onClick={() => onCancel?.(swap)}>Cancel request</button>
          )}
        </div>
      )}
    </div>
  );
}
