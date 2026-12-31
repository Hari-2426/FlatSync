export function NotificationSkeleton({ count = 4, compact = false }) {
  return (
    <div className={`nf-skeleton-list ${compact ? 'is-compact' : ''}`} aria-busy="true" aria-label="Loading notifications">
      {Array.from({ length: count }).map((_, i) => (
        <div key={i} className="nf-skeleton-row">
          <span className="nf-skel nf-skel--avatar" />
          <div className="nf-skeleton-lines">
            <span className="nf-skel nf-skel--title" />
            <span className="nf-skel nf-skel--body" />
            <span className="nf-skel nf-skel--meta" />
          </div>
        </div>
      ))}
    </div>
  );
}
