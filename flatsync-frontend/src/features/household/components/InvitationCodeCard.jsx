import { useState } from 'react';
import { Check, Copy, Link2 } from 'lucide-react';

export function InvitationCodeCard({ invitation }) {
  const [copiedCode, setCopiedCode] = useState(false);
  const [copiedLink, setCopiedLink] = useState(false);

  if (!invitation?.invitationCode) return null;

  const copy = async (text, setter) => {
    try {
      await navigator.clipboard.writeText(text);
      setter(true);
      setTimeout(() => setter(false), 2000);
    } catch {
      // Fallback ignored safely
    }
  };

  return (
    <div className="hh-invite-result">
      <p className="hh-invite-result__hint">
        Share this code or link privately. It expires in 48 hours and won&apos;t be shown again after closing.
      </p>

      <div className="hh-secret-row">
        <div>
          <span className="hh-secret-label">Invitation code</span>
          <code className="hh-secret-code">{invitation.invitationCode}</code>
        </div>
        <button type="button" className="hh-btn-secondary-sm" onClick={() => copy(invitation.invitationCode, setCopiedCode)}>
          {copiedCode ? <Check size={14} /> : <Copy size={14} />}
          <span>{copiedCode ? 'Copied' : 'Copy'}</span>
        </button>
      </div>

      {invitation.invitationLink && (
        <div className="hh-secret-row">
          <div className="hh-secret-link-wrap">
            <span className="hh-secret-label">Shareable link</span>
            <span className="hh-secret-link">{invitation.invitationLink}</span>
          </div>
          <button type="button" className="hh-btn-secondary-sm" onClick={() => copy(invitation.invitationLink, setCopiedLink)}>
            {copiedLink ? <Check size={14} /> : <Link2 size={14} />}
            <span>{copiedLink ? 'Copied' : 'Copy link'}</span>
          </button>
        </div>
      )}
    </div>
  );
}
