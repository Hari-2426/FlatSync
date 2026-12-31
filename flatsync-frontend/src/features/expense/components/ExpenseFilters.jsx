import { Search } from 'lucide-react';
import { EXPENSE_CATEGORIES } from '../utils/expenseUtils';

export function ExpenseFilters({ filters, members = [], onChange, onClear }) {
  const upd = (patch) => onChange?.({ ...filters, ...patch });
  const hasAny = Boolean(
    filters.search || filters.month || filters.category || filters.memberUserId
      || filters.fromDate || filters.toDate || filters.mineOnly || filters.includeReversed
  );

  return (
    <div className="ex-filters">
      <div className="ex-search-wrap">
        <Search size={15} className="ex-search-icon" aria-hidden="true" />
        <input
          type="text"
          className="ex-search-input"
          placeholder="Search expenses..."
          value={filters.search || ''}
          onChange={(e) => upd({ search: e.target.value })}
        />
      </div>

      <div className="ex-filter-controls">
        <input
          type="month"
          className="ex-select"
          aria-label="Filter by month"
          value={filters.month || ''}
          onChange={(e) => upd({ month: e.target.value })}
        />

        <select className="ex-select" aria-label="Filter by category" value={filters.category || ''} onChange={(e) => upd({ category: e.target.value })}>
          <option value="">All categories</option>
          {EXPENSE_CATEGORIES.map((c) => <option key={c.code} value={c.code}>{c.label}</option>)}
        </select>

        <select className="ex-select" aria-label="Filter by member" value={filters.memberUserId || ''} onChange={(e) => upd({ memberUserId: e.target.value })}>
          <option value="">All members</option>
          {members.map((m) => <option key={m.userId} value={m.userId}>{m.displayName}</option>)}
        </select>

        <button
          type="button"
          className={`ex-toggle-chip ${filters.mineOnly ? 'is-active' : ''}`}
          onClick={() => upd({ mineOnly: !filters.mineOnly })}
        >
          My expenses
        </button>

        <button
          type="button"
          className={`ex-toggle-chip ${filters.includeReversed ? 'is-active' : ''}`}
          onClick={() => upd({ includeReversed: !filters.includeReversed })}
        >
          Show reversed
        </button>

        {hasAny && (
          <button type="button" className="ex-link-btn" onClick={onClear}>Clear filters</button>
        )}
      </div>
    </div>
  );
}
