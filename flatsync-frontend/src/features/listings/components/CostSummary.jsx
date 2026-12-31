import { formatINRCurrency } from '../constants/listingOptions';
import { calculateListingCosts } from '../utils/listingCostCalculator';

/**
 * Compact horizontal cost summary shown once under Step 2 (Location & Rent)
 * and reused cleanly in Step 5 (Review).
 */
export function CostSummary({ pricing = {}, detailed = false }) {
  const calc = calculateListingCosts(pricing);

  if (!detailed) {
    return (
      <div className="lsw-cost-bar" aria-label="Estimated cost summary">
        <div className="lsw-cost-bar__grid">
          <div className="lsw-cost-bar__cell">
            <span className="lsw-cost-bar__label">Monthly cost</span>
            <strong className="lsw-cost-bar__value">{formatINRCurrency(calc.monthlyCost)}</strong>
          </div>
          <div className="lsw-cost-bar__divider" aria-hidden="true" />
          <div className="lsw-cost-bar__cell">
            <span className="lsw-cost-bar__label">Move-in cost</span>
            <strong className="lsw-cost-bar__value">{formatINRCurrency(calc.moveInCost)}</strong>
          </div>
        </div>
        {calc.hasUsageBasedCharges && (
          <p className="lsw-cost-bar__note">
            Excludes usage-based {calc.variableLabels.join(' & ')} charges.
          </p>
        )}
      </div>
    );
  }

  return (
    <div className="lsw-cost-detail" aria-label="Cost breakdown">
      <div className="lsw-cost-detail__row">
        <span>Monthly rent</span>
        <strong>{formatINRCurrency(calc.rent)}</strong>
      </div>
      {calc.maintenance > 0 && (
        <div className="lsw-cost-detail__row">
          <span>Maintenance</span>
          <strong>{formatINRCurrency(calc.maintenance)}</strong>
        </div>
      )}
      {calc.elecFixed > 0 && (
        <div className="lsw-cost-detail__row">
          <span>Electricity (fixed)</span>
          <strong>{formatINRCurrency(calc.elecFixed)}</strong>
        </div>
      )}
      {calc.waterFixed > 0 && (
        <div className="lsw-cost-detail__row">
          <span>Water (fixed)</span>
          <strong>{formatINRCurrency(calc.waterFixed)}</strong>
        </div>
      )}
      <div className="lsw-cost-detail__row is-total">
        <span>Monthly cost</span>
        <strong>{formatINRCurrency(calc.monthlyCost)}</strong>
      </div>
      {calc.deposit > 0 && (
        <div className="lsw-cost-detail__row">
          <span>Security deposit (refundable)</span>
          <strong>{formatINRCurrency(calc.deposit)}</strong>
        </div>
      )}
      {calc.brokerage > 0 && (
        <div className="lsw-cost-detail__row">
          <span>Brokerage</span>
          <strong>{formatINRCurrency(calc.brokerage)}</strong>
        </div>
      )}
      {calc.other > 0 && (
        <div className="lsw-cost-detail__row">
          <span>Other one-time charges</span>
          <strong>{formatINRCurrency(calc.other)}</strong>
        </div>
      )}
      <div className="lsw-cost-detail__row is-total">
        <span>Move-in cost</span>
        <strong>{formatINRCurrency(calc.moveInCost)}</strong>
      </div>
      {calc.hasUsageBasedCharges && (
        <p className="lsw-cost-bar__note">
          Excludes usage-based {calc.variableLabels.join(' & ')} charges.
        </p>
      )}
    </div>
  );
}
