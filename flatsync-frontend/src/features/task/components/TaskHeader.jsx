import { Plus } from 'lucide-react';

export function TaskHeader({ householdName, onAddTask }) {
  return (
    <header className="tk-header">
      <div>
        <h1 className="tk-header__title">Tasks</h1>
        {householdName && <p className="tk-header__sub">{householdName}</p>}
      </div>
      <button type="button" className="tk-btn-primary" onClick={onAddTask}>
        <Plus size={16} strokeWidth={2.2} />
        <span>Add task</span>
      </button>
    </header>
  );
}
