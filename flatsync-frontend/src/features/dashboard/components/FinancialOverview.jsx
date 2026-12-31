import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { ArrowRight, RotateCcw } from 'lucide-react';
import { FinancialMetrics } from './FinancialMetrics';
import { SpendingRangeSelector } from './SpendingRangeSelector';
import { SpendingTrendChart } from './SpendingTrendChart';
import { formatINR } from '../utils/dashboardFormatters';

export function FinancialOverview({
  data,
  months,
  scope,
  loading,
  switching,
  error,
  onChangeMonths,
  onChangeScope,
  onRetry,
}) {
  // Conditional visibility: hide completely when user has no active household & no former balance obligations
  if (!loading && !error && data && !data.available) {
    return null;
  }

  return (
    <motion.section
      className="db-section"
      aria-labelledby="db-financial-heading"
      initial={{ opacity: 0, y: 10 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, amount: 0.12 }}
      transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
    >
      <div className="db-section__head">
        <h2 id="db-financial-heading" className="db-section__title">Financial overview</h2>
        <Link to="/expenses" className="db-section__link">
          <span>View expenses</span>
          <ArrowRight size={14} strokeWidth={2} />
        </Link>
      </div>

      {error ? (
        <div className="db-error-box" role="alert">
          <span>{error}</span>
          <button type="button" className="db-error-box__retry" onClick={onRetry}>
            <RotateCcw size={14} /> <span>Retry</span>
          </button>
        </div>
      ) : loading && !data ? (
        <div className="db-skel-surface">
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, minmax(0, 1fr))', gap: 20, marginBottom: 22 }}>
            {[0, 1, 2].map((i) => (
              <div key={i}>
                <div className="db-skel" style={{ width: 120, height: 13, marginBottom: 8 }} />
                <div className="db-skel" style={{ width: 105, height: 26 }} />
              </div>
            ))}
          </div>
          <div className="db-skel" style={{ width: '100%', height: 240, borderRadius: 12 }} />
        </div>
      ) : data?.restrictedFormerMember ? (
        /* Case 6 — Former member restricted access: balance ONLY, no household-wide spend */
        <div className="db-fin-surface">
          <div className="db-fin-restricted">
            <div>
              <p className="db-fin-metric__label">
                {data.balanceState === 'OWED' ? 'Receivable from previous household' : 'Payable to previous household'}
              </p>
              <p className={`db-fin-metric__value ${data.balanceState === 'OWED' ? 'is-owed' : 'is-owes'}`}>
                {formatINR(data.netBalance)}
              </p>
              <p className="db-fin-metric__hint">
                Access is limited to resolving your remaining balance.
              </p>
            </div>
            <Link to="/expenses" className="db-btn-primary" style={{ textDecoration: 'none' }}>
              Review balance
            </Link>
          </div>
        </div>
      ) : (
        <div className="db-fin-surface">
          <FinancialMetrics data={data} />
          <div className="db-fin-chart-wrap">
            <SpendingRangeSelector
              months={months}
              scope={scope}
              disabled={switching}
              onChangeMonths={onChangeMonths}
              onChangeScope={onChangeScope}
            />
            <SpendingTrendChart
              monthly={data?.monthly || []}
              scope={data?.scope || scope}
              hasAnySpending={Boolean(data?.hasAnySpending)}
              loading={switching}
            />
          </div>
        </div>
      )}
    </motion.section>
  );
}
