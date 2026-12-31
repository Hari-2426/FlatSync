import { motion } from 'framer-motion';
import { Check, X } from 'lucide-react';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatOccupationLabel } from '../../flatmate/utils/flatmateFormatters';
import { formatRelativeTime } from '../../notification/utils/notificationFormatter';
import { GroupCompatibilityBadge } from '../../groupcompatibility/components/GroupCompatibilityBadge';

export function JoinRequestCard({ request, busy, onViewProfile, onViewCompatibility, onAccept, onDecline }) {
  return (
    <motion.div
      layout
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, height: 0, overflow: 'hidden' }}
      transition={{ duration: 0.22 }}
      className="hh-req-card"
    >
      <div className="hh-req-card__top">
        <div className="hh-req-card__person">
          <FlatmateAvatar src={request.applicantAvatarUrl} name={request.applicantName} size={46} />
          <div className="hh-req-card__info">
            <strong className="hh-req-card__name">{request.applicantName}</strong>
            <p className="hh-req-card__meta">
              {request.applicantOccupation ? formatOccupationLabel(request.applicantOccupation) : 'Applicant'}
              {' · '}
              {formatRelativeTime(request.createdAt)}
            </p>
          </div>
        </div>

        <GroupCompatibilityBadge
          compatibility={request.compatibility}
          compact
          onClick={() => onViewCompatibility?.(request)}
        />
      </div>

      {request.message && (
        <p className="hh-req-card__msg">&ldquo;{request.message}&rdquo;</p>
      )}

      <div className="hh-req-card__foot">
        <div className="hh-req-card__links">
          {request.applicantProfileId && (
            <button type="button" className="gc-link-btn" onClick={() => onViewProfile?.(request.applicantProfileId)}>
              View profile
            </button>
          )}
          <button type="button" className="gc-link-btn" onClick={() => onViewCompatibility?.(request)}>
            View compatibility
          </button>
        </div>

        <div className="hh-req-card__btns">
          <button type="button" className="hh-btn-secondary-sm" disabled={busy} onClick={() => onDecline?.(request)}>
            <X size={14} /> <span>Decline</span>
          </button>
          <button type="button" className="hh-btn-primary-sm" disabled={busy} onClick={() => onAccept?.(request)}>
            <Check size={14} /> <span>Accept</span>
          </button>
        </div>
      </div>
    </motion.div>
  );
}
