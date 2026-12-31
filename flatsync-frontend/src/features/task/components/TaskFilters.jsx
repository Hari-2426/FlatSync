import { Search } from 'lucide-react';
import { TASK_CATEGORIES } from '../utils/taskIcons';

export function TaskFilters({ filters, members = [], showMemberFilter = false, onChange }) {
  const update = (patch) => onChange?.({ ...filters, ...patch });

  return (
    <div className="tk-filters">
      <div className="tk-search-wrap">
        <Search size={15} className="tk-search-icon" aria-hidden="true" />
        <input
          type="text"
          className="tk-search-input"
          placeholder="Search tasks..."
          value={filters.search || ''}
          onChange={(e) => update({ search: e.target.value })}
        />
      </div>

      <div className="tk-filter-controls">
        <select
          className="tk-select"
          aria-label="Filter by category"
          value={filters.category || ''}
          onChange={(e) => update({ category: e.target.value })}
        >
          <option value="">All categories</option>
          {TASK_CATEGORIES.map((c) => (
            <option key={c.code} value={c.code}>{c.label}</option>
          ))}
        </select>

        <select
          className="tk-select"
          aria-label="Filter by priority"
          value={filters.priority || ''}
          onChange={(e) => update({ priority: e.target.value })}
        >
          <option value="">All priorities</option>
          <option value="HIGH">High priority</option>
          <option value="MEDIUM">Medium priority</option>
          <option value="LOW">Low priority</option>
        </select>

        {showMemberFilter && (
          <select
            className="tk-select"
            aria-label="Filter by member"
            value={filters.assigneeUserId || ''}
            onChange={(e) => update({ assigneeUserId: e.target.value })}
          >
            <option value="">All members</option>
            {members.map((m) => (
              <option key={m.userId} value={m.userId}>{m.displayName}</option>
            ))}
          </select>
        )}

        <select
          className="tk-select"
          aria-label="Sort tasks"
          value={filters.sort || 'DUE_ASC'}
          onChange={(e) => update({ sort: e.target.value })}
        >
          <option value="DUE_ASC">Due soonest</option>
          <option value="DUE_DESC">Due latest</option>
          <option value="PRIORITY_DESC">Highest priority</option>
          <option value="CREATED_DESC">Newest created</option>
        </select>

        <button
          type="button"
          className={`tk-toggle-chip ${filters.overdueOnly ? 'is-active' : ''}`}
          onClick={() => update({ overdueOnly: !filters.overdueOnly })}
        >
          Overdue
        </button>
      </div>
    </div>
  );
}
