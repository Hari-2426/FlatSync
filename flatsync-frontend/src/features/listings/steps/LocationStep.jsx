import { useEffect, useMemo, useRef, useState } from 'react';
import { Lock } from 'lucide-react';
import { INDIAN_CITIES } from '../../preferences/constants/profileOptions';
import { INDIAN_STATES_AND_UTS } from '../../profile/constants/profileTabs';

export function LocationStep({ data = {}, errors = {}, onChange }) {
  const [stateOpen, setStateOpen] = useState(false);
  const comboRef = useRef(null);

  useEffect(() => {
    const close = (e) => {
      if (comboRef.current && !comboRef.current.contains(e.target)) setStateOpen(false);
    };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const isIndia = !data.country || data.country.trim().toLowerCase() === 'india';
  const filteredStates = useMemo(() => {
    const q = (data.state || '').trim().toLowerCase();
    return q ? INDIAN_STATES_AND_UTS.filter((s) => s.toLowerCase().includes(q)) : INDIAN_STATES_AND_UTS;
  }, [data.state]);

  return (
    <div>
      <header className="ls-step-intro">
        <p className="ls-step-eyebrow">Step 2 of 7</p>
        <h2 className="ls-step-heading">Where is your flat located?</h2>
        <p className="ls-step-desc">Help people discover your property in the right neighbourhood.</p>
      </header>

      <div className="ls-privacy-note" style={{ marginBottom: 20 }}>
        <Lock size={15} strokeWidth={1.9} style={{ flexShrink: 0, marginTop: 2 }} />
        <span>
          Your exact address stays private. People browsing your listing will only see your general locality, city, and state.
        </span>
      </div>

      <div className="ls-grid-2">
        <div className="pf-form-field">
          <label htmlFor="ls-country" className="pf-label">Country</label>
          <input
            id="ls-country"
            type="text"
            className="pf-input"
            value={data.country ?? 'India'}
            onChange={(e) => onChange({ country: e.target.value })}
          />
        </div>

        <div className="pf-form-field">
          <label htmlFor="ls-state" className="pf-label">
            State / Union territory <span className="pf-label__req">*</span>
          </label>
          <div className="pf-combo" ref={comboRef}>
            <input
              id="ls-state"
              type="text"
              placeholder={isIndia ? 'Search state or UT' : 'State or region'}
              className={`pf-input ${errors.state ? 'is-error' : ''}`}
              value={data.state || ''}
              onFocus={() => isIndia && setStateOpen(true)}
              onChange={(e) => {
                onChange({ state: e.target.value });
                if (isIndia) setStateOpen(true);
              }}
            />
            {isIndia && stateOpen && filteredStates.length > 0 && (
              <div className="pf-combo-list" role="listbox">
                {filteredStates.map((st) => (
                  <button
                    key={st}
                    type="button"
                    role="option"
                    className="pf-combo-option"
                    onClick={() => {
                      onChange({ state: st });
                      setStateOpen(false);
                    }}
                  >
                    {st}
                  </button>
                ))}
              </div>
            )}
          </div>
          {errors.state && <span className="pf-field-error">{errors.state}</span>}
        </div>

        <div className="pf-form-field">
          <label htmlFor="ls-city" className="pf-label">
            City <span className="pf-label__req">*</span>
          </label>
          <input
            id="ls-city"
            type="text"
            list="ls-city-list"
            placeholder="e.g. Hyderabad"
            className={`pf-input ${errors.city ? 'is-error' : ''}`}
            value={data.city || ''}
            onChange={(e) => onChange({ city: e.target.value })}
          />
          <datalist id="ls-city-list">
            {INDIAN_CITIES.map((c) => <option key={c} value={c} />)}
          </datalist>
          {errors.city && <span className="pf-field-error">{errors.city}</span>}
        </div>

        <div className="pf-form-field">
          <label htmlFor="ls-locality" className="pf-label">
            Locality <span className="pf-label__req">*</span>
          </label>
          <input
            id="ls-locality"
            type="text"
            placeholder="e.g. Gachibowli"
            className={`pf-input ${errors.locality ? 'is-error' : ''}`}
            value={data.locality || ''}
            onChange={(e) => onChange({ locality: e.target.value })}
          />
          {errors.locality && <span className="pf-field-error">{errors.locality}</span>}
        </div>

        <div className="pf-form-field ls-span-2">
          <label htmlFor="ls-society" className="pf-label">
            Society or apartment name <span className="pf-label__opt">(Private · Optional)</span>
          </label>
          <input
            id="ls-society"
            type="text"
            maxLength={150}
            className="pf-input"
            value={data.societyName || ''}
            onChange={(e) => onChange({ societyName: e.target.value })}
          />
        </div>

        <div className="pf-form-field ls-span-2">
          <label htmlFor="ls-addr1" className="pf-label">
            Address line 1 <span className="pf-label__opt">(Private · Optional)</span>
          </label>
          <input
            id="ls-addr1"
            type="text"
            maxLength={150}
            placeholder="Flat/house number, building, street"
            className="pf-input"
            value={data.addressLine1 || ''}
            onChange={(e) => onChange({ addressLine1: e.target.value })}
          />
        </div>

        <div className="pf-form-field ls-span-2">
          <label htmlFor="ls-addr2" className="pf-label">
            Address line 2 <span className="pf-label__opt">(Private · Optional)</span>
          </label>
          <input
            id="ls-addr2"
            type="text"
            maxLength={150}
            className="pf-input"
            value={data.addressLine2 || ''}
            onChange={(e) => onChange({ addressLine2: e.target.value })}
          />
        </div>

        <div className="pf-form-field">
          <label htmlFor="ls-pin" className="pf-label">
            PIN code <span className="pf-label__opt">(Private · Optional)</span>
          </label>
          <input
            id="ls-pin"
            type="text"
            inputMode="numeric"
            maxLength={isIndia ? 6 : 10}
            placeholder="e.g. 500032"
            className={`pf-input ${errors.pinCode ? 'is-error' : ''}`}
            value={data.pinCode || ''}
            onChange={(e) => onChange({ pinCode: e.target.value })}
          />
          {errors.pinCode && <span className="pf-field-error">{errors.pinCode}</span>}
        </div>

        <div className="pf-form-field">
          <label htmlFor="ls-landmark" className="pf-label">
            Nearby landmark <span className="pf-label__opt">(Private · Optional)</span>
          </label>
          <input
            id="ls-landmark"
            type="text"
            maxLength={150}
            placeholder="e.g. Near DLF Cyber City"
            className="pf-input"
            value={data.landmark || ''}
            onChange={(e) => onChange({ landmark: e.target.value })}
          />
        </div>
      </div>
    </div>
  );
}
