/**
 * Client-side location normalization utilities.
 * Mirrors backend Flyway V8 city aliases for instant, conflict-free UX.
 */
export const CITY_ALIASES = {
  bangalore: 'Bengaluru',
  blr: 'Bengaluru',
  bengalooru: 'Bengaluru',
  gurgaon: 'Gurugram',
  bombay: 'Mumbai',
  madras: 'Chennai',
  calcutta: 'Kolkata',
  poona: 'Pune',
  cochin: 'Kochi',
  vizag: 'Visakhapatnam',
  trivandrum: 'Thiruvananthapuram',
  mysore: 'Mysuru',
  mangalore: 'Mangaluru',
  baroda: 'Vadodara',
  benaras: 'Varanasi',
  banaras: 'Varanasi',
  allahabad: 'Prayagraj',
  secunderabad: 'Hyderabad',
};

export function cleanLocationText(raw) {
  if (typeof raw !== 'string') return '';
  return raw.trim().replace(/\s+/g, ' ');
}

export function normalizeCityInput(raw) {
  const cleaned = cleanLocationText(raw);
  if (!cleaned) return '';
  const mapped = CITY_ALIASES[cleaned.toLowerCase()];
  if (mapped) return mapped;
  return cleaned;
}

export function formatLocationDisplay({ locationMode, city, localities = [] } = {}) {
  if (locationMode === 'ALL_CITIES' || !city) {
    return 'All cities';
  }
  if (Array.isArray(localities) && localities.length === 1 && localities[0]) {
    return `${localities[0]}, ${city}`;
  }
  return city;
}

export function isSameCity(a, b) {
  const na = normalizeCityInput(a).toLowerCase();
  const nb = normalizeCityInput(b).toLowerCase();
  return Boolean(na && nb && na === nb);
}
