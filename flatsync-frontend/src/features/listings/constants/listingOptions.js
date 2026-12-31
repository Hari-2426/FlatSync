export const LISTING_TYPE_OPTIONS = [
  {
    value: 'ENTIRE_FLAT',
    label: 'Entire Flat',
    description: 'Rent out the complete property.',
  },
  {
    value: 'PRIVATE_ROOM',
    label: 'Private Room',
    description: 'Offer an individual room in a shared flat.',
  },
  {
    value: 'SHARED_ROOM',
    label: 'Shared Room',
    description: 'Share a room with another flatmate.',
  },
];

export const PROPERTY_TYPE_OPTIONS = [
  { value: 'APARTMENT', label: 'Apartment' },
  { value: 'INDEPENDENT_HOUSE', label: 'Independent House' },
  { value: 'VILLA', label: 'Villa' },
  { value: 'STUDIO', label: 'Studio Apartment' },
  { value: 'OTHER', label: 'Other' },
];

export const BHK_OPTIONS = [
  { value: 'RK_1', label: '1 RK' },
  { value: 'BHK_1', label: '1 BHK' },
  { value: 'BHK_2', label: '2 BHK' },
  { value: 'BHK_3', label: '3 BHK' },
  { value: 'BHK_4', label: '4 BHK' },
  { value: 'BHK_5_PLUS', label: '5+ BHK' },
];

export const LISTING_FURNISHING_OPTIONS = [
  { value: 'FULLY_FURNISHED', label: 'Fully Furnished' },
  { value: 'SEMI_FURNISHED', label: 'Semi Furnished' },
  { value: 'UNFURNISHED', label: 'Unfurnished' },
];

export const PRICING_BASIS_OPTIONS = [
  { value: 'WHOLE_PROPERTY', label: 'Entire property', shortLabel: '/ month' },
  { value: 'PER_ROOM', label: 'Per room', shortLabel: '/ room / mo' },
  { value: 'PER_PERSON', label: 'Per person', shortLabel: '/ person / mo' },
];

export function getAllowedPricingBases(listingType) {
  if (listingType === 'ENTIRE_FLAT') return ['WHOLE_PROPERTY'];
  if (listingType === 'SHARED_ROOM') return ['PER_PERSON'];
  if (listingType === 'PRIVATE_ROOM') return ['PER_ROOM', 'PER_PERSON'];
  return ['WHOLE_PROPERTY', 'PER_ROOM', 'PER_PERSON'];
}

export const CHARGE_TYPE_OPTIONS = [
  { value: 'INCLUDED', label: 'Included in rent' },
  { value: 'FIXED', label: 'Fixed monthly amount' },
  { value: 'AS_PER_USAGE', label: 'As per usage' },
];

export const AMENITY_CATEGORY_LABELS = {
  ESSENTIALS: 'Essentials',
  APPLIANCES: 'Appliances',
  FURNITURE: 'Furniture',
  BUILDING_FACILITIES: 'Building Facilities',
  ADDITIONAL_FEATURES: 'Additional Features',
};

export const LISTING_PREF_FIELDS = [
  {
    key: 'occupationPreference',
    label: 'Preferred occupation',
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'STUDENT', label: 'Student' },
      { value: 'WORKING_PROFESSIONAL', label: 'Working professional' },
      { value: 'OTHER', label: 'Other' },
    ],
  },
  {
    key: 'foodPreference',
    label: 'Food preferences',
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'VEGETARIAN', label: 'Vegetarian' },
      { value: 'NON_VEGETARIAN', label: 'Non-vegetarian' },
      { value: 'VEGAN', label: 'Vegan' },
      { value: 'EGGETARIAN', label: 'Eggetarian' },
    ],
  },
  {
    key: 'smokingPolicy',
    label: 'Smoking policy',
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'ALLOWED', label: 'Allowed' },
      { value: 'NOT_ALLOWED', label: 'Not allowed' },
      { value: 'DESIGNATED_AREAS', label: 'Designated areas only' },
    ],
  },
  {
    key: 'drinkingPolicy',
    label: 'Drinking policy',
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'ALLOWED', label: 'Allowed' },
      { value: 'NOT_ALLOWED', label: 'Not allowed' },
    ],
  },
  {
    key: 'petPolicy',
    label: 'Pets',
    options: [
      { value: 'ALLOWED', label: 'Allowed' },
      { value: 'NOT_ALLOWED', label: 'Not allowed' },
      { value: 'DISCUSS_FIRST', label: 'Discuss first' },
    ],
  },
  {
    key: 'guestPolicy',
    label: 'Guests',
    options: [
      { value: 'ALLOWED', label: 'Allowed' },
      { value: 'PRIOR_NOTICE', label: 'Prior notice required' },
      { value: 'RESTRICTED', label: 'Restricted' },
      { value: 'DISCUSS_FIRST', label: 'Discuss first' },
    ],
  },
  {
    key: 'cleanlinessPreference',
    label: 'Cleanliness expectations',
    options: [
      { value: 'RELAXED', label: 'Relaxed' },
      { value: 'MODERATE', label: 'Moderate' },
      { value: 'VERY_CLEAN', label: 'Very clean' },
    ],
  },
  {
    key: 'sleepSchedule',
    label: 'Sleep schedule',
    options: [
      { value: 'NO_PREFERENCE', label: 'No preference' },
      { value: 'EARLY_BIRD', label: 'Early bird' },
      { value: 'NIGHT_OWL', label: 'Night owl' },
      { value: 'FLEXIBLE', label: 'Flexible' },
    ],
  },
];

export const LISTING_IMAGE_LIMITS = {
  minForPublish: 3,
  maxCount: 10,
  maxBytes: 5 * 1024 * 1024,
  allowedTypes: ['image/jpeg', 'image/png', 'image/webp'],
};

export function findOptionLabel(options, value) {
  return options.find((o) => o.value === value)?.label || value || '';
}

export function formatINRCurrency(value) {
  if (value === null || value === undefined || value === '') return '₹0';
  const num = Number(value);
  if (!Number.isFinite(num)) return '₹0';
  return `₹${Math.round(num).toLocaleString('en-IN')}`;
}
