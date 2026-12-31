import { CheckCircle2 } from 'lucide-react';
import { formatMemberSince, formatOccupation } from '../utils/propertyFormatters';

export function PropertyOwnerCard({ owner }) {
  if (!owner) return null;

  const occ = formatOccupation(owner.occupation);
  const since = formatMemberSince(owner.memberSince);

  return (
    <section className="pd-section" aria-label="Listed by">
      <h2 className="pd-section__title">Listed by</h2>
      <div className="pd-owner-card">
        <div className="pd-owner-avatar" aria-hidden="true">
          {owner.initials || 'FS'}
        </div>
        <div className="pd-owner-info">
          <div className="pd-owner-name-row">
            <strong>{owner.displayName || 'FlatSync Member'}</strong>
            {owner.emailVerified && (
              <span className="pd-verified-badge" title="Email address verified">
                <CheckCircle2 size={13} strokeWidth={2.2} />
                <span>Email verified</span>
              </span>
            )}
          </div>
          <p className="pd-owner-meta">
            {[occ, since ? `Member since ${since}` : ''].filter(Boolean).join(' · ')}
          </p>
        </div>
      </div>
    </section>
  );
}
