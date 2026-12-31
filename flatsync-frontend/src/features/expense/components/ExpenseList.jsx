import { groupExpensesByDate } from '../utils/expenseUtils';
import { ExpenseItem } from './ExpenseItem';

export function ExpenseList({ items = [], loading, hasMore, onLoadMore, onOpen, onAdd }) {
  if (loading && items.length === 0) {
    return (
      <div className="ex-skel-list" aria-busy="true">
        <div className="ex-skel-row" />
        <div className="ex-skel-row" />
        <div className="ex-skel-row" />
      </div>
    );
  }
  if (items.length === 0) {
    return (
      <div className="ex-empty-box">
        <p className="ex-empty-box__title">No expenses recorded yet</p>
        <p className="ex-empty-box__desc">Add your first shared bill, rent, or grocery purchase to split it fairly.</p>
        {onAdd && (
          <button type="button" className="ex-btn-secondary" onClick={onAdd}>Add expense</button>
        )}
      </div>
    );
  }

  const groups = groupExpensesByDate(items);

  return (
    <div className="ex-groups">
      {groups.map((g) => (
        <section key={g.id} className="ex-group">
          <h3 className="ex-group__head">{g.label}</h3>
          <div className="ex-list">
            {g.items.map((it) => (
              <ExpenseItem key={it.id} expense={it} onOpen={onOpen} />
            ))}
          </div>
        </section>
      ))}
      {hasMore && (
        <button type="button" className="ex-btn-secondary-sm ex-load-more" onClick={onLoadMore}>
          Load more
        </button>
      )}
    </div>
  );
}
