import { formatINRCurrency } from '../constants/listingOptions';
import { computeLivePricingSummary } from '../validators/listingValidators';

export function PricingSummary({ pricing, title = 'Cost breakdown' }) {
  const calc = computeLivePricingSummary(pricing);

  return (
    <div className="ls-summary__rows" aria-label={title}>
      <p className="ls-summary__title">{title}</p>
      <div className="ls-summary__row">
        <span>Monthly rent</span>
        <strong>{formatINRCurrency(calc.rent)}</strong>
      </div>
      {calc.maintenance > 0 && (
        <div className="ls-summary__row">
          <span>Maintenance</span>
          <strong>{formatINRCurrency(calc.maintenance)}</strong>
        </div>
      )}
      {calc.elecFixed > 0 && (
        <div className="ls-summary__row">
          <span>Electricity (fixed)</span>
          <strong>{formatINRCurrency(calc.elecFixed)}</strong>
        </div>
      )}
      {calc.waterFixed > 0 && (
        <div className="ls-summary__row">
          <span>Water (fixed)</span>
          <strong>{formatINRCurrency(calc.waterFixed)}</strong>
        </div>
      )}
      <div className="ls-summary__row ls-summary__row--total">
        <span>Est. monthly cost</span>
        <strong>{formatINRCurrency(calc.estimatedMonthlyCost)}</strong>
      </div>

      {calc.deposit > 0 && (
        <div className="ls-summary__row">
          <span>Security deposit (refundable)</span>
          <strong>{formatINRCurrency(calc.deposit)}</strong>
        </div>
      )}
      {calc.brokerage > 0 && (
        <div className="ls-summary__row">
          <span>Brokerage</span>
          <strong>{formatINRCurrency(calc.brokerage)}</strong>
        </div>
      )}
      {calc.other > 0 && (
        <div className="ls-summary__row">
          <span>Other one-time charges</span>
          <strong>{formatINRCurrency(calc.other)}</strong>
        </div>
      )}
      <div className="ls-summary__row ls-summary__row--total">
        <span>Est. move-in cost</span>
        <strong>{formatINRCurrency(calc.estimatedMoveInCost)}</strong>
      </div>

      {calc.hasUsageBasedCharges && (
        <p style={{ fontSize: 11.5, color: '#626870', lineHeight: 1.45, marginTop: 2 }}>
          Usage-based electricity/water charges are excluded from fixed totals above.
        </p>
      )}
    </div>
  );
}
