import { Users } from 'lucide-react';
import { Button } from '../../../components/ui/Button';

export function FlatmateEmptyState({
  icon: Icon = Users,
  title,
  description,
  primaryLabel,
  onPrimary,
  secondaryLabel,
  onSecondary,
}) {
  return (
    <div className="fm-empty">
      <div className="fm-empty__icon" aria-hidden="true">
        <Icon size={24} strokeWidth={1.7} />
      </div>
      <h2 className="fm-empty__title">{title}</h2>
      {description && <p className="fm-empty__desc">{description}</p>}
      {(primaryLabel || secondaryLabel) && (
        <div className="fm-empty__actions">
          {primaryLabel && onPrimary && (
            <Button variant="primary" size="sm" onClick={onPrimary}>
              {primaryLabel}
            </Button>
          )}
          {secondaryLabel && onSecondary && (
            <Button variant="secondary" size="sm" onClick={onSecondary}>
              {secondaryLabel}
            </Button>
          )}
        </div>
      )}
    </div>
  );
}
