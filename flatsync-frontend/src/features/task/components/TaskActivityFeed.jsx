import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatRelativeTime } from '../../notification/utils/notificationFormatter';

export function TaskActivityFeed({ activities = [] }) {
  if (!activities || activities.length === 0) {
    return <p className="tk-muted">No activity recorded yet.</p>;
  }
  return (
    <ul className="tk-activity">
      {activities.map((a) => (
        <li key={a.id} className="tk-activity__item">
          <FlatmateAvatar src={a.actorAvatarUrl} name={a.actorName || 'System'} size={24} />
          <span className="tk-activity__desc">{a.description}</span>
          <span className="tk-activity__time">{formatRelativeTime(a.createdAt)}</span>
        </li>
      ))}
    </ul>
  );
}
