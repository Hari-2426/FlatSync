import { LISTING_STATUS_META } from '../constants/listingStatuses';

export function ListingStatusBadge({ status }) {
  const meta = LISTING_STATUS_META[status] || { label: status, tone: 'neutral' };
  return (
    <span className={`ml-status-badge ml-status-badge--${meta.tone}`}>
      {meta.label}
    </span>
  );
}
