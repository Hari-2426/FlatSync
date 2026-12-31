import { formatINR } from '../utils/expenseUtils';

export function ExpenseSummary({ summary }) {
  if (!summary) return null;
  const net = Number(summary.myNetBalance || 0);
  const netLabel = net > 0 ? 'You are owed' : net < 0 ? 'You owe' : 'All settled';
  const netClass = net > 0 ? 'is-pos' : net < 0 ? 'is-neg' : 'is-zero';

  return (
    <section className="ex-summary" aria-label="Financial summary">
      <div className="ex-summary__item">
        <span className="ex-summary__label">{netLabel}</span>
        <strong className={`ex-summary__val ${netClass}`}>{formatINR(Math.abs(net))}</strong>
      </div>
      <span className="ex-summary__sep" aria-hidden="true" />
      <div className="ex-summary__item">
        <span className="ex-summary__label">Household spending this month</span>
        <strong className="ex-summary__val">{formatINR(summary.householdSpendingThisMonth || 0)}</strong>
      </div>
      <span className="ex-summary__sep" aria-hidden="true" />
      <div className="ex-summary__item">
        <span className="ex-summary__label">Your share this month</span>
        <strong className="ex-summary__val">{formatINR(summary.myShareThisMonth || 0)}</strong>
      </div>
    </section>
  );
}
