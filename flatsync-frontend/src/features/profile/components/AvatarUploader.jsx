import { useEffect, useRef, useState } from 'react';
import { Trash2, Upload } from 'lucide-react';
import { getUserInitials } from '../../authentication/utils/authUtils';
import { Button } from '../../../components/ui/Button';
import { RemoveAvatarModal } from '../../../components/modals/RemoveAvatarModal';
import { profileService } from '../services/profileService';
import { validateAvatarFile } from '../validators/profileValidators';

/**
 * Safe avatar management shared by My Profile and Onboarding Step 1:
 * - Select & preview locally BEFORE uploading
 * - Confirm Upload or Cancel selection
 * - Replace existing photo cleanly
 * - Confirm permanent removal via RemoveAvatarModal
 *
 * Accepts either:
 * - Profile mode: { fullName, currentAvatarSrc, hasServerImage, onUpdated }
 * - Onboarding mode: { fullName, profileImageUrl, onChangeUrl }
 */
export function AvatarUploader({
  fullName,
  currentAvatarSrc,
  hasServerImage,
  onUpdated,
  profileImageUrl,
  onChangeUrl,
}) {
  const inputRef = useRef(null);
  const [fetchedSrc, setFetchedSrc] = useState(null);
  const [stagedFile, setStagedFile] = useState(null);
  const [stagedPreviewUrl, setStagedPreviewUrl] = useState(null);
  const [isUploading, setIsUploading] = useState(false);
  const [isRemoveModalOpen, setIsRemoveModalOpen] = useState(false);
  const [isRemoving, setIsRemoving] = useState(false);
  const [error, setError] = useState('');
  const [removeError, setRemoveError] = useState('');

  const serverHasPhoto = hasServerImage ?? Boolean(profileImageUrl);

  // Only fetch authenticated Blob URL locally when caller didn't supply currentAvatarSrc
  useEffect(() => {
    if (currentAvatarSrc !== undefined || !profileImageUrl) {
      setFetchedSrc(null);
      return undefined;
    }

    let objectUrl = null;
    let cancelled = false;
    profileService
      .fetchAvatarObjectUrl(profileImageUrl)
      .then((url) => {
        if (!cancelled && url) {
          objectUrl = url;
          setFetchedSrc(url);
        }
      })
      .catch(() => {
        if (!cancelled) setFetchedSrc(null);
      });

    return () => {
      cancelled = true;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [currentAvatarSrc, profileImageUrl]);

  useEffect(() => () => {
    if (stagedPreviewUrl) URL.revokeObjectURL(stagedPreviewUrl);
  }, [stagedPreviewUrl]);

  const handleSelectFile = (event) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;

    const validationError = validateAvatarFile(file);
    if (validationError) {
      setError(validationError);
      return;
    }

    if (stagedPreviewUrl) URL.revokeObjectURL(stagedPreviewUrl);
    setError('');
    setStagedFile(file);
    setStagedPreviewUrl(URL.createObjectURL(file));
  };

  const handleCancelSelection = () => {
    if (stagedPreviewUrl) URL.revokeObjectURL(stagedPreviewUrl);
    setStagedFile(null);
    setStagedPreviewUrl(null);
    setError('');
  };

  const handleConfirmUpload = async () => {
    if (!stagedFile) return;
    setIsUploading(true);
    setError('');
    try {
      const res = await profileService.uploadProfilePicture(stagedFile);
      handleCancelSelection();
      onChangeUrl?.(res.profileImageUrl);
      await onUpdated?.('Profile picture updated.');
    } catch (err) {
      setError(err.message || 'Could not upload profile picture.');
    } finally {
      setIsUploading(false);
    }
  };

  const handleConfirmRemove = async () => {
    setIsRemoving(true);
    setRemoveError('');
    try {
      await profileService.deleteProfilePicture();
      setIsRemoveModalOpen(false);
      onChangeUrl?.(null);
      await onUpdated?.('Profile picture removed.');
    } catch (err) {
      setRemoveError(err.message || 'Could not remove profile picture.');
    } finally {
      setIsRemoving(false);
    }
  };

  const displayedSrc = stagedPreviewUrl || currentAvatarSrc || fetchedSrc;

  return (
    <div className="pf-avatar-row">
      <div className="pf-avatar-preview" aria-label="Profile picture preview">
        {displayedSrc ? (
          <img src={displayedSrc} alt={`${fullName || 'User'} avatar preview`} />
        ) : (
          <span>{getUserInitials(fullName)}</span>
        )}
      </div>

      <div>
        <p className="pf-field__label" style={{ marginBottom: 4 }}>
          {stagedFile ? 'Ready to save new photo' : 'Profile photo'}
        </p>
        <p className="pf-card__desc">
          JPEG, PNG, or WebP. Maximum file size 5 MB.
        </p>

        <input
          ref={inputRef}
          type="file"
          accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
          onChange={handleSelectFile}
          hidden
        />

        <div className="pf-avatar-actions">
          {stagedFile ? (
            <>
              <Button
                variant="primary"
                size="sm"
                disabled={isUploading}
                onClick={handleConfirmUpload}
              >
                <Upload size={14} />
                <span>{isUploading ? 'Saving…' : 'Save photo'}</span>
              </Button>
              <Button
                variant="secondary"
                size="sm"
                disabled={isUploading}
                onClick={handleCancelSelection}
              >
                Cancel
              </Button>
            </>
          ) : (
            <>
              <Button
                variant="secondary"
                size="sm"
                onClick={() => inputRef.current?.click()}
              >
                <Upload size={14} />
                <span>{serverHasPhoto ? 'Replace photo' : 'Upload photo'}</span>
              </Button>
              {serverHasPhoto && (
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => {
                    setRemoveError('');
                    setIsRemoveModalOpen(true);
                  }}
                >
                  <Trash2 size={14} />
                  <span>Remove</span>
                </Button>
              )}
            </>
          )}
        </div>

        {error && <p className="pf-field-error" style={{ marginTop: 6 }}>{error}</p>}
      </div>

      <RemoveAvatarModal
        isOpen={isRemoveModalOpen}
        isRemoving={isRemoving}
        error={removeError}
        onCancel={() => {
          if (!isRemoving) setIsRemoveModalOpen(false);
        }}
        onConfirm={handleConfirmRemove}
      />
    </div>
  );
}
