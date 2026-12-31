/**
 * Curated Indian cities, state auto-resolution, alias normalization, and
 * popular locality suggestions for Step 2 (Location & Rent).
 * Manual entry is always allowed when a city or locality isn't listed.
 */
export const CITY_DIRECTORY = [
  {
    city: 'Hyderabad',
    state: 'Telangana',
    aliases: ['hyd', 'secunderabad'],
    localities: [
      'Gachibowli',
      'Madhapur',
      'HITEC City',
      'Kondapur',
      'Kukatpally',
      'Banjara Hills',
      'Jubilee Hills',
      'Manikonda',
      'Miyapur',
      'Begumpet',
      'Ameerpet',
      'Tolichowki',
      'Nallagandla',
      'LB Nagar',
    ],
  },
  {
    city: 'Bengaluru',
    state: 'Karnataka',
    aliases: ['bangalore', 'blr'],
    localities: [
      'Indiranagar',
      'Koramangala',
      'HSR Layout',
      'BTM Layout',
      'Whitefield',
      'Bellandur',
      'Marathahalli',
      'Electronic City',
      'JP Nagar',
      'Jayanagar',
      'Hebbal',
      'MG Road',
      'Sarjapur Road',
      'Yelahanka',
    ],
  },
  {
    city: 'Mumbai',
    state: 'Maharashtra',
    aliases: ['bombay'],
    localities: [
      'Andheri West',
      'Andheri East',
      'Bandra West',
      'Powai',
      'Lower Parel',
      'Malad West',
      'Goregaon',
      'Borivali',
      'Chembur',
      'Dadar',
      'Kandivali',
      'Thane West',
    ],
  },
  {
    city: 'Pune',
    state: 'Maharashtra',
    aliases: ['poona'],
    localities: [
      'Hinjewadi',
      'Wakad',
      'Baner',
      'Kothrud',
      'Viman Nagar',
      'Kharadi',
      'Magarpatta',
      'Hadapsar',
      'Aundh',
      'Koregaon Park',
      'Balewadi',
    ],
  },
  {
    city: 'Chennai',
    state: 'Tamil Nadu',
    aliases: ['madras'],
    localities: [
      'OMR',
      'Velachery',
      'Adyar',
      'T. Nagar',
      'Anna Nagar',
      'Thoraipakkam',
      'Guindy',
      'Porur',
      'Sholinganallur',
      'Besant Nagar',
    ],
  },
  {
    city: 'Delhi',
    state: 'Delhi',
    aliases: ['new delhi', 'delhi ncr'],
    localities: [
      'Hauz Khas',
      'Saket',
      'Malviya Nagar',
      'Lajpat Nagar',
      'Dwarka',
      'Rohini',
      'Pitampura',
      'Laxmi Nagar',
      'Vasant Kunj',
      'Janakpuri',
    ],
  },
  {
    city: 'Gurugram',
    state: 'Haryana',
    aliases: ['gurgaon'],
    localities: [
      'DLF Phase 1',
      'DLF Phase 3',
      'Cyber City',
      'Golf Course Road',
      'Sohna Road',
      'Sector 56',
      'Sector 49',
      'Sector 43',
      'Sushant Lok',
    ],
  },
  {
    city: 'Noida',
    state: 'Uttar Pradesh',
    aliases: ['greater noida'],
    localities: [
      'Sector 62',
      'Sector 18',
      'Sector 137',
      'Sector 75',
      'Sector 76',
      'Sector 50',
      'Sector 15',
      'Noida Extension',
    ],
  },
  {
    city: 'Kolkata',
    state: 'West Bengal',
    aliases: ['calcutta'],
    localities: [
      'Salt Lake',
      'New Town',
      'Ballygunge',
      'Park Street',
      'Jadavpur',
      'Behala',
      'Tollygunge',
      'Dum Dum',
    ],
  },
  {
    city: 'Ahmedabad',
    state: 'Gujarat',
    aliases: ['amdavad'],
    localities: ['SG Highway', 'Navrangpura', 'Satellite', 'Bodakdev', 'Prahlad Nagar', 'Vastrapur', 'Bopal'],
  },
  {
    city: 'Kochi',
    state: 'Kerala',
    aliases: ['cochin'],
    localities: ['Kakkanad', 'Infopark', 'Edappally', 'Vyttila', 'Panampilly Nagar', 'Aluva'],
  },
  {
    city: 'Jaipur',
    state: 'Rajasthan',
    aliases: [],
    localities: ['Malviya Nagar', 'Vaishali Nagar', 'C-Scheme', 'Mansarovar', 'Jagatpura', 'Tonk Road'],
  },
  {
    city: 'Indore',
    state: 'Madhya Pradesh',
    aliases: [],
    localities: ['Vijay Nagar', 'Palasia', 'Bhawarkua', 'AB Road', 'Nipania'],
  },
  {
    city: 'Chandigarh',
    state: 'Chandigarh',
    aliases: ['mohali'],
    localities: ['Sector 17', 'Sector 22', 'Sector 35', 'Sector 44', 'Mohali Phase 7', 'Zirakpur'],
  },
  {
    city: 'Coimbatore',
    state: 'Tamil Nadu',
    aliases: ['kovai'],
    localities: ['Peelamedu', 'RS Puram', 'Gandhipuram', 'Saravanampatti', 'Race Course'],
  },
  {
    city: 'Visakhapatnam',
    state: 'Andhra Pradesh',
    aliases: ['vizag'],
    localities: ['Madhurawada', 'MVP Colony', 'Rushikonda', 'Seethammadhara', 'Gajuwaka', 'Dwaraka Nagar'],
  },
];

export const CITY_NAMES = CITY_DIRECTORY.map((c) => c.city);

/**
 * Normalizes common city aliases (e.g. Bangalore -> Bengaluru, Gurgaon -> Gurugram)
 * and resolves the corresponding state when known.
 */
export function resolveCityEntry(input) {
  const q = (input || '').trim().toLowerCase();
  if (!q) return null;
  return (
    CITY_DIRECTORY.find(
      (entry) =>
        entry.city.toLowerCase() === q || entry.aliases.some((alias) => alias.toLowerCase() === q)
    ) || null
  );
}

export function normalizeCityName(input) {
  const raw = (input || '').trim();
  if (!raw) return '';
  const match = resolveCityEntry(raw);
  return match ? match.city : raw;
}

export function resolveStateForCity(input) {
  const match = resolveCityEntry(input);
  return match ? match.state : '';
}

export function getSuggestedLocalities(cityInput) {
  const match = resolveCityEntry(cityInput);
  return match ? match.localities : [];
}

export function searchCities(query) {
  const q = (query || '').trim().toLowerCase();
  if (!q) return CITY_DIRECTORY.slice(0, 10);
  return CITY_DIRECTORY.filter(
    (entry) =>
      entry.city.toLowerCase().includes(q) ||
      entry.aliases.some((alias) => alias.toLowerCase().includes(q))
  );
}
