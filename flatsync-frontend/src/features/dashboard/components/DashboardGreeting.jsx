import { Calendar, MapPin } from 'lucide-react';

export function DashboardGreeting({ summary }) {
  if (!summary) return null;

  return (
    <div className="db-greeting">
      <h1 className="db-greeting__title">
        {summary.greeting}, {summary.firstName || 'there'}
      </h1>
      <div className="db-greeting__meta">
        {summary.formattedDate && (
          <span className="db-greeting__meta-item">
            <Calendar size={14} strokeWidth={1.85} aria-hidden="true" />
            <span>{summary.formattedDate}</span>
          </span>
        )}
        {summary.formattedDate && summary.locationLabel && (
          <span className="db-greeting__dot" aria-hidden="true">·</span>
        )}
        {summary.locationLabel && (
          <span className="db-greeting__meta-item">
            <MapPin size={14} strokeWidth={1.85} aria-hidden="true" />
            <span>{summary.locationLabel}</span>
          </span>
        )}
      </div>
    </div>
  );
}
