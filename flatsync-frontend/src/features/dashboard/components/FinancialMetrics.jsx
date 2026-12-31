import { ArrowDown, ArrowUp, Minus } from 'lucide-react';
import { formatINR, formatSignedPercent } from '../utils/dashboardFormatters';

export function FinancialMetrics({ data }) {
  if (!data) return null;

  const balanceState = data.balanceState || 'SETTLED';
  const netLabel = balanceState === 'OWED'
    ? 'You are owed'
    : balanceState === 'OWES'
      ? 'You owe'
      : "You're all settled.";

  const balanceClass = balanceState === 'OWED'
    ? 'is-owed'
    : balanceState === 'OWES'
      ? 'is-owes'
      : 'is-settled';

  const balanceValue = balanceState === 'SETTLED'
    ? '₹0'
    : formatINR(data.netBalance);

  const changeInfo = data.comparisonAvailable && data.changePercent !== null && data.changePercent !== undefined
    ? formatSignedPercent(data.changePercent)
    : null;

  return (
    <div className="db-fin-metrics">
      <div className="db-fin-metric">
        <p className="db-fin-metric__label">{netLabel}</p>
        <p className={`db-fin-metric__value ${balanceClass}`}>{balanceValue}</p>
        {(Number(data.pendingSent) > 0 || Number(data.pendingReceived) > 0) && (
          <p className="db-fin-metric__hint">
            {Number(data.pendingReceived) > 0
              ? `${formatINR(data.pendingReceived)} awaiting confirmation`
              : `${formatINR(data.pendingSent)} pending confirmation`}
          </p>
        )}
      </div>

      <div className="db-fin-metric">
        <p className="db-fin-metric__label">Your spending this month</p>
        <p className="db-fin-metric__value">{formatINR(data.mySpendingThisMonth)}</p>
        <p className="db-fin-metric__hint">Based on your allocated shares</p>
      </div>

      <div className="db-fin-metric">
        <p className="db-fin-metric__label">{data.comparisonLabel || 'Compared with last month'}</p>
        {changeInfo ? (
          <p className="db-fin-metric__value">
            <span className={`db-fin-trend ${changeInfo.direction === 'down' ? 'is-down' : changeInfo.direction === 'up' ? 'is-up' : ''}`}>
              {changeInfo.direction === 'down' && <ArrowDown size={18} strokeWidth={2.2} aria-hidden="true" />}
              {changeInfo.direction === 'up' && <ArrowUp size={18} strokeWidth={2.2} aria-hidden="true" />}
              {changeInfo.direction === 'flat' && <Minus size={18} strokeWidth={2.2} aria-hidden="true" />}
              <span>{changeInfo.text}</span>
            </span>
          </p>
        ) : (
          <p className="db-fin-metric__value is-neutral-sm">
            {data.comparisonMessage || 'No previous spending to compare.'}
          </p>
        )}
        {data.mtdComparison && changeInfo && (
          <p className="db-fin-metric__hint">
            {formatINR(data.scopeSpendingThisMonth)} vs {formatINR(data.previousPeriodSpending)}
          </p>
        )}
      </div>
    </div>
  );
}
