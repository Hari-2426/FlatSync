import { motion } from 'framer-motion';

export function GroupCompatibilityBadge({ compatibility, compact = false, onClick }) {
  if (!compatibility) return null;

  const { sufficientData, score, label } = compatibility;
  const pct = sufficientData && typeof score === 'number' ? Math.max(0, Math.min(100, score)) : 0;
  const size = compact ? 38 : 48;
  const stroke = compact ? 3.5 : 4;
  const r = (size - stroke) / 2;
  const circ = 2 * Math.PI * r;
  const offset = circ - (pct / 100) * circ;

  const toneClass = !sufficientData
    ? 'is-empty'
    : pct >= 75
    ? 'is-high'
    : pct >= 60
    ? 'is-mid'
    : 'is-low';

  const content = (
    <div className={`gc-badge ${toneClass} ${compact ? 'is-compact' : ''}`}>
      <div className="gc-ring-wrap" style={{ width: size, height: size }}>
        <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`} aria-hidden="true">
          <circle
            className="gc-ring-track"
            cx={size / 2}
            cy={size / 2}
            r={r}
            strokeWidth={stroke}
          />
          {sufficientData && (
            <motion.circle
              className="gc-ring-fill"
              cx={size / 2}
              cy={size / 2}
              r={r}
              strokeWidth={stroke}
              strokeDasharray={circ}
              initial={{ strokeDashoffset: circ }}
              animate={{ strokeDashoffset: offset }}
              transition={{ duration: 0.45, ease: [0.22, 1, 0.36, 1] }}
              transform={`rotate(-90 ${size / 2} ${size / 2})`}
            />
          )}
        </svg>
        <span className="gc-ring-val">{sufficientData ? `${pct}%` : '—'}</span>
      </div>
      <div className="gc-badge__text">
        <strong className="gc-badge__label">{label || 'Compatibility'}</strong>
        {compatibility.totalActiveMembers > 0 && (
          <span className="gc-badge__sub">
            {sufficientData
              ? `Based on ${compatibility.comparedMembers} of ${compatibility.totalActiveMembers} member${compatibility.totalActiveMembers === 1 ? '' : 's'}`
              : 'Not enough preferences'}
          </span>
        )}
      </div>
    </div>
  );

  if (onClick) {
    return (
      <button type="button" className="gc-badge-btn" onClick={onClick}>
        {content}
      </button>
    );
  }
  return content;
}
