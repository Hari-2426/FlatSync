import { motion } from 'framer-motion';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

export function MemberContributionChart({ members = [] }) {
  return (
    <div className="ti-card">
      <h3 className="ti-card__title">Member activity</h3>
      <p className="ti-card__sub">Task counts are activity summaries — different chores can take different amounts of effort.</p>

      {members.length === 0 ? (
        <p className="tk-muted">No task activity recorded for this period yet.</p>
      ) : (
        <ul className="ti-bars">
          {members.map((m) => {
            const pct = m.assignedTotal > 0 ? Math.min(100, Math.round((m.completedCount / m.assignedTotal) * 100)) : 0;
            return (
              <li key={m.userId} className="ti-bar-row">
                <div className="ti-bar-row__top">
                  <span className="ti-bar-row__who">
                    <FlatmateAvatar src={m.avatarUrl} name={m.displayName} size={24} />
                    <strong>{m.displayName}{!m.activeMember ? ' (Former)' : ''}</strong>
                  </span>
                  <span className="ti-bar-row__val">{m.completedCount} of {m.assignedTotal} completed</span>
                </div>
                <div className="ti-bar-track" aria-hidden="true">
                  <motion.div
                    className="ti-bar-fill"
                    initial={{ width: 0 }}
                    animate={{ width: `${pct}%` }}
                    transition={{ duration: 0.38, ease: [0.22, 1, 0.36, 1] }}
                  />
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}
