import { useState } from 'react';
import { Sparkles } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { preferenceService } from '../../preferences/services/preferenceService';
import { LISTING_PREF_FIELDS } from '../constants/listingOptions';

export function FlatmatePreferencesStep({ data = {}, onChange }) {
  const [importing, setImporting] = useState(false);
  const [importNote, setImportNote] = useState('');

  const handleImportLifestyle = async () => {
    setImporting(true);
    setImportNote('');
    try {
      const life = await preferenceService.getLifestyle();
      if (!life) {
        setImportNote('No personal lifestyle preferences found yet.');
        return;
      }
      const patch = {};
      if (life.foodPreference) patch.foodPreference = life.foodPreference;
      if (life.smoking) patch.smokingPolicy = life.smoking === 'NO' ? 'NOT_ALLOWED' : 'ALLOWED';
      if (life.drinking) patch.drinkingPolicy = life.drinking === 'NO' ? 'NOT_ALLOWED' : 'ALLOWED';
      if (life.cleanliness) patch.cleanlinessPreference = life.cleanliness;
      if (life.sleepSchedule) patch.sleepSchedule = life.sleepSchedule;
      if (Object.keys(patch).length === 0) {
        setImportNote('Add preferences in My Profile first, or choose them below.');
      } else {
        onChange(patch);
        setImportNote('Imported compatible preferences. Feel free to adjust them.');
      }
    } catch {
      setImportNote('Could not load your lifestyle preferences right now.');
    } finally {
      setImporting(false);
    }
  };

  const rulesLen = (data.houseRules || '').length;

  return (
    <div>
      <header className="ls-step-intro" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <p className="ls-step-eyebrow">Step 5 of 7 · Optional</p>
          <h2 className="ls-step-heading">Describe your ideal shared living environment</h2>
          <p className="ls-step-desc">Set expectations and household policies for prospective flatmates.</p>
        </div>
        <Button variant="secondary" size="sm" disabled={importing} onClick={handleImportLifestyle}>
          <Sparkles size={14} />
          <span>{importing ? 'Importing…' : 'Use my lifestyle preferences'}</span>
        </Button>
      </header>

      {importNote && (
        <div className="pf-notice-banner pf-notice-banner--info" role="status">
          {importNote}
        </div>
      )}

      {LISTING_PREF_FIELDS.map((field) => (
        <div key={field.key} className="ls-section">
          <span className="pf-label">{field.label}</span>
          <div className="pf-choice-group" role="group" aria-label={field.label}>
            {field.options.map((opt) => {
              const active = data[field.key] === opt.value;
              return (
                <button
                  key={opt.value}
                  type="button"
                  aria-pressed={active}
                  className={`pf-choice-btn ${active ? 'is-selected' : ''}`}
                  onClick={() => onChange({ [field.key]: active ? null : opt.value })}
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        </div>
      ))}

      <div className="ls-section">
        <label htmlFor="ls-house-rules" className="pf-label">
          House rules <span className="pf-label__opt">(Optional)</span>
        </label>
        <textarea
          id="ls-house-rules"
          rows={4}
          maxLength={1000}
          placeholder="Quiet hours, cleaning rotation, cooking arrangements, or anything helpful to know before moving in."
          className="pf-textarea"
          value={data.houseRules || ''}
          onChange={(e) => onChange({ houseRules: e.target.value })}
        />
        <div className="pf-field-hint">
          <span>Stored separately from your personal profile preferences.</span>
          <span>{rulesLen}/1000</span>
        </div>
      </div>
    </div>
  );
}
