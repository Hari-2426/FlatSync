import { CheckCircle2 } from 'lucide-react';

export function AttentionEmptyState() {
  return (
    <div className="db-att-empty" role="status">
      <span className="db-att-empty__icon" aria-hidden="true">
        <CheckCircle2 size={18} strokeWidth={2} />
      </span>
      <div>
        <p className="db-att-empty__title">You&apos;re all caught up.</p>
        <p className="db-att-empty__sub">Nothing requires your attention right now.</p>
      </div>
    </div>
  );
}
