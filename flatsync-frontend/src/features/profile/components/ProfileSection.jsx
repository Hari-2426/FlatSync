import { Pencil } from 'lucide-react';
import { Button } from '../../../components/ui/Button';

export function ProfileSection({
  id,
  title,
  description,
  isEditing = false,
  canEdit = true,
  onEdit,
  children,
}) {
  return (
    <section id={id} className="pf-card">
      <div className="pf-card__header">
        <div>
          <h3 className="pf-card__title">{title}</h3>
          {description && <p className="pf-card__desc">{description}</p>}
        </div>
        {canEdit && !isEditing && (
          <Button variant="secondary" size="sm" onClick={onEdit}>
            <Pencil size={13} strokeWidth={1.9} />
            <span>Edit</span>
          </Button>
        )}
      </div>
      {children}
    </section>
  );
}
