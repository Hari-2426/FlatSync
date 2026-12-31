import { CheckCircle2 } from 'lucide-react';
import { formatINR } from '../../expense/utils/expenseUtils';
import { MemberBalanceRow } from './MemberBalanceRow';

export function BalanceSummary({ balances }) {
  if (!balances) return null;
  const net = Number(balances.myNetBalance || 0);
  const headline = net > 0
    ? `You are owed ${formatINR(net)}`
    : net < 0
      ? `You owe ${formatINR(Math.abs(net))}`
      : "You're all settled.";

  return (
    <div className="bl-card">
      <div className="bl-hero">
        {net === 0 && <CheckCircle2 size={20} strokeWidth={2.2} className="bl-settled-icon" />}
        <div>
          <h2 className={`bl-hero__title ${net > 0 ? 'is-pos' : net < 0 ? 'is-neg' : 'is-zero'}`}>{headline}</h2>
          <p className="bl-hero__sub">
            {net === 0
              ? 'No outstanding payments at the moment.'
              : balances.zeroSumValid
                ? 'Calculated from immutable household ledger entries (zero-sum verified).'
                : 'Ledger balance summary.'}
          </p>
        </div>
      </div>

      <ul className="bl-list">
        {(balances.members || []).map((m) => (
          <MemberBalanceRow key={m.userId} member={m} />
        ))}
      </ul>
    </div>
  );
}
