export function formatINRShort(value) {
  if (value === null || value === undefined || value === '') return '₹0';
  const num = Number(value);
  if (!Number.isFinite(num)) return '₹0';
  return `₹${Math.round(num).toLocaleString('en-IN')}`;
}

export function formatListingType(type) {
  switch (type) {
    case 'ENTIRE_FLAT':
      return 'Entire flat';
    case 'PRIVATE_ROOM':
      return 'Private room';
    case 'SHARED_ROOM':
      return 'Shared room';
    default:
      return 'Space';
  }
}

export function formatPricingBasis(basis) {
  switch (basis) {
    case 'WHOLE_PROPERTY':
      return 'per flat';
    case 'PER_ROOM':
      return 'per room';
    case 'PER_PERSON':
      return 'per person';
    default:
      return 'per month';
  }
}

export function formatBhk(bhk) {
  switch (bhk) {
    case 'RK_1':
      return '1 RK';
    case 'BHK_1':
      return '1 BHK';
    case 'BHK_2':
      return '2 BHK';
    case 'BHK_3':
      return '3 BHK';
    case 'BHK_4':
      return '4 BHK';
    case 'BHK_5_PLUS':
      return '5+ BHK';
    default:
      return '';
  }
}

export function formatFurnishing(status) {
  switch (status) {
    case 'FULLY_FURNISHED':
      return 'Fully furnished';
    case 'SEMI_FURNISHED':
      return 'Semi-furnished';
    case 'UNFURNISHED':
      return 'Unfurnished';
    default:
      return '';
  }
}

export function formatAvailability(availableImmediately, availableFrom) {
  if (availableImmediately) return 'Available now';
  if (!availableFrom) return 'Flexible';
  const parsed = new Date(`${availableFrom}T00:00:00`);
  if (Number.isNaN(parsed.getTime())) return availableFrom;
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  if (parsed <= today) return 'Available now';
  return `From ${parsed.toLocaleDateString('en-IN', { day: 'numeric', month: 'short' })}`;
}

export function formatPropertyType(type) {
  switch (type) {
    case 'APARTMENT':
      return 'Apartment';
    case 'INDEPENDENT_HOUSE':
      return 'Independent house';
    case 'VILLA':
      return 'Villa';
    case 'STUDIO':
      return 'Studio apartment';
    case 'OTHER':
      return 'Other';
    default:
      return '';
  }
}

export function formatOccupation(occ) {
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

export function formatMemberSince(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  return d.toLocaleDateString('en-IN', { month: 'short', year: 'numeric' });
}

export function formatResultsHeading(total, filters = {}) {
  const noun = total === 1 ? 'home' : 'homes';
  if (filters.localities?.length === 1 && filters.city) {
    return `${total} ${noun} in ${filters.localities[0]}, ${filters.city}`;
  }
  if (filters.city) {
    return `${total} ${noun} in ${filters.city}`;
  }
  if (filters.search) {
    return `${total} ${noun} matching "${filters.search}"`;
  }
  return `${total} ${noun} available`;
}
