import { SearchX } from 'lucide-react';
import { Button } from '../../../components/ui/Button';

export function EmptyResults({
  title = 'No homes match your filters',
  description = 'Try increasing your budget or removing a few filters.',
  primaryLabel = 'Clear filters',
  secondaryLabel = 'Browse all flats',
  onPrimary,
  onSecondary,
}) {
  return (
    <div className="fd-empty">
      <div className="fd-empty__icon" aria-hidden="true">
        <SearchX size={26} strokeWidth={1.7} />
      </div>
      <h2 className="fd-empty__title">{title}</h2>
      <p className="fd-empty__desc">{description}</p>
      <div className="fd-empty__actions">
        {onPrimary && (
          <Button variant="primary" size="sm" onClick={onPrimary}>
            {primaryLabel}
          </Button>
        )}
        {onSecondary && (
          <Button variant="secondary" size="sm" onClick={onSecondary}>
            {secondaryLabel}
          </Button>
        )}
      </div>
    </div>
  );
}
