const inrFormatter0 = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 0,
});

const inrFormatter2 = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

export function formatINR(value) {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) return '₹0';
  const abs = Math.abs(num);
  const hasDecimals = Math.abs(abs - Math.round(abs)) > 0.001;
  return hasDecimals ? inrFormatter2.format(abs) : inrFormatter0.format(abs);
}

export function formatSignedPercent(value) {
  const num = Number(value);
  if (!Number.isFinite(num)) return null;
  const rounded = Math.abs(num).toFixed(2).replace(/\.00$/, '');
  if (num > 0) return { text: `${rounded}%`, direction: 'up', signed: `+${rounded}%` };
  if (num < 0) return { text: `${rounded}%`, direction: 'down', signed: `-${rounded}%` };
  return { text: '0%', direction: 'flat', signed: '0%' };
}

export function addDaysIso(isoDate, deltaDays) {
  if (!isoDate) return null;
  const [y, m, d] = isoDate.split('-').map(Number);
  const dt = new Date(Date.UTC(y, m - 1, d + deltaDays));
  return dt.toISOString().slice(0, 10);
}

export function formatAxisInr(value) {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num) || num === 0) return '₹0';
  if (num >= 100000) return `₹${(num / 100000).toFixed(num % 100000 === 0 ? 0 : 1)}L`;
  if (num >= 1000) return `₹${(num / 1000).toFixed(num % 1000 === 0 ? 0 : 1)}k`;
  return `₹${Math.round(num)}`;
}
