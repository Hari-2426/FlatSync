import { motion } from 'framer-motion';

export function TaskCompletionChart({ report }) {
  const completed = Number(report?.completedTasks || 0);
  const pending = Math.max(0, Number(report?.pendingTasks || 0) - Number(report?.overdueTasks || 0));
  const overdue = Number(report?.overdueTasks || 0);
  const total = completed + pending + overdue;
  const pct = Number(report?.completionPercentage || 0);

  const r = 46;
  const c = 2 * Math.PI * r;
  const segDone = total > 0 ? (completed / total) * c : 0;
  const segOpen = total > 0 ? (pending / total) * c : 0;
  const segOver = total > 0 ? (overdue / total) * c : 0;

  return (
    <div className="ti-card">
      <h3 className="ti-card__title">Task status distribution</h3>
      <div className="ti-donut-wrap">
        <div className="ti-donut">
          <svg viewBox="0 0 116 116" width="124" height="124" aria-hidden="true">
            <circle cx="58" cy="58" r={r} fill="none" stroke="#E6E8EB" strokeWidth="11" />
            {segDone > 0 && (
              <motion.circle
                cx="58" cy="58" r={r} fill="none" stroke="#216A4B" strokeWidth="11"
                strokeDasharray={`${segDone} ${c}`}
                transform="rotate(-90 58 58)"
                initial={{ strokeDasharray: `0 ${c}` }}
                animate={{ strokeDasharray: `${segDone} ${c}` }}
                transition={{ duration: 0.45, ease: [0.22, 1, 0.36, 1] }}
              />
            )}
            {segOpen > 0 && (
              <circle
                cx="58" cy="58" r={r} fill="none" stroke="#A16207" strokeWidth="11"
                strokeDasharray={`${segOpen} ${c}`}
                strokeDashoffset={-segDone}
                transform="rotate(-90 58 58)"
              />
            )}
            {segOver > 0 && (
              <circle
                cx="58" cy="58" r={r} fill="none" stroke="#B4533C" strokeWidth="11"
                strokeDasharray={`${segOver} ${c}`}
                strokeDashoffset={-(segDone + segOpen)}
                transform="rotate(-90 58 58)"
              />
            )}
          </svg>
          <div className="ti-donut__center">
            <strong>{pct}%</strong>
            <span>done</span>
          </div>
        </div>

        <ul className="ti-legend">
          <li><span className="ti-swatch is-done" /> Completed <strong>{completed}</strong></li>
          <li><span className="ti-swatch is-open" /> Pending <strong>{pending}</strong></li>
          <li><span className="ti-swatch is-over" /> Overdue <strong>{overdue}</strong></li>
          {Number(report?.futureTasks || 0) > 0 && (
            <li className="ti-future-note">Upcoming (excluded): <strong>{report.futureTasks}</strong></li>
          )}
        </ul>
      </div>
    </div>
  );
}
