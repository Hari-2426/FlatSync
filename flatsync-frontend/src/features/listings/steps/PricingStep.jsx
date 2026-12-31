import {
  CHARGE_TYPE_OPTIONS,
  getAllowedPricingBases,
  PRICING_BASIS_OPTIONS,
} from '../constants/listingOptions';
import { PricingSummary } from '../components/PricingSummary';

export function PricingStep({ listingType, data = {}, errors = {}, onChange }) {
  const allowedBases = getAllowedPricingBases(listingType);
  const basisOptions = PRICING_BASIS_OPTIONS.filter((o) => allowedBases.includes(o.value));

  return (
    <div>
      <header className="ls-step-intro">
        <p className="ls-step-eyebrow">Step 3 of 7</p>
        <h2 className="ls-step-heading">Set your rent and charges</h2>
        <p className="ls-step-desc">Provide a transparent breakdown of expected monthly and move-in costs.</p>
      </header>

      <div className="ls-section">
        <h3 className="ls-section__title">Pricing basis <span className="pf-label__req">*</span></h3>
        <div className="pf-choice-group">
          {basisOptions.map((opt) => (
            <button
              key={opt.value}
              type="button"
              aria-pressed={data.pricingBasis === opt.value}
              className={`pf-choice-btn ${data.pricingBasis === opt.value ? 'is-selected' : ''}`}
              onClick={() => onChange({ pricingBasis: opt.value })}
            >
              {opt.label}
            </button>
          ))}
        </div>
        {errors.pricingBasis && <span className="pf-field-error">{errors.pricingBasis}</span>}
      </div>

      <div className="ls-section">
        <div className="ls-grid-2">
          <div className="pf-form-field">
            <label htmlFor="ls-rent" className="pf-label">
              Monthly rent (₹) <span className="pf-label__req">*</span>
            </label>
            <input
              id="ls-rent"
              type="number"
              min={0}
              step={500}
              inputMode="numeric"
              placeholder="e.g. 15000"
              className={`pf-input ${errors.monthlyRent ? 'is-error' : ''}`}
              value={data.monthlyRent ?? ''}
              onChange={(e) => onChange({ monthlyRent: e.target.value === '' ? '' : e.target.value })}
            />
            {errors.monthlyRent && <span className="pf-field-error">{errors.monthlyRent}</span>}
          </div>

          <div className="pf-form-field">
            <label htmlFor="ls-deposit" className="pf-label">Security deposit (₹)</label>
            <input
              id="ls-deposit"
              type="number"
              min={0}
              step={500}
              inputMode="numeric"
              placeholder="e.g. 30000"
              className={`pf-input ${errors.securityDeposit ? 'is-error' : ''}`}
              value={data.securityDeposit ?? ''}
              onChange={(e) => onChange({ securityDeposit: e.target.value })}
            />
            {errors.securityDeposit && <span className="pf-field-error">{errors.securityDeposit}</span>}
          </div>

          <div className="pf-form-field">
            <label htmlFor="ls-maint" className="pf-label">Monthly maintenance (₹)</label>
            <input
              id="ls-maint"
              type="number"
              min={0}
              step={100}
              inputMode="numeric"
              placeholder="0"
              className={`pf-input ${errors.maintenanceCharges ? 'is-error' : ''}`}
              value={data.maintenanceCharges ?? ''}
              onChange={(e) => onChange({ maintenanceCharges: e.target.value })}
            />
            {errors.maintenanceCharges && <span className="pf-field-error">{errors.maintenanceCharges}</span>}
          </div>

          <div className="pf-form-field">
            <label htmlFor="ls-brokerage" className="pf-label">One-time brokerage (₹)</label>
            <input
              id="ls-brokerage"
              type="number"
              min={0}
              step={500}
              inputMode="numeric"
              placeholder="0"
              className={`pf-input ${errors.brokerageCharges ? 'is-error' : ''}`}
              value={data.brokerageCharges ?? ''}
              onChange={(e) => onChange({ brokerageCharges: e.target.value })}
            />
            {errors.brokerageCharges && <span className="pf-field-error">{errors.brokerageCharges}</span>}
          </div>

          <div className="pf-form-field">
            <label htmlFor="ls-elec-type" className="pf-label">Electricity charges</label>
            <select
              id="ls-elec-type"
              className="pf-select"
              value={data.electricityChargeType || 'INCLUDED'}
              onChange={(e) => onChange({
                electricityChargeType: e.target.value,
                electricityAmount: e.target.value === 'FIXED' ? data.electricityAmount : '',
              })}
            >
              {CHARGE_TYPE_OPTIONS.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
            </select>
            {data.electricityChargeType === 'FIXED' && (
              <input
                type="number"
                min={0}
                inputMode="numeric"
                placeholder="Fixed monthly ₹"
                className={`pf-input ${errors.electricityAmount ? 'is-error' : ''}`}
                style={{ marginTop: 6 }}
                value={data.electricityAmount ?? ''}
                onChange={(e) => onChange({ electricityAmount: e.target.value })}
              />
            )}
            {errors.electricityAmount && <span className="pf-field-error">{errors.electricityAmount}</span>}
          </div>

          <div className="pf-form-field">
            <label htmlFor="ls-water-type" className="pf-label">Water charges</label>
            <select
              id="ls-water-type"
              className="pf-select"
              value={data.waterChargeType || 'INCLUDED'}
              onChange={(e) => onChange({
                waterChargeType: e.target.value,
                waterAmount: e.target.value === 'FIXED' ? data.waterAmount : '',
              })}
            >
              {CHARGE_TYPE_OPTIONS.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
            </select>
            {data.waterChargeType === 'FIXED' && (
              <input
                type="number"
                min={0}
                inputMode="numeric"
                placeholder="Fixed monthly ₹"
                className={`pf-input ${errors.waterAmount ? 'is-error' : ''}`}
                style={{ marginTop: 6 }}
                value={data.waterAmount ?? ''}
                onChange={(e) => onChange({ waterAmount: e.target.value })}
              />
            )}
            {errors.waterAmount && <span className="pf-field-error">{errors.waterAmount}</span>}
          </div>

          <div className="pf-form-field">
            <label htmlFor="ls-other" className="pf-label">Other one-time charges (₹)</label>
            <input
              id="ls-other"
              type="number"
              min={0}
              inputMode="numeric"
              placeholder="0"
              className="pf-input"
              value={data.otherCharges ?? ''}
              onChange={(e) => onChange({ otherCharges: e.target.value })}
            />
          </div>

          <div className="pf-form-field" style={{ justifyContent: 'center' }}>
            <label style={{ display: 'inline-flex', alignItems: 'center', gap: 9, fontSize: 14, fontWeight: 600, color: '#17191C', cursor: 'pointer', marginTop: 20 }}>
              <input
                type="checkbox"
                checked={Boolean(data.negotiable)}
                onChange={(e) => onChange({ negotiable: e.target.checked })}
              />
              <span>Rent is negotiable</span>
            </label>
          </div>

          <div className="pf-form-field">
            <label htmlFor="ls-min-stay" className="pf-label">Minimum stay (months)</label>
            <input
              id="ls-min-stay"
              type="number"
              min={0}
              max={60}
              inputMode="numeric"
              placeholder="e.g. 6"
              className="pf-input"
              value={data.minimumStayMonths ?? ''}
              onChange={(e) => onChange({ minimumStayMonths: e.target.value })}
            />
          </div>

          <div className="pf-form-field">
            <label htmlFor="ls-notice" className="pf-label">Notice period (days)</label>
            <input
              id="ls-notice"
              type="number"
              min={0}
              max={180}
              inputMode="numeric"
              placeholder="e.g. 30"
              className="pf-input"
              value={data.noticePeriodDays ?? ''}
              onChange={(e) => onChange({ noticePeriodDays: e.target.value })}
            />
          </div>
        </div>
      </div>

      <div className="ls-section">
        <PricingSummary pricing={data} title="Live cost breakdown" />
      </div>
    </div>
  );
}
