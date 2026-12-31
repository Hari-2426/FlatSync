import { ArrowRight } from 'lucide-react';
import { FEATURE_FLAGS } from '../../../config/featureFlags';
import { getDefaultAuthenticatedLabel } from '../../../utils/getDefaultAuthenticatedRoute';

export function OnboardingSuccess({ fullName, purposes = [], onContinue }) {
  const firstName = (fullName || 'friend').trim().split(/\s+/)[0];
  const ctaLabel = FEATURE_FLAGS.DASHBOARD_ENABLED
    ? 'Continue to Dashboard'
    : getDefaultAuthenticatedLabel(purposes);

  return (
    <div className="ob-success" role="status" aria-live="polite">
      <div className="auth-success__badge" aria-hidden="true">
        <svg width="32" height="32" viewBox="0 0 32 32" fill="none">
          <path
            d="M8 16.8L13.6 22.4L24.5 10.5"
            stroke="currentColor"
            strokeWidth="2.8"
            strokeLinecap="round"
            strokeLinejoin="round"
            className="auth-success__check"
          />
        </svg>
      </div>
      <h1 className="ob-heading">
        You&apos;re all set, <em>{firstName}!</em>
      </h1>
      <p className="ob-desc" style={{ textAlign: 'center' }}>
        Welcome to FlatSync. Your preferences are saved and you can update them anytime from My Profile.
      </p>
      <button
        type="button"
        className="fs-btn fs-btn--navy"
        style={{ marginTop: 12 }}
        onClick={onContinue}
      >
        <span>{ctaLabel}</span>
        <ArrowRight size={16} />
      </button>
    </div>
  );
}
