import { motion } from 'framer-motion';

export function TaskSummary({ summary }) {
  if (!summary) return null;
  const pending = Number(summary.todayPending || 0);
  const completed = Number(summary.todayCompleted || 0);
  const overdue = Number(summary.overdueCount || 0);
  const pct = Number(summary.todayCompletionPct || 0);

  return (
    <div className="tk-summary" aria-label="Today's task summary">
      <div className="tk-summary__row">
        <span className="tk-summary__title">Today</span>
        <span className="tk-summary__meta">
          <span>{pending} pending</span>
          <span aria-hidden="true">·</span>
          <span>{completed} completed</span>
          {overdue > 0 && (
            <>
              <span aria-hidden="true">·</span>
              <span className="tk-summary__overdue">{overdue} overdue</span>
            </>
          )}
        </span>
      </div>
      <div className="tk-summary__track" aria-hidden="true">
        <motion.div
          className="tk-summary__fill"
          initial={{ width: 0 }}
          animate={{ width: `${Math.max(0, Math.min(100, pct))}%` }}
          transition={{ duration: 0.35, ease: [0.22, 1, 0.36, 1] }}
        />
      </div>
    </div>
  );
}
