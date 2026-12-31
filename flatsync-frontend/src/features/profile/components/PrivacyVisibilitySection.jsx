import { useState } from 'react';
import { Eye, Pencil, UserRound } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { useFlatmateContext } from '../../flatmate/context/FlatmateContext';
import { VisibilityStatusBadge } from '../../flatmate/components/VisibilityStatusBadge';
import { VisibilityToggle } from '../../flatmate/components/VisibilityToggle';
import { HideProfileConfirmation } from '../../flatmate/components/HideProfileConfirmation';
import { FlatmateIntentSelector } from '../../flatmate/components/FlatmateIntentSelector';
import { SharedInformationEditor } from '../../flatmate/components/SharedInformationEditor';
import { formatIntentLabel } from '../../flatmate/utils/flatmateFormatters';
import '../../flatmate/styles/flatmate.css';
import '../../flatmate/styles/flatmateProfile.css';
import '../../flatmate/styles/visibility.css';

/**
 * My Profile → Privacy & Visibility category.
 * Uses the exact same FlatmateProvider single source of truth as Find a Flatmate & Settings.
 */
export function PrivacyVisibilitySection() {
  const {
    myProfile,
    isVisible,
    isLoading,
    isUpdating,
    updateVisibility,
    updateDiscoveryIntent,
    updateSharingPreferences,
    openVisibilityModal,
    openPreviewModal,
  } = useFlatmateContext();

  const [hideConfirmOpen, setHideConfirmOpen] = useState(false);
  const [editingIntent, setEditingIntent] = useState(false);
  const [intentDraft, setIntentDraft] = useState(myProfile?.intent || 'NEEDS_ROOM');

  const handleToggleChange = async (nextChecked) => {
    if (nextChecked) {
      // Open setup/confirmation modal so user reviews shared details & required city before going visible
      openVisibilityModal();
    } else {
      setHideConfirmOpen(true);
    }
  };

  const handleConfirmHide = async () => {
    const res = await updateVisibility('HIDDEN');
    if (res.ok) setHideConfirmOpen(false);
  };

  const handleSaveIntent = async () => {
    if (intentDraft === 'HAS_FLAT') {
      // Let user optionally link an active flat listing via the full visibility modal
      const res = await updateDiscoveryIntent(intentDraft);
      if (res.ok) setEditingIntent(false);
      if (res.ok && (myProfile?.eligibleListings?.length || 0) > 0) {
        openVisibilityModal();
      }
      return;
    }
    const res = await updateDiscoveryIntent(intentDraft);
    if (res.ok) setEditingIntent(false);
  };

  const shareFlags = {
    showFoodPreference: myProfile?.showFoodPreference !== false,
    showSmoking: myProfile?.showSmoking !== false,
    showDrinking: myProfile?.showDrinking !== false,
    showCleanliness: myProfile?.showCleanliness !== false,
    showSleepSchedule: myProfile?.showSleepSchedule !== false,
    showPetPreference: myProfile?.showPetPreference !== false,
    showGuestFrequency: myProfile?.showGuestFrequency !== false,
    showWorkingMode: myProfile?.showWorkingMode !== false,
    showPersonality: myProfile?.showPersonality !== false,
  };

  return (
    <div className="pv-sections">
      {/* A. Flatmate discovery visibility */}
      <section className="pf-card" aria-label="Flatmate discovery visibility">
        <div className="pv-card-head">
          <div className="pv-card-head__text">
            <h2 className="pf-card__title">Flatmate discovery</h2>
            <p className="pf-card__desc">
              Control whether other FlatSync users can find your profile and send you connection requests.
            </p>
          </div>
          <div className="pv-toggle-cluster">
            <VisibilityStatusBadge isVisible={isVisible} isLoading={isLoading} />
            {!isLoading && (
              <VisibilityToggle
                id="pf-discovery-visibility-toggle"
                checked={isVisible}
                isUpdating={isUpdating}
                label={isVisible ? 'Hide profile from flatmate discovery' : 'Make profile visible in flatmate discovery'}
                onChange={handleToggleChange}
              />
            )}
          </div>
        </div>

        <div className="pv-card-actions">
          <Button variant="secondary" size="sm" onClick={openPreviewModal}>
            <Eye size={15} strokeWidth={1.9} />
            <span>Preview my flatmate profile</span>
          </Button>
          <Button variant="secondary" size="sm" onClick={openVisibilityModal}>
            <UserRound size={15} strokeWidth={1.9} />
            <span>Edit discovery details</span>
          </Button>
        </div>
      </section>

      {/* B. Flatmate intention */}
      <section className="pf-card" aria-label="Flatmate intention">
        <div className="pv-card-head">
          <div className="pv-card-head__text">
            <h2 className="pf-card__title">Flatmate intention</h2>
            <p className="pf-card__desc">
              Tell others whether you already have a flat, need a room, or want to search together.
            </p>
          </div>
          {!editingIntent && (
            <Button
              variant="secondary"
              size="sm"
              disabled={isLoading}
              onClick={() => {
                setIntentDraft(myProfile?.intent || 'NEEDS_ROOM');
                setEditingIntent(true);
              }}
            >
              <Pencil size={14} strokeWidth={1.9} />
              <span>Edit</span>
            </Button>
          )}
        </div>

        {!editingIntent ? (
          <div className="pv-intent-readout">
            <span className="fm-intent-badge">{formatIntentLabel(myProfile?.intent || 'NEEDS_ROOM')}</span>
            {myProfile?.effectiveCity && (
              <span className="pv-intent-meta">City: <strong>{myProfile.effectiveCity}</strong></span>
            )}
          </div>
        ) : (
          <div className="pv-intent-edit">
            <FlatmateIntentSelector value={intentDraft} onChange={setIntentDraft} />
            <div className="pv-intent-edit__actions">
              <button
                type="button"
                className="fm-btn-outline-sm"
                disabled={isUpdating}
                onClick={() => setEditingIntent(false)}
              >
                Cancel
              </button>
              <button
                type="button"
                className="fm-btn-primary-sm"
                disabled={isUpdating}
                onClick={handleSaveIntent}
              >
                {isUpdating ? 'Saving…' : 'Save intention'}
              </button>
            </div>
          </div>
        )}
      </section>

      {/* C. Manage shared information */}
      <section className="pf-card" aria-label="Information shared with flatmates">
        <div className="pv-card-head__text" style={{ marginBottom: 16 }}>
          <h2 className="pf-card__title">Information shared with flatmates</h2>
          <p className="pf-card__desc">
            Choose which lifestyle preferences are visible on your flatmate discovery profile. Changes save automatically.
          </p>
        </div>

        <SharedInformationEditor
          flags={shareFlags}
          disabled={isLoading || isUpdating}
          onToggleFlag={(key, checked) => updateSharingPreferences({ [key]: checked })}
        />
      </section>

      <HideProfileConfirmation
        isOpen={hideConfirmOpen}
        isUpdating={isUpdating}
        onCancel={() => setHideConfirmOpen(false)}
        onConfirm={handleConfirmHide}
      />
    </div>
  );
}
