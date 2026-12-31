import { motion } from 'framer-motion';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

export function RotationTimeline({ occurrences = [] }) {
  if (!occurrences || occurrences.length === 0) {
    return <p className="tk-muted">No upcoming occurrences scheduled.</p>;
  }
  return (
    <ol className="tr-timeline">
      {occurrences.map((occ, idx) => {
        const dt = occ.occurrenceAt ? new Date(occ.occurrenceAt) : null;
        const label = dt
          ? dt.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' })
          : '';
        return (
          <motion.li
            key={`${occ.sequenceIndex}-${occ.occurrenceAt}`}
            className="tr-timeline__item"
            initial={{ opacity: 0, x: -6 }}
            animate={{ opacity: 1, x: 0 }}
            transition={{ duration: 0.2, delay: Math.min(idx * 0.05, 0.25) }}
          >
            <span className={`tr-timeline__dot ${idx === 0 ? 'is-next' : ''}`} aria-hidden="true" />
            <span className="tr-timeline__date">{label}</span>
            <span className="tr-timeline__sep" aria-hidden="true">—</span>
            <span className="tr-timeline__who">
              <FlatmateAvatar src={occ.assigneeAvatarUrl} name={occ.assigneeName || 'Unassigned'} size={22} />
              <span>{occ.assigneeName || 'Unassigned'}</span>
            </span>
          </motion.li>
        );
      })}
    </ol>
  );
}
