import { CheckCircle2 } from 'lucide-react';
import { GENDER_OPTIONS, OCCUPATION_OPTIONS } from '../../preferences/constants/profileOptions';
import { ProfileSection } from '../components/ProfileSection';
import { ProfileField } from '../components/ProfileField';
import { AvatarUploader } from '../components/AvatarUploader';
import { UserDetailsForm } from '../forms/UserDetailsForm';
import { AddressForm } from '../forms/AddressForm';

function findLabel(options, value) {
  return options.find((o) => o.value === value)?.label || value;
}

export function UserDetailsSection({
  personalInfo,
  address,
  avatarSrc,
  editingKey,
  onStartEdit,
  onRequestCancel,
  onDirtyChange,
  onSavePersonal,
  onSaveAddress,
  onAvatarUpdated,
}) {
  const isEditingPersonal = editingKey === 'personal';
  const isEditingAddress = editingKey === 'address';

  return (
    <div className="pf-category-stack">
      <ProfileSection
        id="pf-section-avatar"
        title="Profile picture"
        description="Upload a clear photo so prospective flatmates can recognize you."
        canEdit={false}
      >
        <AvatarUploader
          fullName={personalInfo?.fullName}
          currentAvatarSrc={avatarSrc}
          hasServerImage={Boolean(personalInfo?.profileImageUrl)}
          onUpdated={onAvatarUpdated}
        />
      </ProfileSection>

      <ProfileSection
        id="pf-section-personal"
        title="Personal information"
        description="Basic details used across your FlatSync account."
        isEditing={isEditingPersonal}
        onEdit={() => onStartEdit('personal')}
      >
        {isEditingPersonal ? (
          <UserDetailsForm
            initialData={personalInfo}
            onSave={onSavePersonal}
            onRequestCancel={onRequestCancel}
            onDirtyChange={onDirtyChange}
          />
        ) : (
          <div className="pf-fields-grid">
            <ProfileField label="Full name" value={personalInfo?.fullName} />
            <ProfileField
              label="Email address"
              value={personalInfo?.email}
              badge={
                personalInfo?.emailVerified ? (
                  <span className="pf-verified-badge">
                    <CheckCircle2 size={11} /> Verified
                  </span>
                ) : null
              }
            />
            <ProfileField label="Phone number" value={personalInfo?.mobileNumber} />
            <ProfileField label="Date of birth" value={personalInfo?.dateOfBirth} />
            <ProfileField
              label="Gender"
              value={personalInfo?.gender ? findLabel(GENDER_OPTIONS, personalInfo.gender) : null}
            />
            <ProfileField
              label="Occupation"
              value={personalInfo?.occupation ? findLabel(OCCUPATION_OPTIONS, personalInfo.occupation) : null}
            />
            <ProfileField label="About me" value={personalInfo?.bio} fullWidth />
          </div>
        )}
      </ProfileSection>

      <ProfileSection
        id="pf-section-address"
        title="Address information"
        description="Kept private and never exposed on public profiles."
        isEditing={isEditingAddress}
        onEdit={() => onStartEdit('address')}
      >
        {isEditingAddress ? (
          <AddressForm
            initialData={address}
            fallbackCity={personalInfo?.currentCity}
            onSave={onSaveAddress}
            onRequestCancel={onRequestCancel}
            onDirtyChange={onDirtyChange}
          />
        ) : (
          <div className="pf-fields-grid">
            <ProfileField label="Address line 1" value={address?.addressLine1} />
            <ProfileField label="Address line 2" value={address?.addressLine2} />
            <ProfileField label="Current city" value={address?.currentCity || personalInfo?.currentCity} />
            <ProfileField label="State / UT" value={address?.state} />
            <ProfileField label="PIN code" value={address?.pinCode} />
            <ProfileField label="Country" value={address?.country} />
          </div>
        )}
      </ProfileSection>
    </div>
  );
}
