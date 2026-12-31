import { CheckCircle2, KeyRound, ShieldAlert } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { ProfileSection } from '../components/ProfileSection';
import { ChangePasswordForm } from '../forms/ChangePasswordForm';

export function AccountSecuritySection({
  personalInfo,
  isChangingPassword,
  onStartChangePassword,
  onRequestCancelPassword,
  onDirtyChange,
  onPasswordChangeSubmit,
}) {
  return (
    <div className="pf-category-stack">
      {/* Verification Status */}
      <ProfileSection
        id="pf-section-verification"
        title="Verification status"
        description="Contact channels attached to your FlatSync account."
        canEdit={false}
      >
        <div className="pf-security-row">
          <div>
            <p className="pf-security-row__title">Email address</p>
            <p className="pf-security-row__desc">{personalInfo?.email}</p>
          </div>
          {personalInfo?.emailVerified ? (
            <span className="pf-verified-badge">
              <CheckCircle2 size={12} strokeWidth={2.2} /> Verified
            </span>
          ) : (
            <span className="pf-unverified-badge">
              <ShieldAlert size={12} /> Not verified
            </span>
          )}
        </div>

        <div className="pf-security-row">
          <div>
            <p className="pf-security-row__title">Phone number</p>
            <p className="pf-security-row__desc">
              {personalInfo?.mobileNumber || 'No phone number added yet.'}
            </p>
          </div>
          <span className="pf-unverified-badge">
            Not verified · Verification coming soon
          </span>
        </div>
      </ProfileSection>

      {/* Change Password */}
      <ProfileSection
        id="pf-section-password"
        title="Password"
        description="Use a strong password of at least 12 characters with uppercase, lowercase, and numbers."
        canEdit={false}
      >
        {isChangingPassword ? (
          <ChangePasswordForm
            onSubmitPassword={onPasswordChangeSubmit}
            onCancel={onRequestCancelPassword}
            onDirtyChange={onDirtyChange}
          />
        ) : (
          <div className="pf-security-row">
            <div>
              <p className="pf-security-row__title" style={{ display: 'inline-flex', alignItems: 'center', gap: 7 }}>
                <KeyRound size={15} /> Change account password
              </p>
              <p className="pf-security-row__desc">
                Signing out all active sessions immediately after a password update keeps your account safe.
              </p>
            </div>
            <Button variant="secondary" size="sm" onClick={onStartChangePassword}>
              Change password
            </Button>
          </div>
        )}
      </ProfileSection>

      {/* Future Security Entries */}
      <ProfileSection
        id="pf-section-security-more"
        title="Additional security controls"
        description="Upcoming features for session visibility and account lifecycle management."
        canEdit={false}
      >
        {[
          {
            title: 'Active devices and sessions',
            desc: 'Review signed-in browsers and revoke individual sessions remotely.',
          },
          {
            title: 'Phone number verification',
            desc: 'Verify your mobile number via SMS OTP for stronger trust.',
          },
          {
            title: 'Deactivate account',
            desc: 'Temporarily pause your FlatSync profile and listings.',
          },
          {
            title: 'Delete account',
            desc: 'Permanently erase your account and personal records.',
          },
        ].map((item) => (
          <div key={item.title} className="pf-security-row">
            <div>
              <p className="pf-security-row__title">{item.title}</p>
              <p className="pf-security-row__desc">{item.desc}</p>
            </div>
            <span className="pf-coming-soon">Coming soon</span>
          </div>
        ))}
      </ProfileSection>
    </div>
  );
}
