import { ArrowRight, CheckCircle2 } from 'lucide-react';
import { motion } from 'framer-motion';
import { MOTION_EASE } from '../../../animations/motionConfig';

const SECTION_SCORE_TO_TAB = [
  ['personalInfo', 'user-details'],
  ['purposes', 'purpose'],
  ['lifestyle', 'lifestyle'],
  ['discovery', 'housing'],
];

function getFirstIncompleteTab(sectionScores) {
  if (sectionScores && typeof sectionScores === 'object') {
    for (const [key, tab] of SECTION_SCORE_TO_TAB) {
      if (Object.prototype.hasOwnProperty.call(sectionScores, key) && Number(sectionScores[key]) < 100) {
        return tab;
      }
    }
  }
  return 'user-details';
}

export function ProfileCompletionRing({ completion, onNavigateTab }) {
  const pct = Math.min(100, Math.max(0, completion?.percentage ?? 0));
  const isComplete = pct >= 100;
  const suggestions = completion?.suggestions || [];
  const radius = 29;
  const circumference = 2 * Math.PI * radius;
  const dashOffset = circumference * (1 - pct / 100);
  const strokeColor = isComplete ? '#216A4B' : '#FF6855';

  return (
    <div className="pf-ring-card" aria-label={`Profile completion ${pct}%`}>
      <div className="pf-ring-svg-wrap">
        <svg width="68" height="68" viewBox="0 0 68 68" aria-hidden="true">
          <circle
            cx="34"
            cy="34"
            r={radius}
            fill="none"
            stroke="#F3F4F6"
            strokeWidth="5.5"
          />
          <motion.circle
            cx="34"
            cy="34"
            r={radius}
            fill="none"
            stroke={strokeColor}
            strokeWidth="5.5"
            strokeLinecap="round"
            strokeDasharray={circumference}
            initial={false}
            animate={{ strokeDashoffset: dashOffset }}
            transition={{ duration: 0.6, ease: MOTION_EASE }}
            transform="rotate(-90 34 34)"
          />
        </svg>
        <span className="pf-ring-label">{pct}%</span>
      </div>

      <div className="pf-ring-info">
        {isComplete ? (
          <>
            <span className="pf-ring-title pf-ring-title--complete">
              <CheckCircle2 size={15} strokeWidth={2} aria-hidden="true" />
              <span>All sections complete</span>
            </span>
            <p className="pf-ring-sub">
              Your applicable profile details and preferences are up to date.
            </p>
          </>
        ) : (
          <>
            <span className="pf-ring-title">Profile completion</span>
            <p className="pf-ring-sub">
              {suggestions[0] || 'Finish a few details to personalize your FlatSync experience.'}
            </p>
            <button
              type="button"
              className="pf-ring-action"
              onClick={() => onNavigateTab(getFirstIncompleteTab(completion?.sectionScores))}
            >
              <span>Complete now</span>
              <ArrowRight size={13} strokeWidth={2} />
            </button>
          </>
        )}
      </div>
    </div>
  );
}
