import { Briefcase, Camera, CheckCircle2, MapPin } from 'lucide-react';
import { getUserInitials } from '../../authentication/utils/authUtils';
import { OCCUPATION_OPTIONS } from '../../preferences/constants/profileOptions';
import { ProfileCompletionRing } from './ProfileCompletionRing';

function findOccupationLabel(value) {
  return OCCUPATION_OPTIONS.find((opt) => opt.value === value)?.label || value;
}

export function ProfileOverview({
  personalInfo,
  avatarSrc,
  completion,
  onNavigateTab,
  onEditPhoto,
}) {
  const fullName = personalInfo?.fullName || 'FlatSync Member';

  return (
    <section className="pf-overview" aria-label="Profile overview">
      <div className="pf-overview__identity">
        <div className="pf-overview__avatar-wrap">
          <div className="pf-overview__avatar">
            {avatarSrc ? (
              <img src={avatarSrc} alt={`${fullName}'s profile picture`} />
            ) : (
              <span>{getUserInitials(fullName)}</span>
            )}
          </div>
          <button
            type="button"
            className="pf-overview__cam-btn"
            aria-label="Edit profile picture"
            onClick={onEditPhoto}
          >
            <Camera size={14} strokeWidth={1.9} />
          </button>
        </div>

        <div className="pf-overview__info">
          <h2 className="pf-overview__name">{fullName}</h2>

          <div className="pf-overview__email-row">
            <span>{personalInfo?.email}</span>
            {personalInfo?.emailVerified && (
              <span className="pf-verified-badge">
                <CheckCircle2 size={12} strokeWidth={2.2} />
                <span>Verified email</span>
              </span>
            )}
          </div>

          <div className="pf-overview__meta">
            {personalInfo?.occupation && (
              <span className="pf-overview__meta-item">
                <Briefcase size={13.5} strokeWidth={1.8} />
                <span>{findOccupationLabel(personalInfo.occupation)}</span>
              </span>
            )}
            {personalInfo?.currentCity && (
              <span className="pf-overview__meta-item">
                <MapPin size={13.5} strokeWidth={1.8} />
                <span>{personalInfo.currentCity}</span>
              </span>
            )}
          </div>
        </div>
      </div>

      <ProfileCompletionRing completion={completion} onNavigateTab={onNavigateTab} />
    </section>
  );
}
