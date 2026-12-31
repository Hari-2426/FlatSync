import { useEffect, useMemo, useRef, useState } from 'react';
import { Button } from '../../../components/ui/Button';
import { INDIAN_CITIES } from '../../preferences/constants/profileOptions';
import { INDIAN_STATES_AND_UTS } from '../constants/profileTabs';
import { validateAddress } from '../validators/profileValidators';

function buildDraft(initial, fallbackCity) {
  return {
    addressLine1: initial?.addressLine1 || '',
    addressLine2: initial?.addressLine2 || '',
    currentCity: initial?.currentCity || fallbackCity || '',
    state: initial?.state || '',
    pinCode: initial?.pinCode || '',
    country: initial?.country || 'India',
  };
}

export function AddressForm({ initialData, fallbackCity = '', onSave, onRequestCancel, onDirtyChange }) {
  const baseline = useMemo(() => buildDraft(initialData, fallbackCity), [initialData, fallbackCity]);
  const [form, setForm] = useState(baseline);
  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [isSaving, setIsSaving] = useState(false);
  const [stateOpen, setStateOpen] = useState(false);
  const comboRef = useRef(null);

  const isDirty = useMemo(
    () => Object.keys(baseline).some((k) => form[k] !== baseline[k]),
    [form, baseline]
  );

  useEffect(() => {
    onDirtyChange?.(isDirty);
    return () => onDirtyChange?.(false);
  }, [isDirty, onDirtyChange]);

  useEffect(() => {
    const closeOutside = (e) => {
      if (comboRef.current && !comboRef.current.contains(e.target)) {
        setStateOpen(false);
      }
    };
    document.addEventListener('mousedown', closeOutside);
    return () => document.removeEventListener('mousedown', closeOutside);
  }, []);

  const isIndia = !form.country || form.country.trim().toLowerCase() === 'india';
  const filteredStates = useMemo(() => {
    const q = (form.state || '').trim().toLowerCase();
    if (!q) return INDIAN_STATES_AND_UTS;
    return INDIAN_STATES_AND_UTS.filter((st) => st.toLowerCase().includes(q));
  }, [form.state]);

  const setField = (key, value) => {
    setForm((prev) => ({ ...prev, [key]: value }));
    if (errors[key]) {
      setErrors((prev) => {
        const next = { ...prev };
        delete next[key];
        return next;
      });
    }
    if (apiError) setApiError('');
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!isDirty || isSaving) return;

    const validationErrors = validateAddress(form);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setIsSaving(true);
    setApiError('');
    try {
      await onSave({
        addressLine1: form.addressLine1.trim() || null,
        addressLine2: form.addressLine2.trim() || null,
        currentCity: form.currentCity.trim(),
        state: form.state.trim() || null,
        pinCode: form.pinCode.replace(/\s+/g, '') || null,
        country: form.country.trim() || null,
      });
    } catch (err) {
      setApiError(err.message || 'Could not save address information.');
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <form className="pf-form" onSubmit={handleSubmit} noValidate>
      {apiError && <div className="pf-notice-banner pf-notice-banner--error" role="alert">{apiError}</div>}

      <div className="pf-form-grid">
        <div className="pf-form-field pf-form-field--full">
          <label htmlFor="pf-addr1" className="pf-label">
            Address line 1 <span className="pf-label__opt">(Optional)</span>
          </label>
          <input
            id="pf-addr1"
            type="text"
            maxLength={150}
            placeholder="House / Flat number, building, street"
            className={`pf-input ${errors.addressLine1 ? 'is-error' : ''}`}
            value={form.addressLine1}
            onChange={(e) => setField('addressLine1', e.target.value)}
          />
          {errors.addressLine1 && <span className="pf-field-error">{errors.addressLine1}</span>}
        </div>

        <div className="pf-form-field pf-form-field--full">
          <label htmlFor="pf-addr2" className="pf-label">
            Address line 2 <span className="pf-label__opt">(Optional)</span>
          </label>
          <input
            id="pf-addr2"
            type="text"
            maxLength={150}
            placeholder="Apartment, locality, landmark"
            className={`pf-input ${errors.addressLine2 ? 'is-error' : ''}`}
            value={form.addressLine2}
            onChange={(e) => setField('addressLine2', e.target.value)}
          />
          {errors.addressLine2 && <span className="pf-field-error">{errors.addressLine2}</span>}
        </div>

        <div className="pf-form-field">
          <label htmlFor="pf-city" className="pf-label">
            Current city <span className="pf-label__req">*</span>
          </label>
          <input
            id="pf-city"
            type="text"
            list="pf-indian-cities"
            maxLength={100}
            className={`pf-input ${errors.currentCity ? 'is-error' : ''}`}
            value={form.currentCity}
            onChange={(e) => setField('currentCity', e.target.value)}
          />
          <datalist id="pf-indian-cities">
            {INDIAN_CITIES.map((city) => (
              <option key={city} value={city} />
            ))}
          </datalist>
          {errors.currentCity && <span className="pf-field-error">{errors.currentCity}</span>}
        </div>

        <div className="pf-form-field">
          <label htmlFor="pf-state" className="pf-label">
            State / Union territory <span className="pf-label__opt">(Optional)</span>
          </label>
          <div className="pf-combo" ref={comboRef}>
            <input
              id="pf-state"
              type="text"
              maxLength={100}
              placeholder={isIndia ? 'Search state or UT' : 'Enter state or region'}
              className={`pf-input ${errors.state ? 'is-error' : ''}`}
              value={form.state}
              onFocus={() => {
                if (isIndia) setStateOpen(true);
              }}
              onChange={(e) => {
                setField('state', e.target.value);
                if (isIndia) setStateOpen(true);
              }}
            />
            {isIndia && stateOpen && filteredStates.length > 0 && (
              <div className="pf-combo-list" role="listbox" aria-label="Indian states and union territories">
                {filteredStates.map((st) => (
                  <button
                    key={st}
                    type="button"
                    role="option"
                    className="pf-combo-option"
                    onClick={() => {
                      setField('state', st);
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
          <label htmlFor="pf-pin" className="pf-label">
            PIN code <span className="pf-label__opt">(Optional)</span>
          </label>
          <input
            id="pf-pin"
            type="text"
            inputMode="numeric"
            maxLength={isIndia ? 6 : 10}
            placeholder={isIndia ? 'e.g. 500081' : 'Postal code'}
            className={`pf-input ${errors.pinCode ? 'is-error' : ''}`}
            value={form.pinCode}
            onChange={(e) => setField('pinCode', e.target.value)}
          />
          {errors.pinCode && <span className="pf-field-error">{errors.pinCode}</span>}
        </div>

        <div className="pf-form-field">
          <label htmlFor="pf-country" className="pf-label">
            Country
          </label>
          <input
            id="pf-country"
            type="text"
            maxLength={100}
            className={`pf-input ${errors.country ? 'is-error' : ''}`}
            value={form.country}
            onChange={(e) => setField('country', e.target.value)}
          />
          {errors.country && <span className="pf-field-error">{errors.country}</span>}
        </div>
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
  );
}
