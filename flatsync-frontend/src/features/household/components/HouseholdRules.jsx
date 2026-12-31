import { useEffect, useState } from 'react';
import { Download, Plus, Save, Trash2 } from 'lucide-react';
import { householdService } from '../services/householdService';

const RULE_TYPES = [
  { value: 'SMOKING', label: 'Smoking', options: ['No smoking', 'Balcony only', 'Allowed'] },
  { value: 'DRINKING', label: 'Drinking', options: ['No drinking', 'Occasionally', 'Allowed'] },
  { value: 'FOOD', label: 'Food & cooking', options: ['Vegetarian only', 'Eggetarian friendly', 'All food allowed'] },
  { value: 'GUESTS', label: 'Guests', options: ['No overnight guests', 'Inform flatmates first', 'Allowed anytime'] },
  { value: 'PETS', label: 'Pets', options: ['No pets', 'Small pets okay', 'Pet friendly'] },
  { value: 'QUIET_HOURS', label: 'Quiet hours', options: ['10 PM – 7 AM', '11 PM – 7 AM', 'Flexible'] },
  { value: 'CLEANLINESS', label: 'Cleanliness', options: ['Clean as you go', 'Weekly schedule', 'Flexible'] },
  { value: 'SHARED_RESPONSIBILITIES', label: 'Shared responsibilities', options: ['Split evenly', 'Rotating roster', 'Case by case'] },
  { value: 'CUSTOM', label: 'Custom rule', options: [] },
];

export function HouseholdRules({ householdId, rules = [], isAdmin, hasLinkedListing, onSaved, onToast }) {
  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState([]);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    setDraft(rules.map((r) => ({ ruleType: r.ruleType, ruleValue: r.ruleValue, description: r.description || '' })));
  }, [rules]);

  const addRule = () => {
    setDraft((prev) => [...prev, { ruleType: 'QUIET_HOURS', ruleValue: '11 PM – 7 AM', description: '' }]);
  };

  const handleSave = async () => {
    setSaving(true);
    try {
      const cleaned = draft.filter((r) => r.ruleValue && r.ruleValue.trim());
      const updated = await householdService.replaceRules(householdId, cleaned);
      onSaved?.(updated);
      setEditing(false);
      onToast?.('House rules updated.');
    } catch (err) {
      onToast?.(err?.message || 'Could not save house rules.', 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleImport = async () => {
    setSaving(true);
    try {
      const updated = await householdService.importRulesFromListing(householdId);
      onSaved?.(updated);
      setEditing(false);
      onToast?.('Rules imported from linked listing.');
    } catch (err) {
      onToast?.(err?.message || 'Could not import rules.', 'error');
    } finally {
      setSaving(false);
    }
  };

  if (!editing) {
    return (
      <div className="hh-section">
        <div className="hh-section__head">
          <div>
            <h2 className="hh-section__title">House rules</h2>
            <p className="hh-section__sub">Shared expectations for everyone living in this flat.</p>
          </div>
          {isAdmin && (
            <div className="hh-section__actions">
              {hasLinkedListing && (
                <button type="button" className="hh-btn-secondary-sm" disabled={saving} onClick={handleImport}>
                  <Download size={14} /> <span>Import from listing</span>
                </button>
              )}
              <button type="button" className="hh-btn-primary-sm" onClick={() => setEditing(true)}>
                Edit rules
              </button>
            </div>
          )}
        </div>

        {rules.length === 0 ? (
          <div className="hh-empty-inline">
            No house rules added yet.{isAdmin ? ' Click Edit rules to set expectations.' : ''}
          </div>
        ) : (
          <div className="hh-rules-grid">
            {rules.map((r) => {
              const meta = RULE_TYPES.find((t) => t.value === r.ruleType);
              return (
                <div key={r.id || r.ruleType} className="hh-rule-card">
                  <span className="hh-rule-card__type">{meta?.label || r.ruleType}</span>
                  <strong className="hh-rule-card__value">{r.ruleValue}</strong>
                  {r.description && <p className="hh-rule-card__desc">{r.description}</p>}
                </div>
              );
            })}
          </div>
        )}
      </div>
    );
  }

  return (
    <div className="hh-section">
      <div className="hh-section__head">
        <h2 className="hh-section__title">Edit house rules</h2>
        <div className="hh-section__actions">
          <button type="button" className="hh-btn-secondary-sm" onClick={() => setEditing(false)}>Cancel</button>
          <button type="button" className="hh-btn-primary-sm" disabled={saving} onClick={handleSave}>
            <Save size={14} /> <span>{saving ? 'Saving…' : 'Save rules'}</span>
          </button>
        </div>
      </div>

      <div className="hh-rules-editor">
        {draft.map((row, idx) => {
          const meta = RULE_TYPES.find((t) => t.value === row.ruleType);
          return (
            <div key={idx} className="hh-rule-edit-row">
              <select
                className="hh-input"
                value={row.ruleType}
                onChange={(e) => {
                  const nextType = e.target.value;
                  const nextOpts = RULE_TYPES.find((t) => t.value === nextType)?.options || [];
                  setDraft((prev) => prev.map((it, i) => (
                    i === idx ? { ...it, ruleType: nextType, ruleValue: nextOpts[0] || '' } : it
                  )));
                }}
              >
                {RULE_TYPES.map((t) => (
                  <option key={t.value} value={t.value}>{t.label}</option>
                ))}
              </select>

              {meta?.options?.length > 0 ? (
                <select
                  className="hh-input"
                  value={meta.options.includes(row.ruleValue) ? row.ruleValue : meta.options[0]}
                  onChange={(e) => setDraft((prev) => prev.map((it, i) => (
                    i === idx ? { ...it, ruleValue: e.target.value } : it
                  )))}
                >
                  {meta.options.map((o) => <option key={o} value={o}>{o}</option>)}
                </select>
              ) : (
                <input
                  type="text"
                  className="hh-input"
                  placeholder="Rule title"
                  value={row.ruleValue}
                  onChange={(e) => setDraft((prev) => prev.map((it, i) => (
                    i === idx ? { ...it, ruleValue: e.target.value } : it
                  )))}
                />
              )}

              <input
                type="text"
                className="hh-input"
                placeholder="Short note (optional)"
                value={row.description}
                onChange={(e) => setDraft((prev) => prev.map((it, i) => (
                  i === idx ? { ...it, description: e.target.value } : it
                )))}
              />

              <button
                type="button"
                className="hh-icon-danger"
                aria-label="Remove rule"
                onClick={() => setDraft((prev) => prev.filter((_, i) => i !== idx))}
              >
                <Trash2 size={15} />
              </button>
            </div>
          );
        })}

        <button type="button" className="hh-btn-secondary-sm" onClick={addRule} style={{ alignSelf: 'flex-start' }}>
          <Plus size={14} /> <span>Add rule</span>
        </button>
      </div>
    </div>
  );
}
