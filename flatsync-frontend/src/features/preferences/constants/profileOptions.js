export const INDIAN_CITIES = [
  'Hyderabad',
  'Bengaluru',
  'Mumbai',
  'Pune',
  'Chennai',
  'Delhi',
  'Gurugram',
  'Noida',
  'Kolkata',
  'Ahmedabad',
  'Kochi',
  'Jaipur',
  'Indore',
  'Chandigarh',
  'Coimbatore',
];

export const GENDER_OPTIONS = [
  { value: 'MALE', label: 'Male' },
  { value: 'FEMALE', label: 'Female' },
  { value: 'OTHER', label: 'Other' },
  { value: 'PREFER_NOT_TO_SAY', label: 'Prefer not to say' },
];

export const OCCUPATION_OPTIONS = [
  { value: 'STUDENT', label: 'Student' },
  { value: 'WORKING_PROFESSIONAL', label: 'Working Professional' },
  { value: 'FREELANCER', label: 'Freelancer' },
  { value: 'BUSINESS_OWNER', label: 'Business Owner' },
  { value: 'OTHER', label: 'Other' },
];

export const PURPOSE_OPTIONS = [
  {
    value: 'FIND_FLAT',
    title: 'Find a Flat',
    description: 'Discover a place that fits your lifestyle and budget.',
  },
  {
    value: 'FIND_FLATMATE',
    title: 'Find a Flatmate',
    description: 'Meet people with compatible routines and preferences.',
  },
  {
    value: 'LIST_FLAT',
    title: 'List My Flat',
    description: 'List your available flat, room or vacancy.',
  },
  {
    value: 'MANAGE_FLAT',
    title: 'Manage My Existing Flat',
    description: 'Manage shared expenses, bills, groceries and household tasks.',
  },
];

export const LIFESTYLE_FIELDS = [
  {
    key: 'foodPreference',
    label: 'Food Preference',
    options: [
      { value: 'VEGETARIAN', label: 'Vegetarian' },
      { value: 'NON_VEGETARIAN', label: 'Non-vegetarian' },
      { value: 'VEGAN', label: 'Vegan' },
      { value: 'EGGETARIAN', label: 'Eggetarian' },
      { value: 'OTHER', label: 'Other' },
    ],
  },
  {
    key: 'smoking',
    label: 'Smoking',
    options: [
      { value: 'NO', label: 'No' },
      { value: 'OCCASIONALLY', label: 'Occasionally' },
      { value: 'YES', label: 'Yes' },
    ],
  },
  {
    key: 'drinking',
    label: 'Drinking',
    options: [
      { value: 'NO', label: 'No' },
      { value: 'OCCASIONALLY', label: 'Occasionally' },
      { value: 'YES', label: 'Yes' },
    ],
  },
  {
    key: 'sleepSchedule',
    label: 'Sleep Schedule',
    options: [
      { value: 'EARLY_BIRD', label: 'Early bird' },
      { value: 'NIGHT_OWL', label: 'Night owl' },
      { value: 'FLEXIBLE', label: 'Flexible' },
    ],
  },
  {
    key: 'cleanliness',
    label: 'Cleanliness',
    options: [
      { value: 'RELAXED', label: 'Relaxed' },
      { value: 'MODERATE', label: 'Moderate' },
      { value: 'VERY_CLEAN', label: 'Very clean' },
    ],
  },
  {
    key: 'petPreference',
    label: 'Pet Preference',
    options: [
      { value: 'PET_FRIENDLY', label: 'Pet friendly' },
      { value: 'NOT_COMFORTABLE', label: 'Not comfortable' },
      { value: 'FLEXIBLE', label: 'Flexible' },
    ],
  },
  {
    key: 'guestFrequency',
    label: 'Guest Frequency',
    options: [
      { value: 'RARELY', label: 'Rarely' },
      { value: 'OCCASIONALLY', label: 'Occasionally' },
      { value: 'FREQUENTLY', label: 'Frequently' },
    ],
  },
  {
    key: 'workingMode',
    label: 'Working Mode',
    options: [
      { value: 'OFFICE', label: 'Office' },
      { value: 'REMOTE', label: 'Remote' },
      { value: 'HYBRID', label: 'Hybrid' },
      { value: 'OTHER', label: 'Other' },
    ],
  },
  {
    key: 'personality',
    label: 'Personality',
    options: [
      { value: 'INTROVERT', label: 'Introvert' },
      { value: 'EXTROVERT', label: 'Extrovert' },
      { value: 'AMBIVERT', label: 'Ambivert' },
    ],
  },
];

export const ROOM_SHARING_OPTIONS = [
  { value: 'PRIVATE_ROOM', label: 'Private room' },
  { value: 'DOUBLE_SHARING', label: 'Double sharing' },
  { value: 'TRIPLE_SHARING', label: 'Triple sharing' },
  { value: 'FLEXIBLE', label: 'Flexible' },
];

export const FURNISHING_OPTIONS = [
  { value: 'FULLY_FURNISHED', label: 'Fully furnished' },
  { value: 'SEMI_FURNISHED', label: 'Semi-furnished' },
  { value: 'UNFURNISHED', label: 'Unfurnished' },
  { value: 'FLEXIBLE', label: 'Flexible' },
];

export const STEP_LABELS = {
  PERSONAL_INFO: 'Personal Info',
  PURPOSE_SELECTION: 'Purpose',
  LIFESTYLE_PREFERENCES: 'Lifestyle',
  LOCATION_BUDGET: 'Location & Budget',
};

export function formatINR(value) {
  if (value === null || value === undefined || value === '') return '';
  const num = Number(value);
  if (!Number.isFinite(num)) return '';
  return `₹${Math.round(num).toLocaleString('en-IN')}`;
}
