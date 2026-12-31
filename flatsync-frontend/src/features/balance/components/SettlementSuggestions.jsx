import { ArrowRight } from 'lucide-react';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatINR } from '../../expense/utils/expenseUtils';

export function SettlementSuggestions({ suggestions = [], currentUserId, onSettle }) {
  if (!suggestions.length) return null;

  return (
    <div className="bl-card">
      <h3 className="bl-card__title">Suggested settlements</h3>
      <ul className="bl-sugg-list">
        {suggestions.map((s) => {
          const iOwe = s.fromUserId === currentUserId;
          return (
            <li key={`${s.fromUserId}-${s.toUserId}`} className="bl-sugg-row">
              <div className="bl-sugg-who">
                <FlatmateAvatar src={s.fromAvatarUrl} name={s.fromUserName} size={28} />
                <span className="bl-sugg-text">
                  <strong>{iOwe ? 'You' : s.fromUserName}</strong>
                  <ArrowRight size={13} strokeWidth={2.2} aria-hidden="true" />
                  <strong>{s.toUserId === currentUserId ? 'You' : s.toUserName}</strong>
                </span>
                <FlatmateAvatar src={s.toAvatarUrl} name={s.toUserName} size={28} />
              </div>

              <div className="bl-sugg-right">
                <div className="bl-sugg-amt">
                  <strong>{formatINR(s.amount)}</strong>
                  {Number(s.pendingReservedAmount || 0) > 0 && (
                    <span>{formatINR(s.pendingReservedAmount)} pending</span>
                  )}
                </div>
                {iOwe && Number(s.remainingAmount ?? s.amount) > 0 && (
                  <button type="button" className="ex-btn-primary-sm" onClick={() => onSettle?.(s)}>
                    Settle up
                  </button>
                )}
              </div>
            </li>
          );
        })}
      </ul>
    </div>
  );
}
