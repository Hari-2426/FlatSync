const BHK_LABELS = {
  RK_1: '1 RK',
  BHK_1: '1 BHK',
  BHK_2: '2 BHK',
  BHK_3: '3 BHK',
  BHK_4: '4 BHK',
  BHK_5_PLUS: '5+ BHK',
};

/**
 * Generates a natural, readable listing title from the chosen space config,
 * listing type, and locality/city.
 *
 * Examples:
 *  - "2 BHK Flat in Gachibowli"
 *  - "Private Room in a 3 BHK in Madhapur"
 *  - "Shared Room in a 2 BHK in BTM Layout"
 */
export function generateListingTitle({ listingType, bhkConfiguration, locality, city } = {}) {
  const bhk = BHK_LABELS[bhkConfiguration] || '';
  const place = (locality || '').trim() || (city || '').trim();

  let base = '';
  if (listingType === 'PRIVATE_ROOM') {
    base = bhk ? `Private Room in a ${bhk}` : 'Private Room';
  } else if (listingType === 'SHARED_ROOM') {
    base = bhk ? `Shared Room in a ${bhk}` : 'Shared Room';
  } else if (listingType === 'ENTIRE_FLAT') {
    base = bhk ? `${bhk} Flat` : 'Entire Flat';
  } else {
    base = bhk ? `${bhk} Flat` : '';
  }

  if (!base) return place ? `Flat in ${place}` : '';
  return place ? `${base} in ${place}` : base;
}

/**
 * Derives default bedroom count from BHK configuration chips.
 */
export function bedroomsFromBhk(bhkConfiguration) {
  switch (bhkConfiguration) {
    case 'RK_1':
      return 1;
    case 'BHK_1':
      return 1;
    case 'BHK_2':
      return 2;
    case 'BHK_3':
      return 3;
    case 'BHK_4':
      return 4;
    case 'BHK_5_PLUS':
      return 5;
    default:
      return null;
  }
}

/**
 * Derives default pricing basis strictly from listing type.
 * Entire Flat -> WHOLE_PROPERTY (per flat)
 * Private Room -> PER_ROOM (per room)
 * Shared Room -> PER_PERSON (per person)
 */
export function derivePricingBasis(listingType) {
  if (listingType === 'PRIVATE_ROOM') return 'PER_ROOM';
  if (listingType === 'SHARED_ROOM') return 'PER_PERSON';
  return 'WHOLE_PROPERTY';
}

export function getPricingBasisMeta(listingType, pricingBasis) {
  const effective = pricingBasis || derivePricingBasis(listingType);
  if (effective === 'PER_ROOM') {
    return { value: 'PER_ROOM', label: 'Per room', shortLabel: '/ room / mo', explain: 'Rent applies to each private room.' };
  }
  if (effective === 'PER_PERSON') {
    return { value: 'PER_PERSON', label: 'Per person', shortLabel: '/ person / mo', explain: 'Rent applies to each person / bed.' };
  }
  return { value: 'WHOLE_PROPERTY', label: 'Per flat', shortLabel: '/ month', explain: 'Rent covers the entire flat.' };
}
