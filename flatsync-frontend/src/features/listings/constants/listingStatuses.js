export const LISTING_STATUS_TABS = [
  { id: 'ALL', label: 'All', queryStatus: null },
  { id: 'ACTIVE', label: 'Active', queryStatus: 'ACTIVE' },
  { id: 'DRAFT', label: 'Drafts', queryStatus: 'DRAFT' },
  { id: 'PAUSED', label: 'Paused', queryStatus: 'PAUSED' },
  { id: 'OCCUPIED', label: 'Occupied', queryStatus: 'OCCUPIED' },
  { id: 'EXPIRED', label: 'Expired', queryStatus: 'EXPIRED' },
];

export const LISTING_STATUS_META = {
  DRAFT: { label: 'Draft', tone: 'neutral' },
  ACTIVE: { label: 'Active', tone: 'success' },
  PAUSED: { label: 'Paused', tone: 'warning' },
  OCCUPIED: { label: 'Occupied', tone: 'info' },
  EXPIRED: { label: 'Expired', tone: 'danger' },
  REMOVED: { label: 'Removed', tone: 'danger' },
};
