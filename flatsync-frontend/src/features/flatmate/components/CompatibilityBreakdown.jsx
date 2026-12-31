import { useState } from 'react';
import { ChevronDown } from 'lucide-react';

const STATUS_META = {
  MATCH: { label: 'Match', cls: 'is-match' },
  PARTIAL: { label: 'Partial', cls: 'is-partial' },
  DIFFERS: { label: 'Different', cls: 'is-differs' },
  UNKNOWN: { label: 'Unknown', cls: 'is-unknown' },
};

export function CompatibilityBreakdown({ compatibility }) {
  const [expanded, setExpanded] = useState(false);

  if (!compatibility) return null;

  const {
    score,
    comparedFactors = 0,
    totalPossibleFactors = 9,
    applicableWeight = 0,
    earnedWeight = 0,
    sufficientData,
    factors = [],
  } = compatibility;

  return (
    <section className="fm-compat-box" aria-label="Compatibility breakdown">
      <div className="fm-compat-head">
        <div>
          <h3 className="fm-compat-title">
            {sufficientData && score !== null ? `${score}% match` : 'Not enough shared preferences yet'}
          </h3>
          <p className="fm-compat-sub">
            {sufficientData
              ? `Based on ${comparedFactors} of ${totalPossibleFactors} available preferences`
              : `Compared ${comparedFactors} of ${totalPossibleFactors} preferences (at least 3 needed for a score)`}
          </p>
        </div>
      </div>

      <div className="fm-compat-table">
        {factors.map((f) => {
          const meta = STATUS_META[f.status] || STATUS_META.UNKNOWN;
          return (
            <div key={f.factor} className="fm-compat-row">
              <span className="fm-compat-row__label">{f.label}</span>
              <span className="fm-compat-row__val">{f.candidateValue || 'Not shared'}</span>
              <span className={`fm-compat-pill ${meta.cls}`}>{meta.label}</span>
            </div>
          );
        })}
      </div>

      <button
        type="button"
        className="fm-compat-explain-toggle"
        aria-expanded={expanded}
        onClick={() => setExpanded((v) => !v)}
      >
        <span>How we calculate this</span>
        <ChevronDown
          size={14}
          style={{ transform: expanded ? 'rotate(180deg)' : 'rotate(0deg)', transition: 'transform 180ms ease' }}
        />
      </button>

      {expanded && (
        <p className="fm-compat-explain-body">
          Compatibility is a transparent weighted score across location (25), budget (20), food (10),
          cleanliness (10), sleep schedule (10), move-in timeline (10), smoking (5), drinking (5), and pets (5).
          Missing or private details are excluded from the denominator so nobody is penalized for unshared fields.
          {applicableWeight > 0 && ` Current score: ${earnedWeight} / ${applicableWeight} applicable points.`}
        </p>
      )}
    </section>
  );
}
