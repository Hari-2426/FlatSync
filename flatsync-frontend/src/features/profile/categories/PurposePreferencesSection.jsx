import { useEffect, useMemo, useState } from 'react';
import { Building2, Check, House, Info, Search, Users } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { ProfileSection } from '../components/ProfileSection';

const PURPOSE_ITEMS = [
  {
    value: 'FIND_FLAT',
    title: 'Find a Flat',
    description: 'Explore homes that match your requirements.',
    icon: Search,
  },
  {
    value: 'FIND_FLATMATE',
    title: 'Find a Flatmate',
    description: 'Connect with compatible people.',
    icon: Users,
  },
  {
    value: 'LIST_FLAT',
    title: 'List a Flat',
    description: 'Publish an available property.',
    icon: Building2,
  },
  {
    value: 'MANAGE_FLAT',
    title: 'Manage My Flat',
    description: 'Manage shared living responsibilities.',
    icon: House,
  },
];

function setsEqual(a, b) {
  if (a.length !== b.length) return false;
  const setB = new Set(b);
  return a.every((v) => setB.has(v));
}

export function PurposePreferencesSection({
  purposes = [],
  requiresDiscovery,
  isEditing,
  onStartEdit,
  onRequestCancel,
  onDirtyChange,
  onSave,
}) {
  const [selected, setSelected] = useState(purposes);
  const [error, setError] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    setSelected(purposes);
  }, [purposes, isEditing]);

  const isDirty = useMemo(() => !setsEqual(selected, purposes), [selected, purposes]);

  useEffect(() => {
    if (isEditing) onDirtyChange?.(isDirty);
    return () => onDirtyChange?.(false);
  }, [isEditing, isDirty, onDirtyChange]);

  const toggle = (value) => {
    setError('');
    setSelected((prev) =>
      prev.includes(value) ? prev.filter((item) => item !== value) : [...prev, value]
    );
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (selected.length === 0) {
      setError('Select at least one purpose to personalize your FlatSync experience.');
      return;
    }
    if (!isDirty || isSaving) return;
    setIsSaving(true);
    setError('');
    try {
      await onSave(selected);
    } catch (err) {
      setError(err.message || 'Could not update your purposes.');
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <div className="pf-category-stack">
      <ProfileSection
        id="pf-section-purpose"
        title="Purpose & preferences"
        description="Choose one or more goals. Your dashboard and visible profile categories adapt automatically."
        isEditing={isEditing}
        onEdit={() => onStartEdit('purpose')}
      >
        {!requiresDiscovery && !isEditing && (
          <div className="pf-notice-banner pf-notice-banner--info">
            <Info size={16} style={{ flexShrink: 0, marginTop: 1 }} />
            <span>
              Housing and lifestyle tabs are currently hidden because your goals only include listing or managing a flat. Any preferences you previously saved remain safely stored.
            </span>
          </div>
        )}

        {isEditing ? (
          <form className="pf-form" onSubmit={handleSubmit}>
            {error && <div className="pf-notice-banner pf-notice-banner--error" role="alert">{error}</div>}
            <div className="pf-purpose-grid">
              {PURPOSE_ITEMS.map((item) => {
                const Icon = item.icon;
                const active = selected.includes(item.value);
                return (
                  <button
                    key={item.value}
                    type="button"
                    className={`pf-purpose-card ${active ? 'is-selected' : ''}`}
                    aria-pressed={active}
                    onClick={() => toggle(item.value)}
                  >
                    <span className="pf-purpose-card__icon" aria-hidden="true">
                      <Icon size={18} strokeWidth={1.85} />
                    </span>
                    <span className="pf-purpose-card__body">
                      <span className="pf-purpose-card__title" style={{ display: 'block' }}>{item.title}</span>
                      <span className="pf-purpose-card__desc" style={{ display: 'block' }}>{item.description}</span>
                    </span>
                    <span className="pf-purpose-card__check" aria-hidden="true">
                      {active && <Check size={12} strokeWidth={3} />}
                    </span>
                  </button>
                );
              })}
            </div>

            <div className="pf-form-actions">
              <Button variant="secondary" disabled={isSaving} onClick={() => onRequestCancel(isDirty)}>
                Cancel
              </Button>
              <Button type="submit" variant="primary" disabled={!isDirty || isSaving}>
                {isSaving ? 'Saving…' : 'Save changes'}
              </Button>
            </div>
          </form>
        ) : (
          <div className="pf-purpose-grid">
            {PURPOSE_ITEMS.filter((item) => purposes.includes(item.value)).map((item) => {
              const Icon = item.icon;
              return (
                <div key={item.value} className="pf-purpose-card is-selected" style={{ cursor: 'default' }}>
                  <span className="pf-purpose-card__icon" aria-hidden="true">
                    <Icon size={18} strokeWidth={1.85} />
                  </span>
                  <span className="pf-purpose-card__body">
                    <span className="pf-purpose-card__title" style={{ display: 'block' }}>{item.title}</span>
                    <span className="pf-purpose-card__desc" style={{ display: 'block' }}>{item.description}</span>
                  </span>
                  <span className="pf-purpose-card__check" aria-hidden="true">
                    <Check size={12} strokeWidth={3} />
                  </span>
                </div>
              );
            })}
            {purposes.length === 0 && (
              <p className="pf-field__value pf-field__value--empty">No purposes selected yet.</p>
            )}
          </div>
        )}
      </ProfileSection>
    </div>
  );
}
