import { normalizeCityInput } from '../../location/utils/locationNormalizer';

export const EMPTY_FILTERS = {
  search: '',
  city: '',
  locationMode: '',
  localities: [],
  minimumRent: '',
  maximumRent: '',
  maximumDeposit: '',
  listingType: '',
  propertyTypes: [],
  configurations: [],
  furnishingTypes: [],
  availableNow: false,
  availableBy: '',
  amenities: [],
  smokingPolicy: '',
  drinkingPolicy: '',
  foodPreference: '',
  petPolicy: '',
  guestPolicy: '',
  cleanlinessPreference: '',
  sleepSchedule: '',
  brokerageFree: false,
  negotiable: false,
  sort: 'RECOMMENDED',
};

export const BUDGET_PRESETS = [
  { label: 'Any budget', min: '', max: '' },
  { label: 'Up to ₹5,000', min: '', max: '5000' },
  { label: 'Up to ₹10,000', min: '', max: '10000' },
  { label: 'Up to ₹15,000', min: '', max: '15000' },
  { label: 'Up to ₹20,000', min: '', max: '20000' },
  { label: 'Up to ₹25,000', min: '', max: '25000' },
  { label: 'Up to ₹30,000', min: '', max: '30000' },
  { label: 'Up to ₹40,000', min: '', max: '40000' },
  { label: 'Up to ₹50,000', min: '', max: '50000' },
];

const SORT_VALUES = new Set(['RECOMMENDED', 'NEWEST', 'RENT_ASC', 'RENT_DESC', 'AVAILABLE_SOONEST']);
const LISTING_TYPES = new Set(['ENTIRE_FLAT', 'PRIVATE_ROOM', 'SHARED_ROOM']);

export function parseFiltersFromSearchParams(sp) {
  const getList = (k) => sp.getAll(k).filter(Boolean);
  const rawMode = sp.get('locationMode') || '';
  const rawCity = sp.get('city') || '';
  const rawSort = sp.get('sort') || 'RECOMMENDED';
  const rawType = sp.get('listingType') || '';
  const isAllCities = rawMode === 'ALL_CITIES';

  return {
    ...EMPTY_FILTERS,
    search: sp.get('search') || '',
    city: isAllCities ? '' : rawCity ? normalizeCityInput(rawCity) : '',
    locationMode: isAllCities ? 'ALL_CITIES' : '',
    localities: isAllCities ? [] : getList('localities'),
    minimumRent: sp.get('minimumRent') || '',
    maximumRent: sp.get('maximumRent') || '',
    maximumDeposit: sp.get('maximumDeposit') || '',
    listingType: LISTING_TYPES.has(rawType) ? rawType : '',
    propertyTypes: getList('propertyTypes'),
    configurations: getList('configurations'),
    furnishingTypes: getList('furnishingTypes'),
    availableNow: sp.get('availableNow') === 'true',
    availableBy: sp.get('availableBy') || '',
    amenities: getList('amenities'),
    smokingPolicy: sp.get('smokingPolicy') || '',
    drinkingPolicy: sp.get('drinkingPolicy') || '',
    foodPreference: sp.get('foodPreference') || '',
    petPolicy: sp.get('petPolicy') || '',
    guestPolicy: sp.get('guestPolicy') || '',
    cleanlinessPreference: sp.get('cleanlinessPreference') || '',
    sleepSchedule: sp.get('sleepSchedule') || '',
    brokerageFree: sp.get('brokerageFree') === 'true',
    negotiable: sp.get('negotiable') === 'true',
    sort: SORT_VALUES.has(rawSort) ? rawSort : 'RECOMMENDED',
  };
}

export function serializeFiltersToSearchParams(filters) {
  const sp = new URLSearchParams();
  if (filters.search) sp.set('search', filters.search);
  if (filters.locationMode === 'ALL_CITIES' || !filters.city) {
    if (filters.locationMode === 'ALL_CITIES') {
      sp.set('locationMode', 'ALL_CITIES');
    }
  } else {
    sp.set('city', normalizeCityInput(filters.city));
    (filters.localities || []).forEach((v) => sp.append('localities', v));
  }
  if (filters.minimumRent) sp.set('minimumRent', String(filters.minimumRent));
  if (filters.maximumRent) sp.set('maximumRent', String(filters.maximumRent));
  if (filters.maximumDeposit) sp.set('maximumDeposit', String(filters.maximumDeposit));
  if (filters.listingType) sp.set('listingType', filters.listingType);
  (filters.propertyTypes || []).forEach((v) => sp.append('propertyTypes', v));
  (filters.configurations || []).forEach((v) => sp.append('configurations', v));
  (filters.furnishingTypes || []).forEach((v) => sp.append('furnishingTypes', v));
  if (filters.availableNow) sp.set('availableNow', 'true');
  if (filters.availableBy) sp.set('availableBy', filters.availableBy);
  (filters.amenities || []).forEach((v) => sp.append('amenities', v));
  for (const key of [
    'smokingPolicy',
    'drinkingPolicy',
    'foodPreference',
    'petPolicy',
    'guestPolicy',
    'cleanlinessPreference',
    'sleepSchedule',
  ]) {
    if (filters[key]) sp.set(key, filters[key]);
  }
  if (filters.brokerageFree) sp.set('brokerageFree', 'true');
  if (filters.negotiable) sp.set('negotiable', 'true');
  if (filters.sort && filters.sort !== 'RECOMMENDED') sp.set('sort', filters.sort);
  return sp;
}

