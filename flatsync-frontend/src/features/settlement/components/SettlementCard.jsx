import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatINR } from '../../expense/utils/expenseUtils';

const STATUS_LABELS = {
  PENDING_CONFIRMATION: 'Pending confirmation',
  CONFIRMED: 'Confirmed',
  REJECTED: 'Rejected',
  CANCELLED: 'Cancelled',
};

export function SettlementCard({ settlement, busy, onRequestConfirm, onReject, onCancel }) {
  const peerName = settlement.incoming ? settlement.senderName : settlement.receiverName;
  const peerAvatar = settlement.incoming ? settlement.senderAvatarUrl : settlement.receiverAvatarUrl;
  const statusCls = settlement.status === 'CONFIRMED'
    ? 'is-ok'
    : settlement.status === 'PENDING_CONFIRMATION'
      ? 'is-pending'
      : 'is-muted';

  return (
    <div className="st-card">
      <div className="st-card__top">
        <div className="st-card__who">
          <FlatmateAvatar src={peerAvatar} name={peerName} size={34} />
          <div>
            <p className="st-card__title">
              {settlement.incoming ? (
                <><strong>{settlement.senderName}</strong> paid you</>
              ) : (
                <>You paid <strong>{settlement.receiverName}</strong></>
              )}
            </p>
            <p className="st-card__meta">
              {settlement.paymentMethod.replace(/_/g, ' ')} · {settlement.paymentDate}
            </p>
          </div>
        </div>
        <div className="st-card__right">
          <strong className="st-card__amt">{formatINR(settlement.amount)}</strong>
          <span className={`ex-pill ${statusCls}`}>{STATUS_LABELS[settlement.status] || settlement.status}</span>
        </div>
      </div>

      {settlement.note && <p className="st-card__note">“{settlement.note}”</p>}

      {(settlement.canConfirm || settlement.canReject || settlement.canCancel) && (
        <div className="st-card__actions">
          {settlement.canReject && (
            <button type="button" className="ex-btn-secondary-sm" disabled={busy} onClick={() => onReject?.(settlement)}>Reject</button>
          )}
          {settlement.canConfirm && (
            <button type="button" className="ex-btn-primary-sm" disabled={busy} onClick={() => onRequestConfirm?.(settlement)}>Confirm received</button>
          )}
          {settlement.canCancel && (
            <button type="button" className="ex-btn-secondary-sm" disabled={busy} onClick={() => onCancel?.(settlement)}>Cancel request</button>
          )}
        </div>
      )}
    </div>
  );
}
