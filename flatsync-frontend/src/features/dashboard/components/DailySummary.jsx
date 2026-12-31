import { motion } from 'framer-motion';
import { RotateCcw } from 'lucide-react';
import { DashboardGreeting } from './DashboardGreeting';

export function DailySummary({ summary, loading, error, onRetry }) {
  if (error && !summary) {
    return (
      <section className="db-section" aria-label="Personalised daily summary">
        <div className="db-error-box" role="alert">
          <span>{error}</span>
          <button type="button" className="db-error-box__retry" onClick={onRetry}>
            <RotateCcw size={14} /> <span>Retry</span>
          </button>
        </div>
      </section>
    );
  }

  if (loading && !summary) {
    return (
      <section className="db-section" aria-label="Loading daily summary">
        <div className="db-skel" style={{ width: 250, height: 34, marginBottom: 10 }} />
        <div className="db-skel" style={{ width: 210, height: 16, marginBottom: 12 }} />
        <div className="db-skel" style={{ width: '55%', maxWidth: 400, height: 18 }} />
      </section>
    );
  }

  if (!summary) return null;

  return (
    <motion.section
      className="db-section"
      aria-label="Personalised daily summary"
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
    >
      <DashboardGreeting summary={summary} />
      {summary.summaryText && (
        <p className="db-greeting__summary">{summary.summaryText}</p>
      )}
    </motion.section>
  );
}
