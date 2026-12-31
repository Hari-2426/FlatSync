import { formatINR } from '../../expense/utils/expenseUtils';

const PALETTE = ['#262B31', '#FF6855', '#216A4B', '#A16207', '#4B5563', '#B4533C', '#6B7280', '#9CA3AF'];

export function CategoryDonutChart({ categories = [] }) {
  if (!categories.length) {
    return (
      <div className="ei-card">
        <h3 className="ei-card__title">Category-wise expenditure</h3>
        <p className="ex-muted">No posted expense data for this period yet.</p>
      </div>
    );
  }
  const total = categories.reduce((s, c) => s + Number(c.amount || 0), 0);
  const r = 46;
  const circ = 2 * Math.PI * r;
  let offset = 0;

  return (
    <div className="ei-card">
      <h3 className="ei-card__title">Category-wise expenditure</h3>
      <div className="ei-donut-wrap">
        <div className="ei-donut">
          <svg viewBox="0 0 116 116" width="132" height="132" aria-hidden="true">
            <circle cx="58" cy="58" r={r} fill="none" stroke="#E6E8EB" strokeWidth="12" />
            {categories.map((c, idx) => {
              const frac = total > 0 ? Number(c.amount) / total : 0;
              const dash = frac * circ;
              const curOffset = -offset;
              offset += dash;
              return (
                <circle
                  key={c.category}
                  cx="58"
                  cy="58"
                  r={r}
                  fill="none"
                  stroke={PALETTE[idx % PALETTE.length]}
                  strokeWidth="12"
                  strokeDasharray={`${dash} ${circ}`}
                  strokeDashoffset={curOffset}
                  transform="rotate(-90 58 58)"
                >
                  <title>{c.label}: {formatINR(c.amount)} ({c.percentage}%)</title>
                </circle>
              );
            })}
          </svg>
          <div className="ei-donut__center">
            <strong>{formatINR(total)}</strong>
            <span>total</span>
          </div>
        </div>

        <ul className="ei-legend">
          {categories.slice(0, 8).map((c, idx) => (
            <li key={c.category} className="ei-legend__row">
              <span className="ei-swatch" style={{ backgroundColor: PALETTE[idx % PALETTE.length] }} />
              <span className="ei-legend__label">{c.label}</span>
              <strong>{formatINR(c.amount)}</strong>
              <span className="ei-legend__pct">{c.percentage}%</span>
            </li>
          ))}
        </ul>
      </div>
    </div>
  );
}
