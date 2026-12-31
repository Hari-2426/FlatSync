import { SettlementCard } from './SettlementCard';

export function SettlementHistory({ items = [], busy, onRequestConfirm, onReject, onCancel }) {
  if (items.length === 0) {
    return (
      <div className="ex-empty-box">
        <p className="ex-empty-box__title">No settlements here yet</p>
        <p className="ex-empty-box__desc">When you record or confirm payments with flatmates, they will appear here.</p>
      </div>
    );
  }
  return (
    <div className="st-list">
      {items.map((s) => (
        <SettlementCard
          key={s.id}
          settlement={s}
          busy={busy}
          onRequestConfirm={onRequestConfirm}
          onReject={onReject}
          onCancel={onCancel}
        />
      ))}
    </div>
  );
}
