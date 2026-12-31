import { SwapRequestCard } from './SwapRequestCard';

export function SwapRequestList({ swaps = [], busy, onAccept, onReject, onCancel }) {
  const pending = swaps.filter((s) => s.status === 'PENDING');
  if (pending.length === 0) return null;

  return (
    <section className="ts-section" aria-label="Pending swap requests">
      <h3 className="tk-group__head">
        <span>Swap requests</span>
        <span className="tk-group__count">{pending.length}</span>
      </h3>
      <div className="ts-list">
        {pending.map((s) => (
          <SwapRequestCard
            key={s.id}
            swap={s}
            busy={busy}
            onAccept={onAccept}
            onReject={onReject}
            onCancel={onCancel}
          />
        ))}
      </div>
    </section>
  );
}
