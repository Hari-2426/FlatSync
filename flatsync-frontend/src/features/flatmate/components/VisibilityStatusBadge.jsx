import { Eye, EyeOff } from 'lucide-react';

export function VisibilityStatusBadge({ isVisible = false, isLoading = false, className = '' }) {
  if (isLoading) {
    return (
      <span
        className={`fm-vis-badge fm-vis-badge--loading ${className}`.trim()}
        aria-label="Loading visibility status"
      >
        <span className="fm-skel fm-skel--vis-badge" />
      </span>
    );
  }

  return (
    <span
      className={`fm-vis-badge ${isVisible ? 'is-visible' : 'is-hidden'} ${className}`.trim()}
      aria-label={`Discovery visibility: ${isVisible ? 'Visible' : 'Hidden'}`}
    >
      {isVisible ? (
        <>
          <Eye size={13} strokeWidth={2.2} aria-hidden="true" />
          <span>Visible</span>
        </>
      ) : (
        <>
          <EyeOff size={13} strokeWidth={2.2} aria-hidden="true" />
          <span>Hidden</span>
        </>
      )}
    </span>
  );
}
