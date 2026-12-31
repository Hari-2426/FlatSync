import { ChevronRight } from 'lucide-react';

export function CompatibilityBadge({ score, comparedFactors = 0, onClick }) {
  if (score === null || score === undefined || comparedFactors < 3) {
    return (
      <button
        type="button"
        className="fm-compat-btn fm-compat-btn--neutral"
        onClick={(e) => {
          e.stopPropagation();
          onClick?.();
        }}
      >
        <span>View profile</span>
        <ChevronRight size={14} strokeWidth={2.2} aria-hidden="true" />
      </button>
    );
  }

  return (
    <button
      type="button"
      className="fm-compat-btn"
      onClick={(e) => {
        e.stopPropagation();
        onClick?.();
      }}
    >
      <span>{score}% match</span>
      <ChevronRight size={14} strokeWidth={2.2} aria-hidden="true" />
    </button>
  );
}
