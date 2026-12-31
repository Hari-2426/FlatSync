import { motion } from 'framer-motion';
import { CheckCircle2, Shield, UserMinus } from 'lucide-react';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatOccupationLabel } from '../../flatmate/utils/flatmateFormatters';

export function HouseholdMemberCard({ member, index = 0, isAdmin, onViewProfile, onRemove }) {
  const joinedLabel = member.joinedAt
    ? new Date(member.joinedAt).toLocaleDateString('en-IN', { month: 'short', year: 'numeric' })
    : '';

  return (
    <motion.div
      layout
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, height: 0, overflow: 'hidden' }}
      transition={{ duration: 0.22, delay: Math.min(index * 0.04, 0.2) }}
      className="hh-member-card"
    >
      <div className="hh-member-card__main">
        <FlatmateAvatar src={member.avatarUrl} name={member.displayName} size={46} />
        <div className="hh-member-card__info">
          <div className="hh-member-card__name-row">
            <strong className="hh-member-card__name">
              {member.displayName}{member.self ? ' (You)' : ''}
            </strong>
            {member.emailVerified && (
              <span className="hh-verified" title="Email verified">
                <CheckCircle2 size={13} strokeWidth={2.2} />
              </span>
            )}
            <span className={`hh-role-pill ${member.role === 'ADMIN' ? 'is-admin' : ''}`}>
              {member.role === 'ADMIN' && <Shield size={11} strokeWidth={2.2} />}
              <span>{member.role === 'ADMIN' ? 'Admin' : 'Member'}</span>
            </span>
          </div>
          <p className="hh-member-card__meta">
            {member.occupation ? `${formatOccupationLabel(member.occupation)}` : 'Household member'}
            {joinedLabel ? ` · Joined ${joinedLabel}` : ''}
          </p>
        </div>
      </div>

      <div className="hh-member-card__actions">
        {member.profileId && !member.self && (
          <button type="button" className="hh-btn-secondary-sm" onClick={() => onViewProfile?.(member.profileId)}>
            View profile
          </button>
        )}
        {isAdmin && !member.self && (
          <button
            type="button"
            className="hh-btn-danger-outline-sm"
            onClick={() => onRemove?.(member)}
          >
            <UserMinus size={14} />
            <span>Remove</span>
          </button>
        )}
      </div>
    </motion.div>
  );
}
