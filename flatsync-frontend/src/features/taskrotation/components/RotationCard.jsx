import { Pause, Play, Square } from 'lucide-react';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { getTaskCategoryIcon } from '../../task/utils/taskIcons';
import { RotationTimeline } from './RotationTimeline';

export function RotationCard({
  schedule,
  isAdmin,
  expanded,
  onToggleExpand,
  onPause,
  onResume,
  onEnd,
}) {
  const Icon = getTaskCategoryIcon(schedule.category);
  const statusLower = String(schedule.status || 'ACTIVE').toLowerCase();
  const nextDate = schedule.nextOccurrenceAt
    ? new Date(schedule.nextOccurrenceAt).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' })
    : 'Ended';

  return (
    <div className="tr-card">
      <div className="tr-card__top">
        <span className="tk-item__cat" aria-hidden="true">
          <Icon size={17} strokeWidth={1.85} />
        </span>
        <div className="tr-card__info">
          <div className="tr-card__title-row">
            <h3 className="tr-card__title">{schedule.title}</h3>
            <span className={`tr-status is-${statusLower}`}>
              {schedule.status === 'ACTIVE' ? 'Active' : schedule.status === 'PAUSED' ? 'Paused' : 'Ended'}
            </span>
          </div>
          <p className="tr-card__freq">{schedule.frequencyLabel}</p>
        </div>
      </div>

      <div className="tr-card__meta-grid">
        <div>
          <span className="tr-meta-label">Current</span>
          <strong className="tr-meta-val">{schedule.currentAssigneeName || 'Unassigned'}</strong>
        </div>
        <div>
          <span className="tr-meta-label">Next</span>
          <strong className="tr-meta-val">{schedule.nextAssigneeName || 'Unassigned'}</strong>
        </div>
        <div>
          <span className="tr-meta-label">Next due</span>
          <strong className="tr-meta-val">{nextDate}</strong>
        </div>
      </div>

      {schedule.participants?.length > 0 && (
        <div className="tr-participants">
          {schedule.participants.map((p) => (
            <span key={p.membershipId} className="tr-part-chip" title={p.displayName}>
              <FlatmateAvatar src={p.avatarUrl} name={p.displayName} size={20} />
              <span>{p.displayName.split(' ')[0]}</span>
            </span>
          ))}
        </div>
      )}

      <div className="tr-card__actions">
        <button type="button" className="tk-btn-secondary-sm" onClick={onToggleExpand}>
          {expanded ? 'Hide schedule' : 'View rotation'}
        </button>

        {isAdmin && schedule.status === 'ACTIVE' && (
          <button type="button" className="tk-btn-secondary-sm" onClick={() => onPause?.(schedule)}>
            <Pause size={13} /> <span>Pause</span>
          </button>
        )}
        {isAdmin && schedule.status === 'PAUSED' && (
          <button type="button" className="tk-btn-secondary-sm" onClick={() => onResume?.(schedule)}>
            <Play size={13} /> <span>Resume</span>
          </button>
        )}
        {isAdmin && schedule.status !== 'ENDED' && (
          <button type="button" className="tk-btn-danger-outline-sm" onClick={() => onEnd?.(schedule)}>
            <Square size={12} /> <span>End</span>
          </button>
        )}
      </div>

      {expanded && (
        <div className="tr-card__timeline">
          <RotationTimeline occurrences={schedule.upcomingPreview || []} />
        </div>
      )}
    </div>
  );
}
