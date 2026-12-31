import { normalizeCityInput } from '../../location/utils/locationNormalizer';
import { formatEnumLabel, formatIntentLabel, formatRoomPref } from './flatmateFormatters';

export const EMPTY_FLATMATE_FILTERS = {
  search: '',
  city: '',
  locationMode: '',
  localities: [],
  intent: '',
  minimumBudget: '',
  maximumBudget: '',
  roomPreference: '',
  availableNow: false,
  moveInWithinDays: '',
  moveInBy: '',
  occupation: '',
  foodPreference: '',
  smoking: '',
  drinking: '',
  cleanliness: '',
  sleepSchedule: '',
  petPreference: '',
  workingMode: '',
  sort: 'BEST_MATCH',
};

export const FLATMATE_BUDGET_PRESETS = [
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

const SORT_SET = new Set(['BEST_MATCH', 'BUDGET_ASC', 'BUDGET_DESC', 'EARLIEST_MOVE_IN', 'NEWEST']);
const INTENT_SET = new Set(['HAS_FLAT', 'NEEDS_ROOM', 'SEARCH_TOGETHER']);

export function parseFlatmateFilters(sp) {
  const rawMode = sp.get('locationMode') || '';
  const rawCity = sp.get('city') || '';
  const isAll = rawMode === 'ALL_CITIES';
  const rawSort = sp.get('sort') || 'BEST_MATCH';
  const rawIntent = sp.get('intent') || '';

  return {
    ...EMPTY_FLATMATE_FILTERS,
    search: sp.get('search') || '',
    city: isAll ? '' : rawCity ? normalizeCityInput(rawCity) : '',
    locationMode: isAll ? 'ALL_CITIES' : '',
    localities: isAll ? [] : sp.getAll('localities').filter(Boolean),
    intent: INTENT_SET.has(rawIntent) ? rawIntent : '',
    minimumBudget: sp.get('minimumBudget') || '',
    maximumBudget: sp.get('maximumBudget') || '',
    roomPreference: sp.get('roomPreference') || '',
    availableNow: sp.get('availableNow') === 'true',
    moveInWithinDays: sp.get('moveInWithinDays') || '',
    moveInBy: sp.get('moveInBy') || '',
    occupation: sp.get('occupation') || '',
    foodPreference: sp.get('foodPreference') || '',
    smoking: sp.get('smoking') || '',
    drinking: sp.get('drinking') || '',
    cleanliness: sp.get('cleanliness') || '',
    sleepSchedule: sp.get('sleepSchedule') || '',
    petPreference: sp.get('petPreference') || '',
    workingMode: sp.get('workingMode') || '',
    sort: SORT_SET.has(rawSort) ? rawSort : 'BEST_MATCH',
  };
}

export function serializeFlatmateFilters(filters) {
  const sp = new URLSearchParams();
  if (filters.search) sp.set('search', filters.search);
  if (filters.locationMode === 'ALL_CITIES' || !filters.city) {
    if (filters.locationMode === 'ALL_CITIES') sp.set('locationMode', 'ALL_CITIES');
  } else {
    sp.set('city', normalizeCityInput(filters.city));
    (filters.localities || []).forEach((v) => sp.append('localities', v));
  }
  if (filters.intent) sp.set('intent', filters.intent);
  if (filters.minimumBudget) sp.set('minimumBudget', String(filters.minimumBudget));
  if (filters.maximumBudget) sp.set('maximumBudget', String(filters.maximumBudget));
  if (filters.roomPreference) sp.set('roomPreference', filters.roomPreference);
  if (filters.availableNow) sp.set('availableNow', 'true');
  if (filters.moveInWithinDays) sp.set('moveInWithinDays', String(filters.moveInWithinDays));
  if (filters.moveInBy) sp.set('moveInBy', filters.moveInBy);
  for (const k of [
    'occupation',
    'foodPreference',
    'smoking',
    'drinking',
    'cleanliness',
    'sleepSchedule',
    'petPreference',
    'workingMode',
  ]) {
    if (filters[k]) sp.set(k, filters[k]);
  }
  if (filters.sort && filters.sort !== 'BEST_MATCH') sp.set('sort', filters.sort);
  return sp;
}

export function countFlatmateAdvancedFilters(f) {
  let n = 0;
  if (f.minimumBudget) n += 1;
  if (f.maximumBudget) n += 1;
  n += (f.localities || []).length;
  if (f.roomPreference) n += 1;
  if (f.availableNow) n += 1;
  if (f.moveInWithinDays) n += 1;
  if (f.moveInBy) n += 1;
  for (const k of [
    'occupation',
    'foodPreference',
    'smoking',
    'drinking',
    'cleanliness',
    'sleepSchedule',
    'petPreference',
    'workingMode',
  ]) {
    if (f[k]) n += 1;
  }
  return n;
}

export function buildFlatmateChips(f) {
  const chips = [];
  if (f.city) chips.push({ key: 'city', label: f.city });
  (f.localities || []).forEach((loc) => chips.push({ key: 'localities', value: loc, label: loc }));
  if (f.intent) chips.push({ key: 'intent', label: formatIntentLabel(f.intent) });
  if (f.minimumBudget && f.maximumBudget) {
    chips.push({
      key: 'budget',
      label: `₹${Number(f.minimumBudget).toLocaleString('en-IN')}–₹${Number(f.maximumBudget).toLocaleString('en-IN')}`,
    });
  } else if (f.maximumBudget) {
    chips.push({ key: 'maximumBudget', label: `Up to ₹${Number(f.maximumBudget).toLocaleString('en-IN')}` });
  } else if (f.minimumBudget) {
    chips.push({ key: 'minimumBudget', label: `From ₹${Number(f.minimumBudget).toLocaleString('en-IN')}` });
  }
  if (f.roomPreference) chips.push({ key: 'roomPreference', label: formatRoomPref(f.roomPreference) });
  if (f.availableNow) chips.push({ key: 'availableNow', label: 'Available now' });
  if (f.moveInWithinDays) chips.push({ key: 'moveInWithinDays', label: `Within ${f.moveInWithinDays} days` });
  if (f.moveInBy) chips.push({ key: 'moveInBy', label: `By ${f.moveInBy}` });
  for (const [k, prefix] of [
    ['occupation', 'Occupation'],
    ['foodPreference', 'Food'],
    ['smoking', 'Smoking'],
    ['drinking', 'Drinking'],
    ['cleanliness', 'Cleanliness'],
    ['sleepSchedule', 'Sleep'],
    ['petPreference', 'Pets'],
    ['workingMode', 'Work'],
  ]) {
    if (f[k]) chips.push({ key: k, label: `${prefix}: ${formatEnumLabel(f[k])}` });
  }
  return chips;
}

export function removeFlatmateChip(filters, chip) {
  const next = { ...filters };
  if (chip.key === 'city') {
    next.city = '';
    next.localities = [];
    next.locationMode = 'ALL_CITIES';
    return next;
  }
  if (chip.key === 'budget') {
    next.minimumBudget = '';
    next.maximumBudget = '';
    return next;
  }
  if (chip.value !== undefined && Array.isArray(next[chip.key])) {
    next[chip.key] = next[chip.key].filter((x) => x !== chip.value);
    return next;
  }
  if (typeof next[chip.key] === 'boolean') {
    next[chip.key] = false;
    return next;
  }
  next[chip.key] = '';
  return next;
}
