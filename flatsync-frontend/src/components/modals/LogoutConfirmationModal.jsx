import { LogOut } from 'lucide-react';
import { ConfirmationModal } from './ConfirmationModal';

export function LogoutConfirmationModal({
  isOpen,
  hasUnsavedChanges = false,
  isLoggingOut = false,
  error = '',
  onCancel,
  onConfirm,
}) {
  return (
    <ConfirmationModal
      isOpen={isOpen}
      icon={<LogOut size={24} strokeWidth={1.9} />}
      iconTone="danger"
      title="Log out of FlatSync?"
      description="Are you sure you want to log out of your account? You can log back in anytime."
      warningMessage={hasUnsavedChanges ? 'Your unsaved changes will be lost.' : ''}
      errorMessage={error}
      cancelLabel="Cancel"
      confirmLabel="Log out"
      confirmLoading={isLoggingOut}
      defaultFocus="cancel"
      onCancel={onCancel}
      onConfirm={onConfirm}
    />
  );
}
