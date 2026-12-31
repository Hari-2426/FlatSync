/**
 * Calculates dynamic monthly and move-in cost estimates on the client.
 * Matches backend BigDecimal rules in ListingPricingServiceImpl:
 *   Monthly cost = rent + maintenance + fixed electricity + fixed water
 *   Move-in cost = monthly cost + refundable deposit + brokerage + other one-time charges
 * Usage-based charges (AS_PER_USAGE) are NEVER added as fixed amounts.
 */
export function calculateListingCosts(pricing = {}) {
  const num = (v) => {
    const n = Number(v);
    return Number.isFinite(n) && n > 0 ? n : 0;
  };

  const rent = num(pricing.monthlyRent);
  const maintenance = num(pricing.maintenanceCharges);
  const elecFixed = pricing.electricityChargeType === 'FIXED' ? num(pricing.electricityAmount) : 0;
  const waterFixed = pricing.waterChargeType === 'FIXED' ? num(pricing.waterAmount) : 0;
  const deposit = num(pricing.securityDeposit);
  const brokerage = num(pricing.brokerageCharges);
  const other = num(pricing.otherCharges);

  const monthlyCost = rent + maintenance + elecFixed + waterFixed;
  const moveInCost = monthlyCost + deposit + brokerage + other;

  const variableLabels = [];
  if (pricing.electricityChargeType === 'AS_PER_USAGE') variableLabels.push('electricity');
  if (pricing.waterChargeType === 'AS_PER_USAGE') variableLabels.push('water');

  return {
    rent,
    maintenance,
    elecFixed,
    waterFixed,
    deposit,
    brokerage,
    other,
    monthlyCost,
    moveInCost,
    hasUsageBasedCharges: variableLabels.length > 0,
    variableLabels,
  };
}
