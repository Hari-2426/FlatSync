import { CheckCircle2, MapPin } from 'lucide-react';
import {
  formatBudgetDisplay,
  formatIntentLabel,
  formatMoveInDisplay,
  formatOccupationLabel,
} from '../utils/flatmateFormatters';
import { FlatmateAvatar } from './FlatmateAvatar';
import { SaveFlatmateButton } from './SaveFlatmateButton';
import { CompatibilityBadge } from './CompatibilityBadge';
import { ConnectionButton } from './ConnectionButton';

export function FlatmateCard({
  profile,
  onOpen,
  onOpenCompatibility,
  onConnectionChange,
}) {
  const locationText = [profile.primaryLocality, profile.city].filter(Boolean).join(', ');
  const occText = formatOccupationLabel(profile.occupation);
  const budgetLabel = profile.intent === 'HAS_FLAT' ? 'Monthly rent' : 'Monthly budget';
  const budgetValue = formatBudgetDisplay(profile);
  const availLabel = profile.intent === 'HAS_FLAT' ? 'Available' : 'Move-in';
  const availValue = formatMoveInDisplay(profile);
  const tags = Array.isArray(profile.lifestyleTags) ? profile.lifestyleTags.slice(0, 3) : [];

  return (
    <article
      className="fm-card"
      role="link"
      tabIndex={0}
      onClick={() => onOpen?.(profile.profileId)}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          onOpen?.(profile.profileId);
        }
      }}
      aria-label={`${profile.displayName || 'Flatmate'} in ${locationText || 'India'}`}
    >
      {/* Top row: intent badge + save heart */}
      <div className="fm-card__top">
        <span className="fm-intent-badge">{formatIntentLabel(profile.intent)}</span>
        <SaveFlatmateButton profileId={profile.profileId} />
      </div>

      {/* Identity section */}
      <div className="fm-card__identity">
        <FlatmateAvatar src={profile.avatarUrl} name={profile.displayName} size={68} />
        <div className="fm-card__id-text">
          <div className="fm-card__name-row">
            <h3 className="fm-card__name">{profile.displayName || 'FlatSync Member'}</h3>
            {profile.emailVerified && (
              <span title="Email verified" aria-label="Email verified" className="fm-verified-icon">
                <CheckCircle2 size={14} strokeWidth={2.2} />
              </span>
            )}
          </div>
          {occText && <p className="fm-card__occ">{occText}</p>}
          {locationText && (
            <p className="fm-card__loc">
              <MapPin size={13} strokeWidth={1.9} aria-hidden="true" />
              <span>{locationText}</span>
            </p>
          )}
        </div>
      </div>

      {/* Budget & Availability 2-column strip */}
      <div className="fm-card__metrics">
        <div className="fm-card__metric">
          <span className="fm-card__metric-label">{budgetLabel}</span>
          <strong className="fm-card__metric-val">{budgetValue}</strong>
        </div>
        <div className="fm-card__metric-divider" aria-hidden="true" />
        <div className="fm-card__metric">
          <span className="fm-card__metric-label">{availLabel}</span>
          <strong className="fm-card__metric-val">{availValue}</strong>
        </div>
      </div>

      {/* Up to 3 approved lifestyle tags */}
      <div className="fm-card__tags">
        {tags.map((tag) => (
          <span key={tag} className="fm-tag">
            {tag}
          </span>
        ))}
      </div>

      {/* Footer: compatibility + contextual connect action */}
      <div className="fm-card__foot">
        <CompatibilityBadge
          score={profile.compatibilityScore}
          comparedFactors={profile.comparedFactors}
          onClick={() => (onOpenCompatibility || onOpen)?.(profile.profileId)}
        />
        <ConnectionButton
          profileId={profile.profileId}
          displayName={profile.displayName}
          status={profile.connectionStatus}
          requestId={profile.connectionRequestId}
          incomingRequest={profile.incomingRequest}
          onStatusChange={(next) => onConnectionChange?.(profile.profileId, next)}
        />
      </div>
    </article>
  );
}
