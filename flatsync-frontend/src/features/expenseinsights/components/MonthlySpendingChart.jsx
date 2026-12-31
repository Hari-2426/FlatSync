import { motion } from 'framer-motion';
import { formatINR } from '../../expense/utils/expenseUtils';

export function MonthlySpendingChart({ monthly = [] }) {
  const maxVal = Math.max(1, ...monthly.map((m) => Number(m.amount || 0)));

  return (
    <div className="ei-card">
      <h3 className="ei-card__title">Monthly expenditure trend</h3>
      {monthly.length === 0 ? (
        <p className="ex-muted">No monthly trend data available yet.</p>
      ) : (
        <div className="ei-bars" role="img" aria-label="Monthly spending bar chart">
          {monthly.map((m) => {
            const pct = Math.max(2, Math.round((Number(m.amount || 0) / maxVal) * 100));
            return (
              <div key={m.month} className="ei-bar-col" title={`${m.label}: ${formatINR(m.amount)}`}>
                <span className="ei-bar-val">{Number(m.amount) > 0 ? formatINR(m.amount) : '—'}</span>
                <div className="ei-bar-track">
                  <motion.div
                    className="ei-bar-fill"
                    initial={{ height: 0 }}
                    animate={{ height: `${Number(m.amount) > 0 ? pct : 0}%` }}
                    transition={{ duration: 0.35, ease: [0.22, 1, 0.36, 1] }}
                  />
                </div>
                <span className="ei-bar-label">{m.label}</span>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
