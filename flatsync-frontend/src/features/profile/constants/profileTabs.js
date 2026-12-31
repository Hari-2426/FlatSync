import { Eye, House, Leaf, ShieldCheck, Target, UserRound } from 'lucide-react';

export const PROFILE_TABS = [
  { id: 'user-details', label: 'User Details', icon: UserRound },
  { id: 'purpose', label: 'Purpose & Preferences', icon: Target },
  { id: 'housing', label: 'Housing Preferences', icon: House, requiresDiscovery: true },
  { id: 'lifestyle', label: 'Lifestyle Preferences', icon: Leaf, requiresDiscovery: true },
  { id: 'privacy', label: 'Privacy & Visibility', icon: Eye },
  { id: 'security', label: 'Account & Security', icon: ShieldCheck },
];

export const DEFAULT_PROFILE_TAB = 'user-details';

export function resolveValidProfileTab(rawTab, requiresDiscovery) {
  const validIds = PROFILE_TABS
    .filter((t) => !t.requiresDiscovery || requiresDiscovery)
    .map((t) => t.id);

  if (rawTab && validIds.includes(rawTab)) {
    return rawTab;
  }
  return DEFAULT_PROFILE_TAB;
}

export const INDIAN_STATES_AND_UTS = [
  'Andhra Pradesh',
  'Arunachal Pradesh',
  'Assam',
  'Bihar',
  'Chhattisgarh',
  'Goa',
  'Gujarat',
  'Haryana',
  'Himachal Pradesh',
  'Jharkhand',
  'Karnataka',
  'Kerala',
  'Madhya Pradesh',
  'Maharashtra',
  'Manipur',
  'Meghalaya',
  'Mizoram',
  'Nagaland',
  'Odisha',
  'Punjab',
  'Rajasthan',
  'Sikkim',
  'Tamil Nadu',
  'Telangana',
  'Tripura',
  'Uttar Pradesh',
  'Uttarakhand',
  'West Bengal',
  'Andaman and Nicobar Islands',
  'Chandigarh',
  'Dadra and Nagar Haveli and Daman and Diu',
  'Delhi',
  'Jammu and Kashmir',
  'Ladakh',
  'Lakshadweep',
  'Puducherry',
];
