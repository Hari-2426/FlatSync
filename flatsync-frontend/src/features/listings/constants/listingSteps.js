export const LISTING_STEPS = [
  { id: 'space', enumKey: 'SPACE', shortLabel: 'Space', title: 'Space', required: true },
  { id: 'location-rent', enumKey: 'LOCATION_RENT', shortLabel: 'Location & Rent', title: 'Location & Rent', required: true },
  { id: 'features', enumKey: 'FEATURES', shortLabel: 'Features', title: 'Features', required: false },
  { id: 'photos', enumKey: 'PHOTOS', shortLabel: 'Photos', title: 'Photos', required: true },
  { id: 'review', enumKey: 'REVIEW', shortLabel: 'Review', title: 'Review', required: true },
];

export const STEP_INDEX_BY_ID = Object.fromEntries(
  LISTING_STEPS.map((step, index) => [step.id, index])
);

// Legacy 7-step URL / DB aliases -> canonical 5-step IDs
const LEGACY_STEP_ALIASES = {
  space: 'space',
  property: 'space',
  PROPERTY: 'space',
  SPACE: 'space',
  'location-rent': 'location-rent',
  location: 'location-rent',
  pricing: 'location-rent',
  LOCATION: 'location-rent',
  PRICING: 'location-rent',
  LOCATION_RENT: 'location-rent',
  features: 'features',
  amenities: 'features',
  preferences: 'features',
  AMENITIES: 'features',
  PREFERENCES: 'features',
  FEATURES: 'features',
  photos: 'photos',
  PHOTOS: 'photos',
  review: 'review',
  preview: 'review',
  PREVIEW: 'review',
  REVIEW: 'review',
};

export function normalizeStepId(rawStep) {
  if (!rawStep) return 'space';
  return LEGACY_STEP_ALIASES[rawStep] || 'space';
}

export function stepEnumToId(stepEnum) {
  return normalizeStepId(stepEnum);
}

export function stepIdToEnum(stepId) {
  const canonical = normalizeStepId(stepId);
  const found = LISTING_STEPS.find((s) => s.id === canonical);
  return found ? found.enumKey : 'SPACE';
}

export function stepEnumToLabel(stepEnum) {
  const id = normalizeStepId(stepEnum);
  return LISTING_STEPS.find((s) => s.id === id)?.shortLabel || 'Space';
}
