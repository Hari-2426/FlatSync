import { useEffect, useMemo, useRef, useState } from 'react';
import { Lock } from 'lucide-react';
import {
  getSuggestedLocalities,
  normalizeCityName,
  resolveStateForCity,
  searchCities,
} from '../constants/indianLocations';
import { CHARGE_TYPE_OPTIONS, formatINRCurrency } from '../constants/listingOptions';
import { getPricingBasisMeta } from '../utils/listingTitleGenerator';
import { ExpandableSection } from '../components/ExpandableSection';
import { CostSummary } from '../components/CostSummary';

export function LocationRentStep({
  listingType,
  location = {},
  pricing = {},
  errors = {},
  onLocationChange,
  onPricingChange,
}) {
  const [cityOpen, setCityOpen] = useState(false);
  const [localityOpen, setLocalityOpen] = useState(false);
  const [chargesOpen, setChargesOpen] = useState(
    Boolean(errors.maintenanceCharges || errors.electricityAmount || errors.waterAmount || errors.brokerageCharges)
  );
  const [addressOpen, setAddressOpen] = useState(Boolean(errors.pinCode));

  const cityRef = useRef(null);
  const localityRef = useRef(null);

  useEffect(() => {
    const close = (e) => {
      if (cityRef.current && !cityRef.current.contains(e.target)) setCityOpen(false);
      if (localityRef.current && !localityRef.current.contains(e.target)) setLocalityOpen(false);
    };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const basisMeta = getPricingBasisMeta(listingType, pricing.pricingBasis);
  const cityMatches = useMemo(() => searchCities(location.city), [location.city]);
  const allLocalities = useMemo(() => getSuggestedLocalities(location.city), [location.city]);
  const filteredLocalities = useMemo(() => {
    const q = (location.locality || '').trim().toLowerCase();
    return q ? allLocalities.filter((l) => l.toLowerCase().includes(q)) : allLocalities;
  }, [allLocalities, location.locality]);

  const handleCitySelect = (cityName) => {
    const normalized = normalizeCityName(cityName);
    const prevNormalized = normalizeCityName(location.city);
    const nextState = resolveStateForCity(normalized);
    const nextLocalities = getSuggestedLocalities(normalized);
    const keepLocality =
      normalized.toLowerCase() === prevNormalized.toLowerCase() ||
      !location.locality ||
      nextLocalities.some((l) => l.toLowerCase() === location.locality.toLowerCase());

    onLocationChange({
      city: normalized,
      state: nextState || (normalized === prevNormalized ? location.state : ''),
      country: 'India',
      ...(keepLocality ? {} : { locality: '' }),
    });
    setCityOpen(false);
  };

  const handleCityBlur = () => {
    if (!location.city) return;
    const normalized = normalizeCityName(location.city);
    const resolvedState = resolveStateForCity(normalized);
    if (normalized !== location.city || (resolvedState && !location.state)) {
      onLocationChange({
        city: normalized,
        ...(resolvedState ? { state: resolvedState } : {}),
      });
    }
  };

  const isIndia = !location.country || location.country.trim().toLowerCase() === 'india';

  return (
    <div className="lsw-step">
      <h2 className="lsw-step__heading">Where is it and how much?</h2>

      {/* Essential 2x2 grid */}
      <div className="lsw-grid-2">
        {/* City */}
        <div className="pf-form-field">
          <label htmlFor="lsw-city" className="pf-label">City</label>
          <div className="pf-combo" ref={cityRef}>
            <input
              id="lsw-city"
              type="text"
              autoComplete="off"
              placeholder="e.g. Bengaluru"
              className={`pf-input ${errors.city ? 'is-error' : ''}`}
              value={location.city || ''}
              onFocus={() => setCityOpen(true)}
              onBlur={handleCityBlur}
              onChange={(e) => {
                const raw = e.target.value;
                onLocationChange({ city: raw, state: resolveStateForCity(raw) || '' });
                setCityOpen(true);
              }}
            />
            {cityOpen && cityMatches.length > 0 && (
              <div className="pf-combo-list" role="listbox" aria-label="City suggestions">
                {cityMatches.map((entry) => (
                  <button
                    key={entry.city}
                    type="button"
                    role="option"
                    className="pf-combo-option"
                    onMouseDown={(e) => {
                      e.preventDefault();
                      handleCitySelect(entry.city);
                    }}
                  >
                    <span>{entry.city}</span>
                    <span className="lsw-combo-sub">{entry.state}</span>
                  </button>
                ))}
              </div>
            )}
          </div>
          {errors.city && <span className="pf-field-error">{errors.city}</span>}
        </div>

        {/* Locality */}
        <div className="pf-form-field">
          <label htmlFor="lsw-locality" className="pf-label">Locality</label>
          <div className="pf-combo" ref={localityRef}>
            <input
              id="lsw-locality"
              type="text"
              autoComplete="off"
              placeholder="e.g. Gachibowli"
              className={`pf-input ${errors.locality ? 'is-error' : ''}`}
              value={location.locality || ''}
              onFocus={() => allLocalities.length > 0 && setLocalityOpen(true)}
              onChange={(e) => {
                onLocationChange({ locality: e.target.value });
                if (allLocalities.length > 0) setLocalityOpen(true);
              }}
            />
            {localityOpen && filteredLocalities.length > 0 && (
              <div className="pf-combo-list" role="listbox" aria-label="Locality suggestions">
                {filteredLocalities.map((locName) => (
                  <button
                    key={locName}
                    type="button"
                    role="option"
                    className="pf-combo-option"
                    onMouseDown={(e) => {
                      e.preventDefault();
                      onLocationChange({ locality: locName });
                      setLocalityOpen(false);
                    }}
                  >
                    {locName}
                  </button>
                ))}
              </div>
            )}
          </div>
          {errors.locality && <span className="pf-field-error">{errors.locality}</span>}
        </div>

        {/* Monthly Rent */}
        <div className="pf-form-field">
          <div className="lsw-label-row">
            <label htmlFor="lsw-rent" className="pf-label">Monthly rent</label>
            <span className="lsw-basis-pill">{basisMeta.label}</span>
          </div>
          <div className="lsw-money-wrap">
            <span className="lsw-money-prefix" aria-hidden="true">₹</span>
            <input
              id="lsw-rent"
              type="number"
              min={0}
              step={500}
              inputMode="numeric"
              placeholder="15000"
              className={`pf-input lsw-money-input ${errors.monthlyRent ? 'is-error' : ''}`}
              value={pricing.monthlyRent ?? ''}
              onChange={(e) => onPricingChange({ monthlyRent: e.target.value })}
            />
          </div>
          <span className="lsw-helper">
            {pricing.monthlyRent ? `${formatINRCurrency(pricing.monthlyRent)} · ` : ''}
            {basisMeta.explain}
          </span>
          {errors.monthlyRent && <span className="pf-field-error">{errors.monthlyRent}</span>}
        </div>

        {/* Refundable Deposit */}
        <div className="pf-form-field">
          <label htmlFor="lsw-deposit" className="pf-label">
            Security deposit <span className="pf-label__opt">(Refundable)</span>
          </label>
          <div className="lsw-money-wrap">
            <span className="lsw-money-prefix" aria-hidden="true">₹</span>
            <input
              id="lsw-deposit"
              type="number"
              min={0}
              step={500}
              inputMode="numeric"
              placeholder="30000"
              className={`pf-input lsw-money-input ${errors.securityDeposit ? 'is-error' : ''}`}
              value={pricing.securityDeposit ?? ''}
              onChange={(e) => onPricingChange({ securityDeposit: e.target.value })}
            />
          </div>
          {pricing.securityDeposit ? (
            <span className="lsw-helper">{formatINRCurrency(pricing.securityDeposit)}</span>
          ) : null}
          {errors.securityDeposit && <span className="pf-field-error">{errors.securityDeposit}</span>}
        </div>
      </div>

      {/* Expandable Additional Charges & Terms */}
      <ExpandableSection
        title="Additional charges & terms"
        subtitle="Optional · maintenance, utilities, brokerage, stay terms"
        isOpen={chargesOpen}
        onToggle={setChargesOpen}
      >
        <div className="lsw-grid-2">
          <div className="pf-form-field">
            <label htmlFor="lsw-maint" className="pf-label">Monthly maintenance (₹)</label>
            <input
              id="lsw-maint"
              type="number"
              min={0}
              step={100}
              inputMode="numeric"
              placeholder="0"
              className={`pf-input ${errors.maintenanceCharges ? 'is-error' : ''}`}
              value={pricing.maintenanceCharges ?? ''}
              onChange={(e) => onPricingChange({ maintenanceCharges: e.target.value })}
            />
            {errors.maintenanceCharges && <span className="pf-field-error">{errors.maintenanceCharges}</span>}
          </div>

          <div className="pf-form-field">
            <label htmlFor="lsw-brokerage" className="pf-label">Brokerage (₹)</label>
            <input
              id="lsw-brokerage"
              type="number"
              min={0}
              step={500}
              inputMode="numeric"
              placeholder="0"
              className={`pf-input ${errors.brokerageCharges ? 'is-error' : ''}`}
              value={pricing.brokerageCharges ?? ''}
              onChange={(e) => onPricingChange({ brokerageCharges: e.target.value })}
            />
            {errors.brokerageCharges && <span className="pf-field-error">{errors.brokerageCharges}</span>}
          </div>

          <div className="pf-form-field">
            <label htmlFor="lsw-elec" className="pf-label">Electricity charges</label>
            <select
              id="lsw-elec"
              className="pf-select"
              value={pricing.electricityChargeType || 'INCLUDED'}
              onChange={(e) =>
                onPricingChange({
                  electricityChargeType: e.target.value,
                  electricityAmount: e.target.value === 'FIXED' ? pricing.electricityAmount : '',
                })
              }
            >
              {CHARGE_TYPE_OPTIONS.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
            </select>
            {pricing.electricityChargeType === 'FIXED' && (
              <input
                type="number"
                min={0}
                inputMode="numeric"
                placeholder="Fixed monthly ₹"
                className={`pf-input ${errors.electricityAmount ? 'is-error' : ''}`}
                style={{ marginTop: 6 }}
                value={pricing.electricityAmount ?? ''}
                onChange={(e) => onPricingChange({ electricityAmount: e.target.value })}
              />
            )}
            {errors.electricityAmount && <span className="pf-field-error">{errors.electricityAmount}</span>}
          </div>

          <div className="pf-form-field">
            <label htmlFor="lsw-water" className="pf-label">Water charges</label>
            <select
              id="lsw-water"
              className="pf-select"
              value={pricing.waterChargeType || 'INCLUDED'}
              onChange={(e) =>
                onPricingChange({
                  waterChargeType: e.target.value,
                  waterAmount: e.target.value === 'FIXED' ? pricing.waterAmount : '',
                })
              }
            >
              {CHARGE_TYPE_OPTIONS.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
            </select>
            {pricing.waterChargeType === 'FIXED' && (
              <input
                type="number"
                min={0}
                inputMode="numeric"
                placeholder="Fixed monthly ₹"
                className={`pf-input ${errors.waterAmount ? 'is-error' : ''}`}
                style={{ marginTop: 6 }}
                value={pricing.waterAmount ?? ''}
                onChange={(e) => onPricingChange({ waterAmount: e.target.value })}
              />
            )}
            {errors.waterAmount && <span className="pf-field-error">{errors.waterAmount}</span>}
          </div>

          <div className="pf-form-field">
            <label htmlFor="lsw-other" className="pf-label">Other one-time charges (₹)</label>
            <input
              id="lsw-other"
              type="number"
              min={0}
              inputMode="numeric"
              placeholder="0"
              className="pf-input"
              value={pricing.otherCharges ?? ''}
              onChange={(e) => onPricingChange({ otherCharges: e.target.value })}
            />
          </div>

          <div className="pf-form-field">
            <label htmlFor="lsw-min-stay" className="pf-label">Minimum stay (months)</label>
            <input
              id="lsw-min-stay"
              type="number"
              min={0}
              max={60}
              inputMode="numeric"
              placeholder="e.g. 6"
              className="pf-input"
              value={pricing.minimumStayMonths ?? ''}
              onChange={(e) => onPricingChange({ minimumStayMonths: e.target.value })}
            />
          </div>

          <div className="pf-form-field">
            <label htmlFor="lsw-notice" className="pf-label">Notice period (days)</label>
            <input
              id="lsw-notice"
              type="number"
              min={0}
              max={180}
              inputMode="numeric"
              placeholder="e.g. 30"
              className="pf-input"
              value={pricing.noticePeriodDays ?? ''}
              onChange={(e) => onPricingChange({ noticePeriodDays: e.target.value })}
            />
          </div>

          <div className="pf-form-field" style={{ justifyContent: 'center' }}>
            <label className="lsw-inline-check" style={{ marginTop: 18 }}>
              <input
                type="checkbox"
                checked={Boolean(pricing.negotiable)}
                onChange={(e) => onPricingChange({ negotiable: e.target.checked })}
              />
              <span>Rent is negotiable</span>
            </label>
          </div>
        </div>
      </ExpandableSection>

      {/* Expandable Private Address */}
      <ExpandableSection
        title="Private address"
        subtitle="Optional · kept strictly hidden from public listings"
        isOpen={addressOpen}
        onToggle={setAddressOpen}
      >
        <div className="ls-privacy-note" style={{ marginBottom: 14 }}>
          <Lock size={14} strokeWidth={2} style={{ flexShrink: 0, marginTop: 2 }} />
          <span>Your exact address remains private. Only locality, city, and state are shared publicly.</span>
        </div>
        <div className="lsw-grid-2">
          <div className="pf-form-field ls-span-2">
            <label htmlFor="lsw-society" className="pf-label">Society or apartment name</label>
            <input
              id="lsw-society"
              type="text"
              maxLength={150}
              className="pf-input"
              value={location.societyName || ''}
              onChange={(e) => onLocationChange({ societyName: e.target.value })}
            />
          </div>
          <div className="pf-form-field">
            <label htmlFor="lsw-addr1" className="pf-label">Address line 1</label>
            <input
              id="lsw-addr1"
              type="text"
              maxLength={150}
              className="pf-input"
              value={location.addressLine1 || ''}
              onChange={(e) => onLocationChange({ addressLine1: e.target.value })}
            />
          </div>
          <div className="pf-form-field">
            <label htmlFor="lsw-addr2" className="pf-label">Address line 2</label>
            <input
              id="lsw-addr2"
              type="text"
              maxLength={150}
              className="pf-input"
              value={location.addressLine2 || ''}
              onChange={(e) => onLocationChange({ addressLine2: e.target.value })}
            />
          </div>
          <div className="pf-form-field">
            <label htmlFor="lsw-pin" className="pf-label">PIN code</label>
            <input
              id="lsw-pin"
              type="text"
              inputMode="numeric"
              maxLength={isIndia ? 6 : 10}
              placeholder="e.g. 500032"
              className={`pf-input ${errors.pinCode ? 'is-error' : ''}`}
              value={location.pinCode || ''}
              onChange={(e) => onLocationChange({ pinCode: e.target.value })}
            />
            {errors.pinCode && <span className="pf-field-error">{errors.pinCode}</span>}
          </div>
          <div className="pf-form-field">
            <label htmlFor="lsw-landmark" className="pf-label">Nearby landmark</label>
            <input
              id="lsw-landmark"
              type="text"
              maxLength={150}
              className="pf-input"
              value={location.landmark || ''}
              onChange={(e) => onLocationChange({ landmark: e.target.value })}
            />
          </div>
        </div>
      </ExpandableSection>

      {/* Single compact horizontal cost summary */}
      <CostSummary pricing={pricing} />
    </div>
  );
}