export function countAdvancedFilters(filters) {
  let count = 0;
  if (filters.city) count += 1;
  count += (filters.localities || []).length;
  if (filters.minimumRent) count += 1;
  if (filters.maximumDeposit) count += 1;
  count += (filters.propertyTypes || []).length;
  count += (filters.configurations || []).length;
  count += (filters.furnishingTypes || []).length;
  if (filters.availableBy) count += 1;
  count += (filters.amenities || []).length;
  for (const key of [
    'smokingPolicy',
    'drinkingPolicy',
    'foodPreference',
    'petPolicy',
    'guestPolicy',
    'cleanlinessPreference',
    'sleepSchedule',
  ]) {
    if (filters[key]) count += 1;
  }
  if (filters.brokerageFree) count += 1;
  if (filters.negotiable) count += 1;
  return count;
}

export function buildFilterChips(filters) {
  const chips = [];
  if (filters.city) chips.push({ key: 'city', label: filters.city });
  (filters.localities || []).forEach((loc) => chips.push({ key: 'localities', value: loc, label: loc }));
  if (filters.minimumRent && filters.maximumRent) {
    chips.push({ key: 'budget', label: `₹${Number(filters.minimumRent).toLocaleString('en-IN')} – ₹${Number(filters.maximumRent).toLocaleString('en-IN')}` });
  } else if (filters.maximumRent) {
    chips.push({ key: 'maximumRent', label: `Up to ₹${Number(filters.maximumRent).toLocaleString('en-IN')}` });
  } else if (filters.minimumRent) {
    chips.push({ key: 'minimumRent', label: `Min ₹${Number(filters.minimumRent).toLocaleString('en-IN')}` });
  }
  if (filters.maximumDeposit) {
    chips.push({ key: 'maximumDeposit', label: `Deposit ≤ ₹${Number(filters.maximumDeposit).toLocaleString('en-IN')}` });
  }
  (filters.configurations || []).forEach((c) => chips.push({ key: 'configurations', value: c, label: c.replace('BHK_', '').replace('RK_', '') + (c.startsWith('RK') ? ' RK' : ' BHK').replace('5_PLUS', '5+') }));
  (filters.furnishingTypes || []).forEach((f) => chips.push({
    key: 'furnishingTypes',
    value: f,
    label: f === 'FULLY_FURNISHED' ? 'Fully furnished' : f === 'SEMI_FURNISHED' ? 'Semi-furnished' : 'Unfurnished',
  }));
  (filters.propertyTypes || []).forEach((p) => chips.push({
    key: 'propertyTypes',
    value: p,
    label: p.replace('_', ' ').toLowerCase().replace(/^\w/, (ch) => ch.toUpperCase()),
  }));
  if (filters.availableNow) chips.push({ key: 'availableNow', label: 'Available now' });
  if (filters.availableBy) chips.push({ key: 'availableBy', label: `By ${filters.availableBy}` });
  (filters.amenities || []).forEach((a) => chips.push({
    key: 'amenities',
    value: a,
    label: a.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (ch) => ch.toUpperCase()),
  }));
  if (filters.brokerageFree) chips.push({ key: 'brokerageFree', label: 'No brokerage' });
  if (filters.negotiable) chips.push({ key: 'negotiable', label: 'Negotiable' });
  for (const [k, label] of [
    ['foodPreference', 'Food'],
    ['smokingPolicy', 'Smoking'],
    ['drinkingPolicy', 'Drinking'],
    ['petPolicy', 'Pets'],
    ['guestPolicy', 'Guests'],
    ['cleanlinessPreference', 'Cleanliness'],
    ['sleepSchedule', 'Sleep'],
  ]) {
    if (filters[k]) {
      chips.push({
        key: k,
        label: `${label}: ${filters[k].replace(/_/g, ' ').toLowerCase()}`,
      });
    }
  }
  return chips;
}

export function removeChipFromFilters(filters, chip) {
  const next = { ...filters };
  if (chip.key === 'city') {
    next.city = '';
    next.localities = [];
    next.locationMode = 'ALL_CITIES';
    return next;
  }
  if (chip.key === 'budget') {
    next.minimumRent = '';
    next.maximumRent = '';
    return next;
  }
  if (chip.value !== undefined && Array.isArray(next[chip.key])) {
    next[chip.key] = next[chip.key].filter((item) => item !== chip.value);
    return next;
  }
  if (typeof next[chip.key] === 'boolean') {
    next[chip.key] = false;
    return next;
  }
  next[chip.key] = '';
  return next;
}

export function clearNonLocationFilters(filters) {
  return {
    ...EMPTY_FILTERS,
    city: filters.city || '',
    locationMode: filters.city ? '' : filters.locationMode || 'ALL_CITIES',
    localities: filters.city ? [...(filters.localities || [])] : [],
    sort: filters.sort || 'RECOMMENDED',
  };
}
