import { Trash2 } from 'lucide-react';
import { ConfirmationModal } from './ConfirmationModal';

export function RemoveAvatarModal({ isOpen, isRemoving = false, error = '', onCancel, onConfirm }) {
  return (
    <ConfirmationModal
      isOpen={isOpen}
      icon={<Trash2 size={22} strokeWidth={1.9} />}
      iconTone="danger"
      title="Remove profile picture?"
      description="Your current photo will be permanently removed and replaced with your initials."
      errorMessage={error}
      cancelLabel="Cancel"
      confirmLabel="Remove photo"
      confirmLoading={isRemoving}
      defaultFocus="cancel"
      onCancel={onCancel}
      onConfirm={onConfirm}
    />
  );
}
