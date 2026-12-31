import { Clock, X } from 'lucide-react';

export function RecentLocations({ items = [], onSelect, onRemove, onClearAll }) {
  if (!items || items.length === 0) return null;

  return (
    <section className="loc-section" aria-label="Recent locations">
      <div className="loc-section-head">
        <p className="loc-section-label">Recent</p>
        <button type="button" className="loc-clear-btn" onClick={onClearAll}>
          Clear history
        </button>
      </div>
      <div className="loc-recent-list">
        {items.map((item) => {
          const label = item.locality ? `${item.locality}, ${item.city}` : item.city;
          return (
            <div key={item.id} className="loc-recent-row">
              <button
                type="button"
                className="loc-recent-pick"
                onClick={() => onSelect?.(item)}
              >
                <Clock size={14} strokeWidth={1.85} className="loc-recent-icon" aria-hidden="true" />
                <span className="loc-recent-text">
                  <strong>{label}</strong>
                  {item.state && <small>{item.state}</small>}
                </span>
              </button>
              <button
                type="button"
                className="loc-recent-remove"
                aria-label={`Remove ${label} from recent`}
                onClick={(e) => {
                  e.stopPropagation();
                  onRemove?.(item.id);
                }}
              >
                <X size={13} strokeWidth={2} />
              </button>
            </div>
          );
        })}
      </div>
    </section>
  );
}
