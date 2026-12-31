export function formatINR(value) {
  if (value === null || value === undefined || value === '') return '';
  const num = Number(value);
  if (!Number.isFinite(num)) return '';
  return `₹${Math.round(num).toLocaleString('en-IN')}`;
}

export function formatIntentLabel(intent) {
  switch (intent) {
    case 'HAS_FLAT':
      return 'Has a flat';
    case 'NEEDS_ROOM':
      return 'Needs a room';
    case 'SEARCH_TOGETHER':
      return 'Searching together';
    default:
      return 'Looking';
  }
}

export function formatOccupationLabel(occ) {
  switch (occ) {
    case 'STUDENT':
      return 'Student';
    case 'WORKING_PROFESSIONAL':
      return 'Working professional';
    case 'FREELANCER':
      return 'Freelancer';
    case 'BUSINESS_OWNER':
      return 'Business owner';
    case 'OTHER':
      return 'Other';
    default:
      return '';
  }
}

export function formatBudgetDisplay({ intent, minBudget, maxBudget, monthlyRent }) {
  if (intent === 'HAS_FLAT') {
    return monthlyRent ? formatINR(monthlyRent) : 'Not shared';
  }
  if (minBudget != null && maxBudget != null) {
    if (Number(minBudget) === Number(maxBudget)) return formatINR(minBudget);
    return `${formatINR(minBudget)}–${formatINR(maxBudget)}`;
  }
  if (maxBudget != null) return `Up to ${formatINR(maxBudget)}`;
  if (minBudget != null) return `From ${formatINR(minBudget)}`;
  return 'Not shared';
}

export function formatMoveInDisplay({ availableNow, flexibleMoveIn, moveInDate }) {
  if (flexibleMoveIn) return 'Flexible';
  if (availableNow) return 'Now';
  if (!moveInDate) return 'Not shared';
  const parsed = new Date(`${moveInDate}T00:00:00`);
  if (Number.isNaN(parsed.getTime())) return moveInDate;
  return parsed.toLocaleDateString('en-IN', { day: 'numeric', month: 'short' });
}

export function formatEnumLabel(val) {
  if (!val) return '';
  const lower = String(val).toLowerCase().replace(/_/g, ' ');
  return lower.charAt(0).toUpperCase() + lower.slice(1);
}

export function formatRoomPref(val) {
  switch (val) {
    case 'PRIVATE_ROOM':
      return 'Private room';
    case 'DOUBLE_SHARING':
      return 'Double sharing';
    case 'TRIPLE_SHARING':
      return 'Triple sharing';
    case 'FLEXIBLE':
      return 'Flexible';
    default:
      return formatEnumLabel(val);
  }
}

export function formatPeopleHeading(total, { city, localities, search } = {}) {
  const noun = total === 1 ? 'person' : 'people';
  if (localities?.length === 1 && city) {
    return `${total} ${noun} in ${localities[0]}, ${city}`;
  }
  if (city) return `${total} ${noun} in ${city}`;
  if (search) return `${total} ${noun} matching "${search}"`;
  return `${total} ${noun} available`;
}

export const LIFESTYLE_LABELS = {
  foodPreference: 'Food',
  smoking: 'Smoking',
  drinking: 'Drinking',
  cleanliness: 'Cleanliness',
  sleepSchedule: 'Sleep schedule',
  petPreference: 'Pets',
  guestFrequency: 'Guests',
  workingMode: 'Work mode',
  personality: 'Personality',
};

export const REPORT_REASONS = [
  { value: 'FAKE_PROFILE', label: 'Fake profile' },
  { value: 'SPAM', label: 'Spam' },
  { value: 'HARASSMENT', label: 'Harassment' },
  { value: 'MISLEADING_INFORMATION', label: 'Misleading information' },
  { value: 'INAPPROPRIATE_BEHAVIOUR', label: 'Inappropriate behaviour' },
  { value: 'OTHER', label: 'Other' },
];
