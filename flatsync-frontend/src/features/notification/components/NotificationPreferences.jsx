import { useEffect } from 'react';
import { Bell, ShieldCheck } from 'lucide-react';
import { useNotifications } from '../hooks/useNotifications';

const PREF_ROWS = [
  {
    key: 'messageNotifications',
    label: 'Messages',
    desc: 'Receive updates about new messages.',
  },
  {
    key: 'connectionNotifications',
    label: 'Connection requests',
    desc: 'Receive updates about flatmate connections.',
  },
  {
    key: 'propertyNotifications',
    label: 'Property updates',
    desc: 'Receive updates about your listings.',
  },
  {
    key: 'enquiryNotifications',
    label: 'Property enquiries',
    desc: 'Receive updates about property enquiries.',
  },
  {
    key: 'householdNotifications',
    label: 'Household updates',
    desc: 'Receive updates about your flat, members, and invitations.',
  },
  {
    key: 'taskNotifications',
    label: 'Tasks & reminders',
    desc: 'Receive task assignments, swap requests, and due reminders.',
  },
  {
    key: 'expenseNotifications',
    label: 'Expenses & settlements',
    desc: 'Receive shared expense updates and settlement confirmations.',
  },
  {
    key: 'systemNotifications',
    label: 'System updates',
    desc: 'Receive general FlatSync announcements.',
  },
  {
    key: 'soundEnabled',
    label: 'Notification sounds',
    desc: 'Play a subtle sound when a new notification arrives.',
  },
];

export function NotificationPreferences() {
  const { preferences, prefsLoading, prefsError, loadPreferences, updatePreferences } = useNotifications();

  useEffect(() => {
    if (!preferences && !prefsLoading) {
      loadPreferences();
    }
  }, [preferences, prefsLoading, loadPreferences]);

  return (
    <section id="notifications-settings" className="st-group" aria-label="Notification preferences">
      <div className="st-group__head">
        <div className="st-group__title-wrap">
          <span className="st-group__icon"><Bell size={17} strokeWidth={1.8} /></span>
          <h2 className="st-group__title">Notifications</h2>
        </div>
      </div>

      {prefsError && (
        <div className="nf-pref-error" role="alert">
          <span>{prefsError}</span>
          <button type="button" className="nf-retry-btn" onClick={loadPreferences}>
            Retry
          </button>
        </div>
      )}

      {!preferences && prefsLoading ? (
        <div className="nf-pref-loading">Loading preferences…</div>
      ) : preferences ? (
        <div className="nf-pref-list">
          {PREF_ROWS.map((row) => {
            const checked = Boolean(preferences[row.key]);
            return (
              <div key={row.key} className="st-row nf-pref-row">
                <div className="st-row__info">
                  <p className="st-row__label">{row.label}</p>
                  <p className="st-row__desc">{row.desc}</p>
                </div>
                <button
                  type="button"
                  role="switch"
                  aria-checked={checked}
                  aria-label={row.label}
                  className={`nf-switch ${checked ? 'is-on' : ''}`}
                  onClick={() => updatePreferences({ [row.key]: !checked })}
                >
                  <span className="nf-switch__thumb" />
                </button>
              </div>
            );
          })}

          <div className="st-row nf-pref-row nf-pref-row--locked">
            <div className="st-row__info">
              <p className="st-row__label st-row__label--icon">
                <ShieldCheck size={14} strokeWidth={1.9} aria-hidden="true" />
                <span>Mandatory security notifications</span>
              </p>
              <p className="st-row__desc">
                Important account and security alerts always stay enabled.
              </p>
            </div>
            <span className="nf-locked-pill">Always on</span>
          </div>
        </div>
      ) : null}
    </section>
  );
}
