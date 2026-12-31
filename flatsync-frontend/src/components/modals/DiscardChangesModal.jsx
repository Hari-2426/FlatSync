import { AlertTriangle } from 'lucide-react';
import { ConfirmationModal } from './ConfirmationModal';

export function DiscardChangesModal({ isOpen, onKeepEditing, onDiscard }) {
  return (
    <ConfirmationModal
      isOpen={isOpen}
      icon={<AlertTriangle size={24} strokeWidth={1.9} />}
      iconTone="warning"
      title="Discard changes?"
      description="You have unsaved changes. Leaving now will discard your edits."
      cancelLabel="Keep editing"
      confirmLabel="Discard changes"
      defaultFocus="cancel"
      onCancel={onKeepEditing}
      onConfirm={onDiscard}
    />
  );
}
