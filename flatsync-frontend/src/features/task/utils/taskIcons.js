import {
  Bed,
  ChefHat,
  ClipboardList,
  CookingPot,
  Droplets,
  GlassWater,
  Package,
  Receipt,
  Shirt,
  ShoppingCart,
  Sofa,
  Trash2,
  Utensils,
  Wrench,
  Zap,
} from 'lucide-react';

export const CATEGORY_ICON_MAP = {
  KITCHEN_CLEANING: CookingPot,
  BATHROOM_CLEANING: Droplets,
  LIVING_ROOM_CLEANING: Sofa,
  BEDROOM_CLEANING: Bed,
  GARBAGE_DISPOSAL: Trash2,
  GROCERY_SHOPPING: ShoppingCart,
  COOKING: ChefHat,
  DISHWASHING: Utensils,
  LAUNDRY: Shirt,
  WATER_MANAGEMENT: GlassWater,
  ELECTRICITY_RESPONSIBILITIES: Zap,
  RENT_AND_BILL_REMINDERS: Receipt,
  MAINTENANCE: Wrench,
  HOUSEHOLD_SUPPLIES: Package,
  OTHER: ClipboardList,
};

export const TASK_CATEGORIES = [
  { code: 'KITCHEN_CLEANING', label: 'Kitchen cleaning' },
  { code: 'BATHROOM_CLEANING', label: 'Bathroom cleaning' },
  { code: 'LIVING_ROOM_CLEANING', label: 'Living room cleaning' },
  { code: 'BEDROOM_CLEANING', label: 'Bedroom cleaning' },
  { code: 'GARBAGE_DISPOSAL', label: 'Garbage disposal' },
  { code: 'GROCERY_SHOPPING', label: 'Grocery shopping' },
  { code: 'COOKING', label: 'Cooking' },
  { code: 'DISHWASHING', label: 'Dishwashing' },
  { code: 'LAUNDRY', label: 'Laundry' },
  { code: 'WATER_MANAGEMENT', label: 'Water management' },
  { code: 'ELECTRICITY_RESPONSIBILITIES', label: 'Electricity responsibilities' },
  { code: 'RENT_AND_BILL_REMINDERS', label: 'Rent and bill reminders' },
  { code: 'MAINTENANCE', label: 'Maintenance' },
  { code: 'HOUSEHOLD_SUPPLIES', label: 'Household supplies' },
  { code: 'OTHER', label: 'Other' },
];

export const QUICK_TASK_SUGGESTIONS = [
  'Clean the kitchen',
  'Take out garbage',
  'Buy groceries',
  'Clean bathroom',
  'Refill drinking water',
  'Wash dishes',
  'Sweep living room',
  'Pay electricity bill',
];

export function getTaskCategoryIcon(code) {
  return CATEGORY_ICON_MAP[code] || ClipboardList;
}

export function formatDueDateTime(iso) {
  if (!iso) return 'No due date';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  const now = new Date();
  const startToday = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  const startTarget = new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime();
  const diffDays = Math.round((startTarget - startToday) / 86400000);
  const time = d.toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit', hour12: true });
  if (diffDays === 0) return `Today, ${time}`;
  if (diffDays === 1) return `Tomorrow, ${time}`;
  if (diffDays === -1) return `Yesterday, ${time}`;
  const dateStr = d.toLocaleDateString('en-IN', { day: 'numeric', month: 'short' });
  return `${dateStr}, ${time}`;
}

export function groupTasksForList(tasks = []) {
  const now = new Date();
  const startToday = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  const startTomorrow = startToday + 86400000;
  const startDayAfter = startTomorrow + 86400000;

  const groups = {
    overdue: [],
    today: [],
    tomorrow: [],
    upcoming: [],
    completed: [],
  };

  for (const t of tasks) {
    if (t.status === 'COMPLETED') {
      groups.completed.push(t);
    } else if (t.overdue) {
      groups.overdue.push(t);
    } else if (!t.dueAt) {
      groups.upcoming.push(t);
    } else {
      const ts = new Date(t.dueAt).getTime();
      if (ts < startTomorrow) groups.today.push(t);
      else if (ts < startDayAfter) groups.tomorrow.push(t);
      else groups.upcoming.push(t);
    }
  }
  return [
    { id: 'overdue', label: 'Overdue', items: groups.overdue },
    { id: 'today', label: 'Today', items: groups.today },
    { id: 'tomorrow', label: 'Tomorrow', items: groups.tomorrow },
    { id: 'upcoming', label: 'Upcoming', items: groups.upcoming },
    { id: 'completed', label: 'Completed', items: groups.completed },
  ].filter((g) => g.items.length > 0);
}

export function toLocalDateInputValue(date = new Date()) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function combineLocalDateTimeToIso(dateStr, timeStr = '20:00') {
  if (!dateStr) return null;
  const [y, m, d] = dateStr.split('-').map(Number);
  const [hh, mm] = (timeStr || '20:00').split(':').map(Number);
  return new Date(y, (m || 1) - 1, d || 1, hh || 20, mm || 0, 0).toISOString();
}
