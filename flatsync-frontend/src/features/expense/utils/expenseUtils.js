import {
  Armchair,
  Droplets,
  Flame,
  Hammer,
  Home,
  Package,
  Receipt,
  ShoppingCart,
  Sparkles,
  Tv,
  Utensils,
  Wifi,
  Wrench,
  Zap,
} from 'lucide-react';

export const EXPENSE_CATEGORIES = [
  { code: 'RENT', label: 'Rent', icon: Home },
  { code: 'GROCERIES', label: 'Groceries', icon: ShoppingCart },
  { code: 'ELECTRICITY', label: 'Electricity', icon: Zap },
  { code: 'WATER', label: 'Water', icon: Droplets },
  { code: 'INTERNET', label: 'Internet', icon: Wifi },
  { code: 'GAS', label: 'Gas', icon: Flame },
  { code: 'MAINTENANCE', label: 'Maintenance', icon: Wrench },
  { code: 'HOUSEKEEPING', label: 'Housekeeping', icon: Sparkles },
  { code: 'FOOD_AND_DINING', label: 'Food and dining', icon: Utensils },
  { code: 'HOUSEHOLD_SUPPLIES', label: 'Household supplies', icon: Package },
  { code: 'REPAIRS', label: 'Repairs', icon: Hammer },
  { code: 'FURNITURE', label: 'Furniture', icon: Armchair },
  { code: 'ENTERTAINMENT', label: 'Entertainment', icon: Tv },
  { code: 'OTHER', label: 'Other', icon: Receipt },
];

export function getExpenseCategoryIcon(code) {
  return EXPENSE_CATEGORIES.find((c) => c.code === code)?.icon || Receipt;
}

export function suggestCategoryFromTitle(title = '') {
  const t = title.toLowerCase();
  if (/wifi|broadband|internet|airtel|jio/.test(t)) return 'INTERNET';
  if (/rent|lease/.test(t)) return 'RENT';
  if (/electric|power|bescom|current/.test(t)) return 'ELECTRICITY';
  if (/water|can|bisleri/.test(t)) return 'WATER';
  if (/gas|cylinder|lpg/.test(t)) return 'GAS';
  if (/grocer|veg|milk|dmart|blinkit|zepto|bigbasket/.test(t)) return 'GROCERIES';
  if (/dinner|lunch|food|swiggy|zomato|breakfast/.test(t)) return 'FOOD_AND_DINING';
  if (/maid|clean|housekeep/.test(t)) return 'HOUSEKEEPING';
  if (/repair|plumb|fix/.test(t)) return 'REPAIRS';
  if (/sofa|chair|table|bed|furnit/.test(t)) return 'FURNITURE';
  if (/netflix|prime|movie|tv/.test(t)) return 'ENTERTAINMENT';
  if (/maint|society/.test(t)) return 'MAINTENANCE';
  return null;
}

export function formatINR(amount, { showSign = false } = {}) {
  const n = Number(amount || 0);
  const abs = Math.abs(n);
  const hasDecimals = Math.abs(abs - Math.round(abs)) > 0.001;
  const formatted = new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: hasDecimals ? 2 : 0,
    maximumFractionDigits: hasDecimals ? 2 : 0,
  }).format(abs);
  if (showSign) {
    if (n > 0) return `+${formatted}`;
    if (n < 0) return `-${formatted}`;
  }
  return n < 0 ? `-${formatted}` : formatted;
}

export function groupExpensesByDate(items = []) {
  const now = new Date();
  const todayStr = now.toISOString().slice(0, 10);
  const y = new Date(now.getTime() - 86400000).toISOString().slice(0, 10);
  const curMonth = todayStr.slice(0, 7);

  const buckets = {
    today: [],
    yesterday: [],
    earlierMonth: [],
    previous: [],
  };
  for (const it of items) {
    const d = it.expenseDate || '';
    if (d === todayStr) buckets.today.push(it);
    else if (d === y) buckets.yesterday.push(it);
    else if (d.slice(0, 7) === curMonth) buckets.earlierMonth.push(it);
    else buckets.previous.push(it);
  }
  return [
    { id: 'today', label: 'Today', items: buckets.today },
    { id: 'yesterday', label: 'Yesterday', items: buckets.yesterday },
    { id: 'earlier', label: 'Earlier this month', items: buckets.earlierMonth },
    { id: 'previous', label: 'Previous dates', items: buckets.previous },
  ].filter((g) => g.items.length > 0);
}

export function generateIdempotencyKey(prefix = 'op') {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
}
